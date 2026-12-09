package com.example.currencyconverter

import com.example.currencyconverter.domain.StatsCalculator
import com.example.currencyconverter.domain.Trend
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatsCalculatorTest {

    @Test
    fun computesMinMaxAverage() {
        val stats = StatsCalculator.compute(listOf(18.0, 18.6, 18.3, 18.5))!!
        assertEquals(18.0, stats.min, 1e-9)
        assertEquals(18.6, stats.max, 1e-9)
        assertEquals(18.35, stats.average, 1e-9)
        assertEquals(4, stats.count)
    }

    @Test
    fun computesAbsoluteAndPercentChange() {
        val stats = StatsCalculator.compute(listOf(20.0, 21.0, 22.0))!!
        assertEquals(2.0, stats.absoluteChange, 1e-9)
        assertEquals(10.0, stats.percentChange, 1e-9)
        assertEquals(Trend.UP, stats.trend)
    }

    @Test
    fun detectsFall() {
        val stats = StatsCalculator.compute(listOf(20.0, 19.0))!!
        assertEquals(-1.0, stats.absoluteChange, 1e-9)
        assertEquals(-5.0, stats.percentChange, 1e-9)
        assertEquals(Trend.DOWN, stats.trend)
    }

    @Test
    fun detectsNoChange() {
        val stats = StatsCalculator.compute(listOf(18.5, 19.0, 18.5))!!
        assertEquals(0.0, stats.absoluteChange, 1e-9)
        assertEquals(Trend.FLAT, stats.trend)
    }

    @Test
    fun singleValueIsFlat() {
        val stats = StatsCalculator.compute(listOf(18.5))!!
        assertEquals(18.5, stats.min, 0.0)
        assertEquals(18.5, stats.max, 0.0)
        assertEquals(0.0, stats.percentChange, 0.0)
        assertEquals(Trend.FLAT, stats.trend)
    }

    @Test
    fun emptyDataGivesNull() {
        assertNull(StatsCalculator.compute(emptyList()))
    }
}
