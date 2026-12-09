package com.example.currencyconverter

import com.example.currencyconverter.data.NetworkException
import com.example.currencyconverter.data.RatesSource
import com.example.currencyconverter.domain.Formats
import java.time.LocalDate

/** XML в формате BNM: USD (Nominal 1), EUR (Nominal 1), RUB (Nominal 10, запятая). */
fun bnmXml(date: LocalDate, usd: Double = 18.5, eur: Double = 20.0, rub10: String = "2,3500"): String = """
    <?xml version="1.0" encoding="UTF-8"?>
    <ValCurs Date="${Formats.date(date)}" name="Official exchange rate">
      <Valute ID="47"><NumCode>978</NumCode><CharCode>EUR</CharCode><Nominal>1</Nominal><Name>Euro</Name><Value>$eur</Value></Valute>
      <Valute ID="44"><NumCode>840</NumCode><CharCode>USD</CharCode><Nominal>1</Nominal><Name>US Dollar</Name><Value>$usd</Value></Valute>
      <Valute ID="36"><NumCode>643</NumCode><CharCode>RUB</CharCode><Nominal>10</Nominal><Name>Russian Ruble</Name><Value>$rub10</Value></Valute>
    </ValCurs>
""".trimIndent()

fun emptyBnmXml(date: LocalDate): String =
    """<?xml version="1.0" encoding="UTF-8"?><ValCurs Date="${Formats.date(date)}" name="Official exchange rate"></ValCurs>"""

/** Подмена сети: ответы по датам; для неизвестных дат — пустой ValCurs. */
class FakeSource(
    private val responses: Map<LocalDate, String> = emptyMap(),
    var offline: Boolean = false,
) : RatesSource {
    val requested = mutableListOf<LocalDate>()

    override fun fetchXml(date: LocalDate): String {
        requested += date
        if (offline) throw NetworkException("offline")
        return responses[date] ?: emptyBnmXml(date)
    }
}
