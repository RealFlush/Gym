package com.gymprogress.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymprogress.app.GymViewModel
import com.gymprogress.app.data.BodyCompositionEntity
import com.gymprogress.app.data.BodyMeasurementEntity
import com.gymprogress.app.data.BodyWeightEntity
import com.gymprogress.app.data.ExerciseRow
import com.gymprogress.app.data.ProgressPoint
import com.gymprogress.app.data.WorkoutEntity
import kotlin.math.roundToInt
import java.util.Date
import java.util.Calendar
import java.util.Locale
import java.text.SimpleDateFormat

data class MeasurementZone(val name: String, val get: (BodyMeasurementEntity) -> Double)

val MEASUREMENT_ZONES = listOf(
    MeasurementZone("Шея") { it.neck },
    MeasurementZone("Грудь") { it.chest },
    MeasurementZone("Талия") { it.waist },
    MeasurementZone("Бёдра") { it.hips },
    MeasurementZone("Бицепс Л") { it.bicepsLeft },
    MeasurementZone("Бицепс П") { it.bicepsRight },
    MeasurementZone("Предплечье Л") { it.forearmLeft },
    MeasurementZone("Предплечье П") { it.forearmRight },
    MeasurementZone("Бедро Л") { it.thighLeft },
    MeasurementZone("Бедро П") { it.thighRight },
    MeasurementZone("Голень Л") { it.calfLeft },
    MeasurementZone("Голень П") { it.calfRight }
)

private fun movingAverage(entries: List<BodyWeightEntity>, windowDays: Long = 7): List<ProgressPoint> {
    val sorted = entries.sortedBy { it.measuredAt }
    if (sorted.isEmpty()) return emptyList()
    return sorted.map { e ->
        val windowStart = e.measuredAt - windowDays * 24L * 3600L * 1000L
        val window = sorted.filter { it.measuredAt in windowStart..e.measuredAt }
        ProgressPoint(formatDate(e.measuredAt), window.map { it.weight }.average())
    }
}

private fun latestWeight(entries: List<BodyWeightEntity>): Double =
    entries.maxByOrNull { it.measuredAt }?.weight ?: 0.0

