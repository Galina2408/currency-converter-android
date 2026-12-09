package com.example.currencyconverter.domain

enum class Trend(val label: String) {
    UP("▲ Рост"),
    DOWN("▼ Падение"),
    FLAT("● Без изменений"),
}

data class PeriodStats(
    val min: Double,
    val max: Double,
    val average: Double,
    val first: Double,
    val last: Double,
    val absoluteChange: Double,
    val percentChange: Double,
    val trend: Trend,
    val count: Int,
)

object StatsCalculator {
    private const val EPSILON = 1e-9

    /** Статистика за период. Пустой список → null (нечего показывать). */
    fun compute(values: List<Double>): PeriodStats? {
        if (values.isEmpty()) return null
        val first = values.first()
        val last = values.last()
        val change = last - first
        val percent = if (first != 0.0) change / first * 100.0 else 0.0
        val trend = when {
            change > EPSILON -> Trend.UP
            change < -EPSILON -> Trend.DOWN
            else -> Trend.FLAT
        }
        return PeriodStats(
            min = values.minOrNull()!!,
            max = values.maxOrNull()!!,
            average = values.average(),
            first = first,
            last = last,
            absoluteChange = change,
            percentChange = percent,
            trend = trend,
            count = values.size,
        )
    }
}
