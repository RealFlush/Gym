package com.gymprogress.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymprogress.app.data.CardioActivityEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CardioScreen(
    activities: List<CardioActivityEntity>,
    onAdd: (CardioActivityEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onScanPhoto: () -> Unit = {},
    recognizedText: String? = null
) {
    var minutes by remember { mutableStateOf("52") }
    var seconds by remember { mutableStateOf("0") }
    var distance by remember { mutableStateOf("4.41") }
    var calories by remember { mutableStateOf("324") }
    var pulse by remember { mutableStateOf("114") }
    var speed by remember { mutableStateOf("5.0") }
    var incline by remember { mutableStateOf("4.8") }
    var pace by remember { mutableStateOf("11:46") }
    var mets by remember { mutableStateOf("5.5") }
    var notes by remember { mutableStateOf("") }
    var ocrMessage by remember { mutableStateOf("") }
    LaunchedEffect(recognizedText) {
        val raw = recognizedText.orEmpty()
        if (raw.isNotBlank()) {
            val values = Regex("""\\d{1,2}:\\d{2}:\\d{2}|\\d{1,2}:\\d{2}|\\d+(?:[.,]\\d+)?""").findAll(raw).map { it.value }.toList()
            values.getOrNull(0)?.split(":")?.takeIf { it.size == 3 }?.let {
                minutes = ((it[0].toIntOrNull() ?: 0) * 60 + (it[1].toIntOrNull() ?: 0)).toString()
                seconds = it[2]
            }
            values.getOrNull(1)?.let { distance = it.replace(',', '.') }
            values.getOrNull(2)?.let { calories = it.replace(',', '.') }
            values.getOrNull(3)?.let { pulse = it }
            values.getOrNull(4)?.let { speed = it.replace(',', '.') }
            values.getOrNull(5)?.let { incline = it.replace(',', '.') }
            values.getOrNull(6)?.let { pace = it }
            values.getOrNull(7)?.let { mets = it.replace(',', '.') }
            ocrMessage = "Данные распознаны. Проверь показатели и нажми «Сохранить ходьбу»."
        }
    }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Header("Ходьба и кардио", "Добавляй показатели с дорожки вручную или по фото")
        Panel {
            Text("НОВАЯ АКТИВНОСТЬ", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = onScanPhoto) { Text("Заполнить по фотографии дисплея") }
            if (ocrMessage.isNotBlank()) Text(ocrMessage, color = Accent, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(minutes, { minutes = it }, Modifier.weight(1f), label = { Text("Минуты") }, singleLine = true)
                OutlinedTextField(seconds, { seconds = it }, Modifier.weight(1f), label = { Text("Секунды") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(distance, { distance = it }, Modifier.weight(1f), label = { Text("Дистанция, км") }, singleLine = true)
                OutlinedTextField(calories, { calories = it }, Modifier.weight(1f), label = { Text("Калории") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(pulse, { pulse = it }, Modifier.weight(1f), label = { Text("Ср. пульс") }, singleLine = true)
                OutlinedTextField(speed, { speed = it }, Modifier.weight(1f), label = { Text("Скорость, км/ч") }, singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(incline, { incline = it }, Modifier.weight(1f), label = { Text("Наклон, %") }, singleLine = true)
                OutlinedTextField(mets, { mets = it }, Modifier.weight(1f), label = { Text("METS") }, singleLine = true)
            }
            OutlinedTextField(pace, { pace = it }, Modifier.fillMaxWidth(), label = { Text("Средний темп (мин:сек/км)") }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Заметка") }, minLines = 2)
            Button(
                onClick = {
                    val m = minutes.toIntOrNull() ?: 0
                    val s = seconds.toIntOrNull() ?: 0
                    val d = distance.toDoubleOrNull() ?: 0.0
                    if (m > 0 && s in 0..59 && d >= 0.0) {
                        onAdd(CardioActivityEntity(
                            startedAt = System.currentTimeMillis(),
                            durationSeconds = m * 60 + s,
                            distanceKm = d,
                            calories = calories.toDoubleOrNull() ?: 0.0,
                            avgHeartRate = pulse.toIntOrNull() ?: 0,
                            avgSpeed = speed.toDoubleOrNull() ?: 0.0,
                            incline = incline.toDoubleOrNull() ?: 0.0,
                            pace = pace,
                            mets = mets.toDoubleOrNull() ?: 0.0,
                            notes = notes
                        ))
                        notes = ""
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)
            ) { Text("Сохранить ходьбу") }
        }
        val totalKm = activities.sumOf { it.distanceKm }
        val totalMinutes = activities.sumOf { it.durationSeconds } / 60
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatCard("Дистанция", String.format(Locale.getDefault(), "%.1f км", totalKm), Modifier.weight(1f))
            StatCard("Время", "${totalMinutes / 60} ч ${totalMinutes % 60} мин", Modifier.weight(1f))
        }
        Text("ИСТОРИЯ АКТИВНОСТИ", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        activities.forEach { a ->
            Card(colors = CardDefaults.cardColors(containerColor = SurfaceDark), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Row {
                        Column(Modifier.weight(1f)) {
                            Text(SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(a.startedAt)), color = Muted, fontSize = 11.sp)
                            Text("${a.distanceKm} км · ${a.durationSeconds / 60} мин", fontWeight = FontWeight.Bold)
                        }
                        TextButton(onClick = { onDelete(a.id) }) { Text("Удалить", color = Danger) }
                    }
                    Text("${a.calories} ккал · пульс ${a.avgHeartRate} · ${a.avgSpeed} км/ч · наклон ${a.incline}%", color = Muted, fontSize = 12.sp)
                    if (a.notes.isNotBlank()) Text(a.notes, fontSize = 12.sp)
                }
            }
        }
        if (activities.isEmpty()) Text("Пока нет записей. Добавь первую прогулку выше.", color = Muted)
        Spacer(Modifier.height(20.dp))
    }
}