@Composable
fun ProgressScreen(
    vm: GymViewModel,
    exercises: List<ExerciseRow>,
    suggestions: Map<Long, Double>,
    bodyWeights: List<BodyWeightEntity>,
    measurements: List<BodyMeasurementEntity>,
    compositions: List<BodyCompositionEntity>,
    workoutHistory: List<WorkoutEntity>,
    profile: com.gymprogress.app.data.ProfileEntity?,
    unit: String,
    onProfileChange: (Double, String, Int, Double, String) -> Unit,
    onAddBodyWeight: (Double) -> Unit,
    onAddMeasurement: (BodyMeasurementEntity) -> Unit,
    onDeleteMeasurement: (Long) -> Unit,
    onAddComposition: (BodyCompositionEntity) -> Unit,
    onDeleteComposition: (Long) -> Unit,
    onDeleteWorkout: (Long) -> Unit,
    activeWorkoutId: Long?,
    onOpenWorkout: (Long) -> Unit = {},
    onExport: () -> Unit
) {
    val wUnit = GymViewModel.unitLabel(unit)
    fun disp(kg: Double) = GymViewModel.displayWeight(kg, unit)
    fun toKg(v: Double) = GymViewModel.toKg(v, unit)

    Header("Прогресс", "Тело, замеры и рабочие веса")

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("Тренировки", workoutHistory.size.toString(), Modifier.weight(1f))
        StatCard("Упражнения", exercises.size.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(12.dp))

    ProfilePanel(profile, bodyWeights, unit, onProfileChange)
    Spacer(Modifier.height(12.dp))

    BodyWeightPanel(bodyWeights, profile, unit, onAddBodyWeight)
    Spacer(Modifier.height(12.dp))

    MeasurementsPanel(measurements, onAddMeasurement, onDeleteMeasurement)
    Spacer(Modifier.height(12.dp))

    CompositionPanel(compositions, onAddComposition, onDeleteComposition)
    Spacer(Modifier.height(12.dp))

    ExerciseDynamicsPanel(vm, exercises, suggestions, unit)
    Spacer(Modifier.height(12.dp))

    WorkoutCalendarPanel(workoutHistory, onOpenWorkout)
    Spacer(Modifier.height(12.dp))

    WorkoutHistoryPanel(workoutHistory, activeWorkoutId, onDeleteWorkout, onOpenWorkout)
    Spacer(Modifier.height(12.dp))

    Button(onClick = onExport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
        Icon(Icons.Default.FileDownload, null)
        Spacer(Modifier.width(8.dp))
        Text("Экспорт истории для Excel (CSV)")
    }
    Text("CSV-файл открывается в Excel и содержит подходы, вес тела, замеры и состав тела.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
}

@Composable
private fun ProfilePanel(
    profile: com.gymprogress.app.data.ProfileEntity?,
    bodyWeights: List<BodyWeightEntity>,
    unit: String,
    onSave: (Double, String, Int, Double, String) -> Unit
) {
    var height by remember(profile) { mutableStateOf(if ((profile?.height ?: 0.0) > 0) fmt(profile!!.height) else "") }
    var age by remember(profile) { mutableStateOf(if ((profile?.age ?: 0) > 0) profile!!.age.toString() else "") }
    var target by remember(profile, unit) {
        mutableStateOf(
            if ((profile?.targetWeight ?: 0.0) > 0) fmt(GymViewModel.displayWeight(profile!!.targetWeight, unit)) else ""
        )
    }
    var sex by remember(profile) { mutableStateOf(profile?.sex?.ifBlank { "M" } ?: "M") }
    var unitChoice by remember(profile) { mutableStateOf(profile?.weightUnit ?: "KG") }

    Panel {
        SectionTitle("ПРОФИЛЬ")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(height, { height = it }, Modifier.weight(1f), label = { Text("Рост, см") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(age, { age = it }, Modifier.weight(1f), label = { Text("Возраст") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                target, { target = it }, Modifier.weight(1f),
                label = { Text("Целевой вес, ${GymViewModel.unitLabel(unitChoice)}") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
            Column {
                Row {
                    FilterChip(selected = sex == "M", onClick = { sex = "M" }, label = { Text("Муж") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = sex == "F", onClick = { sex = "F" }, label = { Text("Жен") })
                }
                Row {
                    FilterChip(selected = unitChoice == "KG", onClick = { unitChoice = "KG" }, label = { Text("кг") })
                    Spacer(Modifier.width(6.dp))
                    FilterChip(selected = unitChoice == "LB", onClick = { unitChoice = "LB" }, label = { Text("фунты") })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = {
            onSave(parseDecimal(height) ?: 0.0, sex, age.toIntOrNull() ?: 0, GymViewModel.toKg(parseDecimal(target) ?: 0.0, unitChoice), unitChoice)
        }) { Text("Сохранить профиль") }

        val w = latestWeight(bodyWeights)
        val h = parseDecimal(height) ?: profile?.height ?: 0.0
        if (w > 0 && h > 0) {
            val bmi = w / ((h / 100.0) * (h / 100.0))
            Spacer(Modifier.height(6.dp))
            Text("ИМТ: ${fmt(bmi)} — ${bmiCategory(bmi)}", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if ((age.toIntOrNull() ?: profile?.age ?: 0) > 0) {
                val bmr = if (sex == "F") 10 * w + 6.25 * h - 5 * (age.toIntOrNull() ?: profile?.age ?: 0) - 161
                else 10 * w + 6.25 * h - 5 * (age.toIntOrNull() ?: profile?.age ?: 0) + 5
                Text("Основной обмен (оценка, Миффлин — Сан Жеор): ~${bmr.roundToInt()} ккал/день", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun BodyWeightPanel(bodyWeights: List<BodyWeightEntity>, profile: com.gymprogress.app.data.ProfileEntity?, unit: String, onAdd: (Double) -> Unit) {
    var input by remember { mutableStateOf("") }
    val wUnit = GymViewModel.unitLabel(unit)
    Panel {
        SectionTitle("ВЕС ТЕЛА")
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(input, { input = it }, Modifier.weight(1f), label = { Text("Вес, $wUnit") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { parseDecimal(input)?.let { onAdd(GymViewModel.toKg(it, unit)); input = "" } },
                enabled = parseDecimal(input) != null,
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)
            ) { Text("Сохранить") }
        }
        Spacer(Modifier.height(8.dp))
        val sorted = bodyWeights.sortedBy { it.measuredAt }
        val weightSeries = sorted.map { ProgressPoint(formatDate(it.measuredAt), GymViewModel.displayWeight(it.weight, unit)) }
        val trendSeries = movingAverage(sorted).map { ProgressPoint(it.label, GymViewModel.displayWeight(it.weight, unit)) }
        val targetKg = profile?.targetWeight ?: 0.0
        val targetSeries = if (targetKg > 0 && weightSeries.isNotEmpty()) listOf(
            ProgressPoint(weightSeries.first().label, GymViewModel.displayWeight(targetKg, unit)),
            ProgressPoint(weightSeries.last().label, GymViewModel.displayWeight(targetKg, unit))
        ) else emptyList()
        val series = buildList {
            if (weightSeries.isNotEmpty()) add(ChartSeries("Вес", Accent, weightSeries))
            if (trendSeries.size > 1) add(ChartSeries("Среднее за 7 дней", TrendColor, trendSeries))
            if (targetSeries.isNotEmpty()) add(ChartSeries("Цель", TargetColor, targetSeries))
        }
        MultiLineChart(series, "Добавь измерения, чтобы увидеть динамику веса тела", wUnit)
        val last = sorted.lastOrNull()
        val first = sorted.firstOrNull()
        if (last != null && first != null && sorted.size > 1) {
            val diff = last.weight - first.weight
            Text("Изменение с первого замера: ${if (diff >= 0) "+" else ""}${fmt(GymViewModel.displayWeight(diff, unit))} $wUnit", color = Muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MeasurementsPanel(measurements: List<BodyMeasurementEntity>, onAdd: (BodyMeasurementEntity) -> Unit, onDelete: (Long) -> Unit) {
    val fields = remember { mutableStateMapOf<String, String>() }
    var chartZone by remember { mutableStateOf(MEASUREMENT_ZONES.first().name) }

    Panel {
        SectionTitle("ЗАМЕРЫ ТЕЛА, СМ")
        Spacer(Modifier.height(8.dp))
        MEASUREMENT_ZONES.chunked(2).forEach { rowZones ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowZones.forEach { zone ->
                    OutlinedTextField(
                        fields[zone.name] ?: "", { fields[zone.name] = it },
                        Modifier.weight(1f), label = { Text(zone.name) }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
                if (rowZones.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
        }
        Button(
            onClick = {
                val now = System.currentTimeMillis()
                val m = BodyMeasurementEntity(
                    measuredAt = now,
                    neck = parseDecimal(fields["Шея"] ?: "") ?: 0.0,
                    chest = parseDecimal(fields["Грудь"] ?: "") ?: 0.0,
                    waist = parseDecimal(fields["Талия"] ?: "") ?: 0.0,
                    hips = parseDecimal(fields["Бёдра"] ?: "") ?: 0.0,
                    bicepsLeft = parseDecimal(fields["Бицепс Л"] ?: "") ?: 0.0,
                    bicepsRight = parseDecimal(fields["Бицепс П"] ?: "") ?: 0.0,
                    forearmLeft = parseDecimal(fields["Предплечье Л"] ?: "") ?: 0.0,
                    forearmRight = parseDecimal(fields["Предплечье П"] ?: "") ?: 0.0,
                    thighLeft = parseDecimal(fields["Бедро Л"] ?: "") ?: 0.0,
                    thighRight = parseDecimal(fields["Бедро П"] ?: "") ?: 0.0,
                    calfLeft = parseDecimal(fields["Голень Л"] ?: "") ?: 0.0,
                    calfRight = parseDecimal(fields["Голень П"] ?: "") ?: 0.0
                )
                onAdd(m)
                fields.clear()
            },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)
        ) { Text("Сохранить замер") }

        if (measurements.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SectionTitle("ИСТОРИЯ ЗАМЕРОВ")
            Spacer(Modifier.height(6.dp))
            val first = measurements.minByOrNull { it.measuredAt }!!
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                Column {
                    Row {
                        Box(Modifier.width(64.dp)); MEASUREMENT_ZONES.forEach { z -> Box(Modifier.width(52.dp)) { Text(z.name, color = Muted, fontSize = 9.sp) } }
                        Box(Modifier.width(30.dp))
                    }
                    measurements.forEach { m ->
                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                            Box(Modifier.width(64.dp)) { Text(formatDate(m.measuredAt, "dd.MM.yy"), fontSize = 10.sp, color = Accent) }
                            MEASUREMENT_ZONES.forEach { z ->
                                Box(Modifier.width(52.dp)) { Text(fmt(z.get(m)), fontSize = 10.sp) }
                            }
                            TextButton(onClick = { onDelete(m.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp), modifier = Modifier.width(30.dp)) {
                                Text("✕", color = Danger, fontSize = 11.sp)
                            }
                        }
                    }
                    Row {
                        Box(Modifier.width(64.dp)) { Text("Δ к 1-му", color = Muted, fontSize = 9.sp) }
                        val latest = measurements.first()
                        MEASUREMENT_ZONES.forEach { z ->
                            val d = z.get(latest) - z.get(first)
                            Box(Modifier.width(52.dp)) {
                                if (z.get(latest) > 0 && z.get(first) > 0) {
                                    Text("${if (d >= 0) "+" else ""}${fmt(d)}", fontSize = 10.sp, color = Accent)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            var menuOpen by remember { mutableStateOf(false) }
            Box {
                OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) { Text("График: $chartZone") }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    MEASUREMENT_ZONES.forEach { z ->
                        DropdownMenuItem(text = { Text(z.name) }, onClick = { chartZone = z.name; menuOpen = false })
                    }
                }
            }
            val zone = MEASUREMENT_ZONES.first { it.name == chartZone }
            val points = measurements.sortedBy { it.measuredAt }.filter { zone.get(it) > 0 }.map { ProgressPoint(formatDate(it.measuredAt), zone.get(it)) }
            Spacer(Modifier.height(8.dp))
            MultiLineChart(listOf(ChartSeries("$chartZone, см", Accent, points)), "Нет данных по зоне «$chartZone»", "см")
            val firstVal = points.firstOrNull()?.weight
            val lastVal = points.lastOrNull()?.weight
            if (firstVal != null && lastVal != null && points.size > 1) {
                val d = lastVal - firstVal
                Text("Δ с первым замером: ${if (d >= 0) "+" else ""}${fmt(d)} см", color = Accent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CompositionPanel(compositions: List<BodyCompositionEntity>, onAdd: (BodyCompositionEntity) -> Unit, onDelete: (Long) -> Unit) {
    var fat by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("") }
    var water by remember { mutableStateOf("") }
    var visceral by remember { mutableStateOf("") }

    Panel {
        SectionTitle("СОСТАВ ТЕЛА (ручной ввод)")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(fat, { fat = it }, Modifier.weight(1f), label = { Text("% жира") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(muscle, { muscle = it }, Modifier.weight(1f), label = { Text("Мышцы, кг") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(water, { water = it }, Modifier.weight(1f), label = { Text("Вода, %") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(visceral, { visceral = it }, Modifier.weight(1f), label = { Text("Висц. жир") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
        Spacer(Modifier.height(8.dp))
        val valid = parseDecimal(fat) != null || parseDecimal(muscle) != null || parseDecimal(water) != null || visceral.toIntOrNull() != null
        Button(
            onClick = {
                onAdd(
                    BodyCompositionEntity(
                        measuredAt = System.currentTimeMillis(),
                        fatPct = parseDecimal(fat) ?: 0.0,
                        muscleKg = parseDecimal(muscle) ?: 0.0,
                        waterPct = parseDecimal(water) ?: 0.0,
                        visceral = visceral.toIntOrNull() ?: 0
                    )
                )
                fat = ""; muscle = ""; water = ""; visceral = ""
            },
            enabled = valid,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)
        ) { Text("Сохранить состав") }

        if (compositions.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            SectionTitle("ИСТОРИЯ СОСТАВА ТЕЛА")
            Spacer(Modifier.height(6.dp))
            compositions.take(10).forEach { c ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatDate(c.measuredAt, "dd.MM.yy"), Modifier.width(64.dp), fontSize = 11.sp, color = Accent)
                    Text("жир ${fmt(c.fatPct)}% · мышцы ${fmt(c.muscleKg)} кг · вода ${fmt(c.waterPct)}% · висц. ${c.visceral}", Modifier.weight(1f), fontSize = 11.sp, color = Muted)
                    TextButton(onClick = { onDelete(c.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text("✕", color = Danger, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseDynamicsPanel(vm: GymViewModel, exercises: List<ExerciseRow>, suggestions: Map<Long, Double>, unit: String) {
    var picked by remember { mutableStateOf<Long?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val selected = picked?.takeIf { id -> exercises.any { it.id == id } } ?: exercises.firstOrNull()?.id

    Panel {
        SectionTitle("ДИНАМИКА РАБОЧЕГО ВЕСА")
        Spacer(Modifier.height(8.dp))
        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) {
                Text(exercises.firstOrNull { it.id == selected }?.name ?: "Нет упражнений")
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                exercises.forEach { e ->
                    DropdownMenuItem(text = { Text(e.name) }, onClick = { picked = e.id; menuOpen = false })
                }
            }
        }
        val wUnit = GymViewModel.unitLabel(unit)
        val historyFlow = remember(selected) { vm.exerciseHistory(selected ?: 0L) }
        val prFlow = remember(selected) { vm.personalRecord(selected ?: 0L) }
        val history by historyFlow.collectAsState(initial = emptyList())
        val pr by prFlow.collectAsState(initial = 0.0)
        Spacer(Modifier.height(8.dp))
        Text("Личный рекорд: ${fmt(GymViewModel.displayWeight(pr, unit))} $wUnit", color = Accent, fontWeight = FontWeight.Bold)
        MultiLineChart(
            listOf(ChartSeries("Макс. вес за тренировку", Accent, history.map { ProgressPoint(formatDate(it.startedAt), GymViewModel.displayWeight(it.maxWeight, unit)) })),
            "График появится после выполнения подходов", wUnit
        )
        val sug = selected?.let { suggestions[it] } ?: 0.0
        if (selected != null && sug > 0) {
            val last = exercises.firstOrNull { it.id == selected }?.lastWeight ?: 0.0
            if (sug > last) Text("Рекомендация: увеличь вес до ${fmt(GymViewModel.displayWeight(sug, unit))} $wUnit на следующей тренировке", color = Accent, fontSize = 12.sp)
        }
    }
}

@Composable
private fun WorkoutCalendarPanel(history: List<WorkoutEntity>, onOpenWorkout: (Long) -> Unit) {
    var monthOffset by remember { mutableStateOf(0) }
    var selectedDay by remember { mutableStateOf<String?>(null) }
    val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, monthOffset) }
    val monthTitle = SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(month.time).replaceFirstChar { it.uppercase() }
    val firstOffset = (month.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = (0 until 42).map { index -> (index - firstOffset + 1).takeIf { it in 1..daysInMonth } }
    val keyFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())
    val dayCounts = history.groupBy { keyFormat.format(Date(it.started)) }.mapValues { it.value.size }
    val selectedWorkouts = selectedDay?.let { day -> history.filter { keyFormat.format(Date(it.started)) == day } }.orEmpty()
    Panel {
        SectionTitle("КАЛЕНДАРЬ ТРЕНИРОВОК")
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { monthOffset--; selectedDay = null }) { Text("‹") }
            Text(monthTitle, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { monthOffset++; selectedDay = null }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth()) { listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEach { day -> Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(day, color = Muted, fontSize = 10.sp) } } }
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    val key = day?.let { d -> Calendar.getInstance().apply { timeInMillis = month.timeInMillis; set(Calendar.DAY_OF_MONTH, d) }.let { keyFormat.format(it.time) } }
                    val count = key?.let { dayCounts[it] ?: 0 } ?: 0
                    val selected = key != null && key == selectedDay
                    Box(
                        Modifier.weight(1f).padding(2.dp).height(36.dp)
                            .background(if (selected) Accent.copy(alpha = 0.28f) else if (count > 0) Surface2 else Bg, RoundedCornerShape(8.dp))
                            .clickable(enabled = key != null) { selectedDay = key },
                        contentAlignment = Alignment.Center
                    ) {
                        if (day != null) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(day.toString(), color = if (selected) Accent else androidx.compose.ui.graphics.Color.White, fontSize = 12.sp)
                            if (count > 0) Text("•".repeat(count.coerceAtMost(3)), color = Accent, fontSize = 8.sp, lineHeight = 8.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        if (selectedDay == null) {
            Text("Выбери день, чтобы посмотреть тренировки. Точки отмечают дни с занятиями.", color = Muted, fontSize = 11.sp)
        } else if (selectedWorkouts.isEmpty()) {
            Text("В этот день тренировок нет", color = Muted, fontSize = 12.sp)
        } else {
            Text("Тренировки за выбранный день", color = Accent, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            selectedWorkouts.forEach { workout ->
                Row(Modifier.fillMaxWidth().clickable { onOpenWorkout(workout.id) }.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(workout.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(formatDate(workout.started, "HH:mm"), color = Muted, fontSize = 11.sp)
                    }
                    Text("Открыть ›", color = Accent, fontSize = 12.sp)
                }
            }
        }
    }
}
@Composable
private fun WorkoutHistoryPanel(history: List<WorkoutEntity>, activeWorkoutId: Long?, onDelete: (Long) -> Unit, onOpen: (Long) -> Unit) {
    Panel {
        SectionTitle("ИСТОРИЯ ТРЕНИРОВОК")
        Spacer(Modifier.height(4.dp))
        Text("Нажми на тренировку, чтобы увидеть подходы и объём", color = Muted, fontSize = 11.sp)
        if (history.isEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Пока нет тренировок", color = Muted, fontSize = 12.sp)
        } else {
            Spacer(Modifier.height(6.dp))
            history.take(20).forEach { w ->
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(w.id) }.padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(w.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (w.id == activeWorkoutId) Accent else androidx.compose.ui.graphics.Color.White)
                        Text(formatDate(w.started, "dd.MM.yyyy HH:mm"), color = Muted, fontSize = 11.sp)
                    }
                    TextButton(onClick = { onDelete(w.id) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text("✕", color = Danger, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
