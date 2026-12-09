package com.example.currencyconverter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.currencyconverter.data.RatesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CurrencyApp(repository: RatesRepository) {
    val state = remember { AppState() }
    var screen by remember { mutableStateOf(Screen.CONVERTER) }
    val scope = rememberCoroutineScope()

    val reload: () -> Unit = {
        scope.launch {
            state.loading = true
            val result = withContext(Dispatchers.IO) { repository.latest() }
            state.snapshot = result.snapshot
            state.fromCache = result.fromCache
            state.statusMessage = result.message
            state.loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (item in Screen.values()) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (item == screen) {
                            Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text(item.title) }
                        } else {
                            OutlinedButton(onClick = { screen = item }, modifier = Modifier.fillMaxWidth()) { Text(item.title) }
                        }
                    }
                }
            }
            when (screen) {
                Screen.CONVERTER -> ConverterScreen(state = state, onReload = reload)
                Screen.WEEK -> HistoryScreen(repository = repository, state = state, days = 7)
                Screen.MONTH -> HistoryScreen(repository = repository, state = state, days = 30)
            }
        }
    }
}
