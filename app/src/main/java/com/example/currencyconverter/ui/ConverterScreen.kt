package com.example.currencyconverter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.currencyconverter.domain.AmountResult
import com.example.currencyconverter.domain.AmountValidator
import com.example.currencyconverter.domain.Converter
import com.example.currencyconverter.domain.Formats
import com.example.currencyconverter.domain.RatesSnapshot

@Composable
fun ConverterScreen(state: AppState, onReload: () -> Unit) {
    var amountText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<String?>(null) }

    val snapshot = state.snapshot
    val codes = snapshot?.currencyCodes() ?: emptyList()
    val canConvert = amountText.isNotBlank() && snapshot != null &&
        state.from in codes && state.to in codes

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedTextField(
            value = amountText,
            onValueChange = {
                amountText = it
                error = null
                result = null
            },
            label = { Text("Сумма") },
            isError = error != null,
            supportingText = { Text(error ?: "") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )

        CurrencyPicker("Из валюты", state.from, codes, snapshot) {
            state.from = it
            result = null
        }

        OutlinedButton(
            onClick = {
                val tmp = state.from
                state.from = state.to
                state.to = tmp
                result = null
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("⇅ Поменять валюты") }

        CurrencyPicker("В валюту", state.to, codes, snapshot) {
            state.to = it
            result = null
        }

        Button(
            onClick = {
                val snap = state.snapshot
                if (snap != null) {
                    when (val amount = AmountValidator.validate(amountText)) {
                        is AmountResult.Invalid -> {
                            error = amount.message
                            result = null
                        }
                        is AmountResult.Valid -> {
                            val converted = Converter.convert(amount.value, state.from, state.to, snap)
                            val rate = Converter.rate(state.from, state.to, snap)
                            result = if (converted == null || rate == null) {
                                "Нет курса для выбранной пары валют"
                            } else {
                                buildString {
                                    append(Formats.money(amount.value)).append(' ').append(state.from)
                                    append(" = ").append(Formats.money(converted)).append(' ').append(state.to)
                                    append("\n1 ").append(state.from).append(" = ")
                                    append(Formats.rate(rate)).append(' ').append(state.to)
                                    if (state.from == state.to) append("\nВалюты совпадают")
                                }
                            }
                        }
                    }
                }
            },
            enabled = canConvert,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Конвертировать") }

        result?.let {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(12.dp))
            }
        }

        RatesStatusCard(state, onReload)
    }
}

@Composable
fun RatesStatusCard(state: AppState, onReload: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (state.loading) Text("Загрузка курсов…")
            val snap = state.snapshot
            if (snap != null) {
                Text("Дата курса: ${Formats.date(snap.date)}")
                Text(
                    "Источник: " + if (state.fromCache) {
                        "сохранённые данные (локальный кэш)"
                    } else {
                        "Национальный банк Молдовы, bnm.md"
                    },
                )
            }
            state.statusMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            TextButton(onClick = onReload, enabled = !state.loading) { Text("Обновить курсы") }
        }
    }
}

@Composable
fun CurrencyPicker(
    label: String,
    selected: String,
    codes: List<String>,
    snapshot: RatesSnapshot?,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                enabled = codes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (snapshot != null) "$selected — ${snapshot.nameOf(selected)}" else selected)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                for (code in codes) {
                    DropdownMenuItem(
                        text = { Text("$code — ${snapshot?.nameOf(code) ?: code}") },
                        onClick = {
                            onSelect(code)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
