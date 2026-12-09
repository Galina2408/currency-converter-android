package com.example.currencyconverter.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.currencyconverter.domain.RatesSnapshot

/** Общее состояние: курсы и выбранная пара нужны и конвертеру, и экранам сравнения. */
class AppState {
    var snapshot by mutableStateOf<RatesSnapshot?>(null)
    var fromCache by mutableStateOf(false)
    var statusMessage by mutableStateOf<String?>(null)
    var loading by mutableStateOf(false)
    var from by mutableStateOf("USD")
    var to by mutableStateOf("MDL")
}

enum class Screen(val title: String) {
    CONVERTER("Конвертер"),
    WEEK("Неделя"),
    MONTH("Месяц"),
}
