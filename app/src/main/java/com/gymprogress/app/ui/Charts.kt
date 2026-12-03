package com.gymprogress.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymprogress.app.data.ProgressPoint

data class ChartSeries(val label: String, val color: Color, val points: List<ProgressPoint>)

@Composable
fun MultiLineChart(series: List<ChartSeries>, emptyText: String, unitLabel: String = "кг") {
    val allPoints = series.flatMap { it.points }
    if (allPoints.isEmpty()) {
        Text(emptyText, color = Muted, fontSize = 12.sp)
        return
    }
    val max = (allPoints.maxOfOrNull { it.weight } ?: 1.0).coerceAtLeast(1.0)
    val min = (allPoints.minOfOrNull { it.weight } ?: 0.0).coerceAtLeast(0.0)
    val longest = series.maxByOrNull { it.points.size } ?: series.first()
    Canvas(Modifier.fillMaxWidth().height(135.dp).padding(vertical = 8.dp)) {
        val span = (max - min).coerceAtLeast(1.0)
        series.forEach { s ->
            if (s.points.isEmpty()) return@forEach
            val step = size.width / (s.points.size.coerceAtLeast(2) - 1)
            val coords = s.points.mapIndexed { i, p ->
                Offset(i * step, size.height - ((p.weight - min) / span).toFloat() * (size.height - 14f) - 7f)
            }
            coords.zipWithNext().forEach { (a, b) -> drawLine(s.color, a, b, strokeWidth = 5f, cap = StrokeCap.Round) }
            coords.forEach { drawCircle(s.color, 6f, it) }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
        Text(longest.points.first().label, color = Muted, fontSize = 10.sp)
        Text("${fmt(longest.points.last().weight)} $unitLabel", color = Accent, fontSize = 11.sp)
        Text(longest.points.last().label, color = Muted, fontSize = 10.sp)
    }
    if (series.any { it.points.isNotEmpty() }) {
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            series.filter { it.points.isNotEmpty() }.forEach { s ->
                Canvas(Modifier.size(9.dp)) { drawCircle(s.color) }
                Spacer(Modifier.width(4.dp))
                Text(s.label, color = Muted, fontSize = 10.sp)
                Spacer(Modifier.width(12.dp))
            }
        }
    }
}
