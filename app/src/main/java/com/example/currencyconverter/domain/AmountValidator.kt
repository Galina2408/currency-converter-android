package com.example.currencyconverter.domain

sealed class AmountResult {
    data class Valid(val value: Double) : AmountResult()
    data class Invalid(val message: String) : AmountResult()
}

object AmountValidator {

    /** Принимает запятую и точку. Пусто, буквы, ноль, минус → ошибка. */
    fun validate(input: String): AmountResult {
        val text = input.trim().replace(" ", "").replace(',', '.')
        if (text.isEmpty()) return AmountResult.Invalid("Введите сумму")
        val value = text.toDoubleOrNull()
        if (value == null || value.isNaN() || value.isInfinite()) {
            return AmountResult.Invalid("Сумма должна быть числом")
        }
        if (value < 0) return AmountResult.Invalid("Сумма не может быть отрицательной")
        if (value == 0.0) return AmountResult.Invalid("Сумма должна быть больше нуля")
        return AmountResult.Valid(value)
    }
}
