package com.example.currencyconverter.domain

/** Конвертация через MDL: BNM публикует все курсы относительно лея. */
object Converter {

    /** Сколько единиц [to] стоит 1 единица [from]. null — валюты нет в снимке. */
    fun rate(from: String, to: String, snapshot: RatesSnapshot): Double? {
        if (from == to) return 1.0
        val fromInMdl = mdlPerUnit(from, snapshot) ?: return null
        val toInMdl = mdlPerUnit(to, snapshot) ?: return null
        return fromInMdl / toInMdl
    }

    fun convert(amount: Double, from: String, to: String, snapshot: RatesSnapshot): Double? =
        rate(from, to, snapshot)?.let { amount * it }

    /** Динамика курса пары по снимкам, отсортированная по дате. */
    fun series(from: String, to: String, snapshots: Collection<RatesSnapshot>): List<RatePoint> =
        snapshots.sortedWith(RatesSnapshot.BY_DATE)
            .mapNotNull { s -> rate(from, to, s)?.let { RatePoint(s.date, it) } }

    private fun mdlPerUnit(code: String, snapshot: RatesSnapshot): Double? =
        if (code == RatesSnapshot.MDL) 1.0 else snapshot.rates[code]?.perUnit
}
