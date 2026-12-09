package com.example.currencyconverter.data

import com.example.currencyconverter.domain.Formats
import com.example.currencyconverter.domain.Rate
import com.example.currencyconverter.domain.RatesSnapshot
import org.w3c.dom.Element
import org.xml.sax.InputSource
import java.io.StringReader
import java.time.LocalDate
import javax.xml.parsers.DocumentBuilderFactory

/** BNM ответил корректно, но курсов на дату нет (выходной / праздник). */
class EmptyRatesException(message: String) : Exception(message)

/** Ответ не похож на XML курсов BNM. */
class InvalidResponseException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Разбор XML Национального банка Молдовы:
 * <ValCurs Date="09.12.2026"><Valute><CharCode>USD</CharCode><Nominal>1</Nominal>
 * <Name>US Dollar</Name><Value>18.5843</Value></Valute>...</ValCurs>
 */
object BnmParser {

    fun parse(xml: String): RatesSnapshot {
        if (xml.isBlank()) throw InvalidResponseException("Пустой ответ сервера")

        val document = try {
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(InputSource(StringReader(xml.trim())))
        } catch (e: Exception) {
            throw InvalidResponseException("Ответ сервера не является корректным XML", e)
        }

        val root = document.documentElement
        if (root == null || root.tagName != "ValCurs") {
            throw InvalidResponseException("Неожиданный формат ответа сервера")
        }

        val valutes = root.getElementsByTagName("Valute")
        if (valutes.length == 0) {
            throw EmptyRatesException("Курс на эту дату не опубликован")
        }

        val date = try {
            LocalDate.parse(root.getAttribute("Date").trim(), Formats.BNM_DATE)
        } catch (e: Exception) {
            throw InvalidResponseException("В ответе нет корректной даты курса", e)
        }

        val rates = LinkedHashMap<String, Rate>()
        for (i in 0 until valutes.length) {
            val el = valutes.item(i) as Element
            val code = childText(el, "CharCode").uppercase()
            val name = childText(el, "Name")
            val nominal = childText(el, "Nominal").toIntOrNull()
            val value = childText(el, "Value").replace(',', '.').toDoubleOrNull()
            if (code.length != 3 || nominal == null || nominal <= 0 || value == null || value <= 0.0) {
                throw InvalidResponseException("Некорректные данные по валюте '$code'")
            }
            rates[code] = Rate(code, name.ifEmpty { code }, value / nominal)
        }
        return RatesSnapshot(date, rates)
    }

    private fun childText(el: Element, tag: String): String =
        el.getElementsByTagName(tag).item(0)?.textContent?.trim() ?: ""
}
