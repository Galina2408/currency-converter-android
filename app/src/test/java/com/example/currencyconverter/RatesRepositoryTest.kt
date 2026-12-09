package com.example.currencyconverter

import com.example.currencyconverter.data.CacheCodec
import com.example.currencyconverter.data.RatesCache
import com.example.currencyconverter.data.RatesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class RatesRepositoryTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private val wednesday = LocalDate.of(2026, 12, 9)
    private val sunday = LocalDate.of(2026, 12, 6)
    private val friday = LocalDate.of(2026, 12, 4)

    private fun cacheFile(): File = File(tmp.root, "rates_cache.txt")

    @Test
    fun latestLoadsFreshRates() {
        val source = FakeSource(mapOf(wednesday to bnmXml(wednesday, usd = 18.58)))
        val result = RatesRepository(source, RatesCache(cacheFile())) { wednesday }.latest()
        assertFalse(result.fromCache)
        assertNull(result.message)
        assertEquals(wednesday, result.snapshot!!.date)
    }

    @Test
    fun weekendFallsBackToLastPublishedRate() {
        val source = FakeSource(mapOf(friday to bnmXml(friday)))
        val result = RatesRepository(source, RatesCache(cacheFile())) { sunday }.latest()
        assertEquals(friday, result.snapshot!!.date)
        assertFalse(result.fromCache)
        assertTrue(result.message!!.contains("04.12.2026"))
        assertEquals(listOf(sunday, sunday.minusDays(1), friday), source.requested)
    }

    @Test
    fun noNetworkWithoutCacheDoesNotCrash() {
        val result = RatesRepository(FakeSource(offline = true), RatesCache(cacheFile())) { wednesday }.latest()
        assertNull(result.snapshot)
        assertTrue(result.message!!.contains("Нет соединения"))
    }

    @Test
    fun cacheSurvivesRestartAndIsUsedOffline() {
        // 1-й запуск: онлайн, курс сохраняется в файл
        val online = FakeSource(mapOf(wednesday to bnmXml(wednesday, usd = 18.58)))
        RatesRepository(online, RatesCache(cacheFile())) { wednesday }.latest()

        // 2-й запуск: новый репозиторий (как после перезапуска), сети нет
        val result = RatesRepository(FakeSource(offline = true), RatesCache(cacheFile())) { wednesday.plusDays(1) }.latest()
        assertTrue(result.fromCache)
        assertEquals(wednesday, result.snapshot!!.date)
        assertEquals(18.58, result.snapshot!!.rates.getValue("USD").perUnit, 1e-9)
        assertTrue(result.message!!.contains("09.12.2026"))
    }

    @Test
    fun historySkipsWeekendsAndReturnsSortedDays() {
        // неделя 03.12 (чт) .. 09.12 (ср): рабочие дни 3, 4, 7, 8, 9
        val workdays = listOf(3, 4, 7, 8, 9).map { LocalDate.of(2026, 12, it) }
        val responses = workdays.mapIndexed { i, d -> d to bnmXml(d, usd = 18.0 + i * 0.1) }.toMap()
        val source = FakeSource(responses)

        val result = RatesRepository(source, RatesCache(cacheFile())) { wednesday }.history(7)

        assertFalse(result.offline)
        assertEquals(workdays, result.snapshots.map { it.date })
        assertEquals(workdays, source.requested) // сб и вс не запрашивались
    }

    @Test
    fun historyUsesCacheWhenOffline() {
        val workdays = listOf(3, 4, 7, 8, 9).map { LocalDate.of(2026, 12, it) }
        val responses = workdays.associateWith { bnmXml(it) }
        RatesRepository(FakeSource(responses), RatesCache(cacheFile())) { wednesday }.history(7)

        val result = RatesRepository(FakeSource(offline = true), RatesCache(cacheFile())) { wednesday }.history(7)
        assertTrue(result.offline)
        assertEquals(5, result.snapshots.size)
        assertNotNull(result.message)
    }

    @Test
    fun historyWithEmptyDataGivesMessage() {
        val result = RatesRepository(FakeSource(), RatesCache(cacheFile())) { wednesday }.history(30)
        assertTrue(result.snapshots.isEmpty())
        assertEquals("Нет данных за выбранный период.", result.message)
    }

    @Test
    fun corruptedCacheFileIsIgnored() {
        cacheFile().writeText("мусор\n2026-13-45|USD|x|abc\n|||\n")
        val result = RatesRepository(FakeSource(offline = true), RatesCache(cacheFile())) { wednesday }.latest()
        assertNull(result.snapshot)
    }

    @Test
    fun cacheCodecRoundTrip() {
        val snapshot = com.example.currencyconverter.data.BnmParser.parse(bnmXml(wednesday))
        val decoded = CacheCodec.decode(CacheCodec.encode(listOf(snapshot)))
        assertEquals(snapshot, decoded[wednesday])
    }
}
