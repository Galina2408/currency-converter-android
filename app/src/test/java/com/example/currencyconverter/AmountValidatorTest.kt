package com.example.currencyconverter

import com.example.currencyconverter.domain.AmountResult
import com.example.currencyconverter.domain.AmountValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountValidatorTest {

    private fun valid(input: String): Double {
        val result = AmountValidator.validate(input)
        assertTrue("ожидалась корректная сумма для '$input'", result is AmountResult.Valid)
        return (result as AmountResult.Valid).value
    }

    private fun invalid(input: String): String {
        val result = AmountValidator.validate(input)
        assertTrue("ожидалась ошибка для '$input'", result is AmountResult.Invalid)
        return (result as AmountResult.Invalid).message
    }

    @Test
    fun acceptsDotAndComma() {
        assertEquals(12.5, valid("12.5"), 0.0)
        assertEquals(12.5, valid("12,5"), 0.0)
        assertEquals(100.0, valid("  100 "), 0.0)
    }

    @Test
    fun rejectsEmpty() {
        assertEquals("Введите сумму", invalid(""))
        assertEquals("Введите сумму", invalid("   "))
    }

    @Test
    fun rejectsLetters() {
        assertEquals("Сумма должна быть числом", invalid("abc"))
        assertEquals("Сумма должна быть числом", invalid("12a"))
        assertEquals("Сумма должна быть числом", invalid("NaN"))
        assertEquals("Сумма должна быть числом", invalid("Infinity"))
    }

    @Test
    fun rejectsZero() {
        assertEquals("Сумма должна быть больше нуля", invalid("0"))
        assertEquals("Сумма должна быть больше нуля", invalid("0,00"))
    }

    @Test
    fun rejectsNegative() {
        assertEquals("Сумма не может быть отрицательной", invalid("-5"))
    }
}
