package com.example.currencyconverter.data

import com.example.currencyconverter.domain.Rate
import com.example.currencyconverter.domain.RatesSnapshot
import java.io.File
import java.time.LocalDate
import java.util.TreeMap

/**
 * Простой текстовый формат кэша, одна строка на валюту:
 * 2026-12-09|USD|US Dollar|18.5843
 * Без JSON-библиотек, чтобы логику можно было тестировать на обычной JVM.
 */
object CacheCodec {

    fun encode(snapshots: Collection<RatesSnapshot>): String = buildString {
        for (snapshot in snapshots.sortedWith(RatesSnapshot.BY_DATE)) {
            for (rate in snapshot.rates.values) {
                append(snapshot.date).append('|')
                append(rate.code).append('|')
                append(rate.name.replace('|', '/').replace('\n', ' ')).append('|')
                append(rate.perUnit).append('\n')
            }
        }
    }

    /** Повреждённые строки пропускаются, а не роняют приложение. */
    fun decode(text: String): Map<LocalDate, RatesSnapshot> {
        val byDate = TreeMap<LocalDate, LinkedHashMap<String, Rate>>()
        for (line in text.lineSequence()) {
            val parts = line.split('|')
            if (parts.size != 4) continue
            val date = try { LocalDate.parse(parts[0]) } catch (e: Exception) { continue }
            val code = parts[1].trim()
            val value = parts[3].trim().toDoubleOrNull()
            if (code.isEmpty() || value == null || value <= 0.0) continue
            byDate.getOrPut(date) { LinkedHashMap() }[code] = Rate(code, parts[2], value)
        }
        val result = LinkedHashMap<LocalDate, RatesSnapshot>()
        for ((date, rates) in byDate) result[date] = RatesSnapshot(date, rates)
        return result
    }
}

/** Файловый кэш: переживает перезапуск приложения. */
class RatesCache(private val file: File, private val maxDays: Int = 60) {

    fun load(): Map<LocalDate, RatesSnapshot> =
        try {
            if (file.exists()) CacheCodec.decode(file.readText()) else emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }

    fun save(snapshots: Collection<RatesSnapshot>) {
        val keep = snapshots.sortedWith(RatesSnapshot.BY_DATE).takeLast(maxDays)
        val text = CacheCodec.encode(keep)
        val dir = file.absoluteFile.parentFile
        dir?.mkdirs()
        val tmp = File(dir, file.name + ".tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file)) {
            file.writeText(text)
            tmp.delete()
        }
    }
}
