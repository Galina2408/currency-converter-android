package com.example.currencyconverter

import com.example.currencyconverter.data.BnmParser
import com.example.currencyconverter.data.EmptyRatesException
import com.example.currencyconverter.data.InvalidResponseException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BnmParserTest {

    private val date = LocalDate.of(2026, 12, 9)

    @Test
    fun parsesValidResponse() {
        val snapshot = BnmParser.parse(bnmXml(date, usd = 18.5843, eur = 19.75))
        assertEquals(date, snapshot.date)
        assertEquals(3, snapshot.rates.size)
        assertEquals(18.5843, snapshot.rates.getValue("USD").perUnit, 1e-9)
        assertEquals("US Dollar", snapshot.rates.getValue("USD").name)
        assertEquals(19.75, snapshot.rates.getValue("EUR").perUnit, 1e-9)
    }

    @Test
    fun appliesNominalAndCommaDecimal() {
        // RUB: Nominal 10, Value "2,3500" → 0.235 MDL за 1 рубль
        val snapshot = BnmParser.parse(bnmXml(date))
        assertEquals(0.235, snapshot.rates.getValue("RUB").perUnit, 1e-9)
    }

    @Test(expected = EmptyRatesException::class)
    fun emptyValCursMeansNoRatesForDate() {
        BnmParser.parse(emptyBnmXml(date))
    }

    @Test(expected = InvalidResponseException::class)
    fun blankResponseIsInvalid() {
        BnmParser.parse("   ")
    }

    @Test(expected = InvalidResponseException::class)
    fun htmlPageIsInvalid() {
        BnmParser.parse("<html><body>Service unavailable</body></html>")
    }

    @Test(expected = InvalidResponseException::class)
    fun brokenXmlIsInvalid() {
        BnmParser.parse("<ValCurs Date=\"09.12.2026\"><Valute>")
    }

    @Test(expected = InvalidResponseException::class)
    fun nonNumericValueIsInvalid() {
        BnmParser.parse(bnmXml(date).replace("<Value>18.5</Value>", "<Value>abc</Value>"))
    }

    @Test(expected = InvalidResponseException::class)
    fun missingDateIsInvalid() {
        BnmParser.parse(bnmXml(date).replace("Date=\"09.12.2026\"", ""))
    }
}
