package com.example.currencyconverter.data

import com.example.currencyconverter.domain.Formats
import com.example.currencyconverter.domain.RatesSnapshot
import java.time.DayOfWeek
import java.time.LocalDate

data class LoadResult(
    val snapshot: RatesSnapshot?,
    val fromCache: Boolean,
    val message: String?,
)

data class HistoryResult(
    val snapshots: List<RatesSnapshot>,
    val offline: Boolean,
    val message: String?,
)

/**
 * Получает курсы из сети, при проблемах — из кэша.
 * История за период собирается запросами к BNM по каждой рабочей дате,
 * уже загруженные дни берутся из кэша.
 */
class RatesRepository(
    private val source: RatesSource,
    private val cache: RatesCache,
    private val today: () -> LocalDate = { LocalDate.now() },
) {
    private val stored: MutableMap<LocalDate, RatesSnapshot> = HashMap(cache.load())

    /** Последний доступный курс. Выходные: шаг назад до [maxLookback] дней. */
    @Synchronized
    fun latest(maxLookback: Int = 10): LoadResult {
        val requested = today()
        var networkError = false

        for (offset in 0..maxLookback) {
            val date = requested.minusDays(offset.toLong())
            try {
                val snapshot = BnmParser.parse(source.fetchXml(date))
                stored[snapshot.date] = snapshot
                persist()
                val message = if (snapshot.date.isBefore(requested)) {
                    "Курс на ${Formats.date(requested)} не опубликован. " +
                        "Используется последний доступный курс от ${Formats.date(snapshot.date)}."
                } else {
                    null
                }
                return LoadResult(snapshot, fromCache = false, message = message)
            } catch (e: EmptyRatesException) {
                continue
            } catch (e: InvalidResponseException) {
                continue
            } catch (e: NetworkException) {
                networkError = true
                break
            }
        }

        val reason = if (networkError) {
            "Нет соединения с bnm.md."
        } else {
            "Источник не вернул курсы за последние $maxLookback дней."
        }
        val cached = stored.values.maxWithOrNull(RatesSnapshot.BY_DATE)
        return if (cached != null) {
            LoadResult(cached, fromCache = true, message = "$reason Показан сохранённый курс от ${Formats.date(cached.date)}.")
        } else {
            LoadResult(null, fromCache = false, message = "$reason Сохранённых данных нет.")
        }
    }

    /** Курсы за последние [days] дней (включая сегодня). */
    @Synchronized
    fun history(days: Int): HistoryResult {
        val end = today()
        val start = end.minusDays((days - 1).toLong())
        var offline = false
        var changed = false

        var date = start
        while (!date.isAfter(end)) {
            val weekend = date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY
            val needFetch = !weekend && (!stored.containsKey(date) || date == end)
            if (needFetch && !offline) {
                try {
                    val snapshot = BnmParser.parse(source.fetchXml(date))
                    stored[snapshot.date] = snapshot
                    changed = true
                } catch (e: EmptyRatesException) {
                    // праздник — курса нет, пропускаем день
                } catch (e: InvalidResponseException) {
                    // битый ответ за один день не должен ломать весь график
                } catch (e: NetworkException) {
                    offline = true
                }
            }
            date = date.plusDays(1)
        }
        if (changed) persist()

        val inRange = stored.values
            .filter { !it.date.isBefore(start) && !it.date.isAfter(end) }
            .sortedWith(RatesSnapshot.BY_DATE)

        val message = when {
            inRange.isEmpty() && offline -> "Нет соединения с bnm.md и нет сохранённых данных за период."
            inRange.isEmpty() -> "Нет данных за выбранный период."
            offline -> "Нет соединения с bnm.md. Показаны сохранённые данные, последние от ${Formats.date(inRange.last().date)}."
            else -> null
        }
        return HistoryResult(inRange, offline, message)
    }

    private fun persist() {
        try {
            cache.save(stored.values)
        } catch (e: Exception) {
            // ошибка записи кэша не должна ронять приложение
        }
    }
}
