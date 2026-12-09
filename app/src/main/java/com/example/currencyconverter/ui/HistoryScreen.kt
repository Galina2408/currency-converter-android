package com.example.currencyconverter.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.currencyconverter.data.HistoryResult
import com.example.currencyconverter.data.RatesRepository
import com.example.currencyconverter.domain.Converter
import com.example.currencyconverter.domain.Formats
import com.example.currencyconverter.domain.RatePoint
import com.example.currencyconverter.domain.StatsCalculator
import com.example.currencyconverter.domain.Trend
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HistoryScreen(repository: RatesRepository, state: AppState, days: Int) {
    var history by remember(days) { mutableStateOf<HistoryResult?>(null) }
    var loading by remember(days) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val load: () -> Unit = {
        scope.launch {
            loading = true
            history = withContext(Dispatchers.IO) { repository.history(days) }
            loading = false
        }
    }
    LaunchedEffect(days) { load() }

    val series = history?.let { Converter.series(state.from, state.to, it.snapshots) } ?: emptyList()
    val stats = StatsCalculator.compute(series.map { it.value })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (days == 7) "Сравнение за неделю" else "Сравнение за месяц",
            style = MaterialTheme.typography.titleLarge,
        )
        Text("Курс: сколько ${state.to} за 1 ${state.from} (пару можно сменить на вкладке «Конвертер»)")

        if (loading) {
            CircularProgressIndicator()
            Text("Загрузка данных за $days дней…")
        }
        history?.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (stats == null) {
            if (!loading) Text("Нет данных для построения графика.")
        } else {
            Card(modifier = Modifier.fillMaxWidth()) {
                LineChart(
                    points = series,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .padding(12.dp),
                )
            }
            Text("Период: ${Formats.date(series.first().date)} — ${Formats.date(series.last().date)}, рабочих дней с курсом: ${stats.count}")
            StatRow("Минимум", Formats.rate(stats.min))
            StatRow("Максимум", Formats.rate(stats.max))
            StatRow("Среднее", Formats.rate(stats.average))
            StatRow("Изменение", "${Formats.signed(stats.absoluteChange, 4)} ${state.to}")
            StatRow("Изменение, %", "${Formats.signed(stats.percentChange, 2)} %")
            val trendColor = when (stats.trend) {
                Trend.UP -> Color(0xFF2E7D32)
                Trend.DOWN -> Color(0xFFC62828)
                Trend.FLAT -> MaterialTheme.colorScheme.onSurface
            }
            Text("Тенденция: ${stats.trend.label}", style = MaterialTheme.typography.titleMedium, color = trendColor)
            Text("Источник: Национальный банк Молдовы, bnm.md", style = MaterialTheme.typography.bodySmall)
        }

        OutlinedButton(onClick = load, enabled = !loading, modifier = Modifier.fillMaxWidth()) {
            Text("Обновить")
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
fun LineChart(points: List<RatePoint>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val values = points.map { it.value }
        val min = values.minOrNull()!!
        val max = values.maxOrNull()!!
        val flat = max - min < 1e-12

        val chartWidth = size.width
        val chartHeight = size.height

        for (i in 0..4) {
            val y = chartHeight * i / 4f
            drawLine(gridColor, Offset(0f, y), Offset(chartWidth, y), strokeWidth = 1.dp.toPx())
        }

        val offsets = points.mapIndexed { index, point ->
            val x = if (points.size == 1) chartWidth / 2f else chartWidth * index / (points.size - 1).toFloat()
            val normalized = if (flat) 0.5f else ((point.value - min) / (max - min)).toFloat()
            Offset(x, chartHeight - normalized * chartHeight)
        }

        val path = Path()
        offsets.forEachIndexed { index, offset ->
            if (index == 0) path.moveTo(offset.x, offset.y) else path.lineTo(offset.x, offset.y)
        }
        drawPath(path = path, color = lineColor, style = Stroke(width = 3.dp.toPx()))
        for (offset in offsets) {
            drawCircle(color = lineColor, radius = 4.dp.toPx(), center = offset)
        }
    }
}
