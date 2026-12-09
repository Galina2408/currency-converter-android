package com.example.currencyconverter.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Курс одной валюты к MDL в пересчёте на 1 единицу (Value / Nominal). */
data class Rate(val code: String, val name: String, val perUnit: Double)

/** Все курсы BNM на одну дату. */
data class RatesSnapshot(val date: LocalDate, val rates: Map<String, Rate>) {

    /** MDL первой, остальные — по алфавиту. */
    fun currencyCodes(): List<String> = listOf(MDL) + rates.keys.sorted()

    fun nameOf(code: String): String =
        if (code == MDL) "Молдавский лей" else rates[code]?.name ?: code

    companion object {
        const val MDL = "MDL"
        val BY_DATE: Comparator<RatesSnapshot> = Comparator { a, b -> a.date.compareTo(b.date) }
    }
}

/** Точка графика: курс пары на дату. */
data class RatePoint(val date: LocalDate, val value: Double)

object Formats {
    val BNM_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun date(d: LocalDate): String = d.format(BNM_DATE)
    fun money(v: Double): String = String.format(Locale.US, "%.2f", v)
    fun rate(v: Double): String = String.format(Locale.US, "%.4f", v)
    fun signed(v: Double, decimals: Int): String = String.format(Locale.US, "%+.${decimals}f", v)
}
