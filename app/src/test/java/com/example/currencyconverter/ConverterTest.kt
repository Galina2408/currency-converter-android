package com.example.currencyconverter

import com.example.currencyconverter.data.BnmParser
import com.example.currencyconverter.domain.Converter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ConverterTest {

    private val day = LocalDate.of(2026, 12, 9)
    private val snapshot = BnmParser.parse(bnmXml(day, usd = 18.5, eur = 20.0))

    @Test
    fun foreignToMdl() {
        assertEquals(1850.0, Converter.convert(100.0, "USD", "MDL", snapshot)!!, 1e-9)
    }

    @Test
    fun mdlToForeign() {
        assertEquals(100.0, Converter.convert(1850.0, "MDL", "USD", snapshot)!!, 1e-9)
    }

    @Test
    fun crossRateViaMdl() {
        // 1 EUR = 20 MDL, 1 USD = 18.5 MDL → 1 EUR = 20 / 18.5 USD
        assertEquals(20.0 / 18.5, Converter.rate("EUR", "USD", snapshot)!!, 1e-12)
    }

    @Test
    fun roundTripReturnsOriginalAmount() {
        val there = Converter.convert(123.45, "EUR", "RUB", snapshot)!!
        val back = Converter.convert(there, "RUB", "EUR", snapshot)!!
        assertEquals(123.45, back, 1e-9)
    }

    @Test
    fun sameCurrencyReturnsSameAmount() {
        assertEquals(1.0, Converter.rate("USD", "USD", snapshot)!!, 0.0)
        assertEquals(42.0, Converter.convert(42.0, "MDL", "MDL", snapshot)!!, 0.0)
    }

    @Test
    fun unknownCurrencyGivesNull() {
        assertNull(Converter.convert(1.0, "XYZ", "MDL", snapshot))
    }

    @Test
    fun seriesIsSortedByDate() {
        val d1 = BnmParser.parse(bnmXml(day.minusDays(2), usd = 18.0))
        val d2 = BnmParser.parse(bnmXml(day.minusDays(1), usd = 18.2))
        val series = Converter.series("USD", "MDL", listOf(snapshot, d1, d2))
        assertEquals(listOf(18.0, 18.2, 18.5), series.map { it.value })
        assertEquals(day.minusDays(2), series.first().date)
    }
}
