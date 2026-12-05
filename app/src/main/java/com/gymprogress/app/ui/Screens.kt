package com.gymprogress.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gymprogress.app.GymViewModel
import com.gymprogress.app.data.ExerciseRow
import com.gymprogress.app.data.TemplateWithExercises
import com.gymprogress.app.data.WorkoutSetRow
import com.gymprogress.app.rest.RestTimer

@Composable
fun HomeScreen(
    exerciseCount: Int,
    workoutCount: Int,
    lastWorkoutDate: String,
    activeWorkoutTitle: String? = null,
    onContinue: () -> Unit = {},
    onStart: () -> Unit,
    onExercises: () -> Unit,
    onPlans: () -> Unit
) {
    Header("Gym Progress", "Твой тренировочный дневник")
    activeWorkoutTitle?.let { title ->
        Panel {
            Text("ТРЕНИРОВКА ИДЁТ", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(8.dp))
                Text("Продолжить тренировку")
            }
        }
        Spacer(Modifier.height(14.dp))
    }
    Panel {
        Text("ГОТОВ К ТРЕНИРОВКЕ?", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Сегодня — шаг к новому рекорду", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg), shape = RoundedCornerShape(14.dp)) {
            Icon(Icons.Default.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text("Начать свою тренировку", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onPlans, modifier = Modifier.fillMaxWidth()) { Text("Выбрать шаблон A / B / C") }
        Text("Отметь упражнения во вкладке «Упражнения»", color = Muted, fontSize = 12.sp)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatCard("Упражнения", exerciseCount.toString(), Modifier.weight(1f))
        StatCard("Тренировки", workoutCount.toString(), Modifier.weight(1f))
    }
    Spacer(Modifier.height(14.dp))
    Panel {
        Text("ПОСЛЕДНЯЯ ТРЕНИРОВКА", color = Muted, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        Text(lastWorkoutDate, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(14.dp))
    OutlinedButton(onClick = onExercises, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(8.dp))
        Text("Настроить упражнения")
    }
}

@Composable
fun ColumnScope.ExerciseListScreen(
    exercises: List<ExerciseRow>,
    suggestions: Map<Long, Double>,
    selected: Set<Long>,
    unit: String,
    onToggle: (Long) -> Unit,
    onAdd: () -> Unit,
    onDelete: (ExerciseRow) -> Unit,
    allowDelete: Boolean = true,
    trailing: (@Composable ColumnScope.() -> Unit)? = null
) {
    var pendingDelete by remember { mutableStateOf<ExerciseRow?>(null) }
    Header("Упражнения", "Отметь нужные для своей тренировки")
    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(6.dp))
        Text("Добавить упражнение")
    }
    Spacer(Modifier.height(10.dp))
    Text("Выбрано: ${selected.size}", color = Accent, fontWeight = FontWeight.SemiBold)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(exercises, key = { it.id }) { e ->
            val suggested = suggestions[e.id] ?: 0.0
            Row(
                Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).clickable { onToggle(e.id) }.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, fontWeight = FontWeight.SemiBold)
                    Text("${e.muscle} · ${e.sets} × ${e.reps}", color = Muted, fontSize = 12.sp)
                    Text(
                        if (e.lastWeight > 0) "Последний: ${fmt(GymViewModel.displayWeight(e.lastWeight, unit))} ${GymViewModel.unitLabel(unit)} · рекорд: ${fmt(GymViewModel.displayWeight(e.personalRecord, unit))} ${GymViewModel.unitLabel(unit)}"
                        else "Вес ещё не задан",
                        color = Accent, fontSize = 12.sp
                    )
                    if (suggested > e.lastWeight && e.lastWeight > 0) {
                        Text("Предлагаем увеличить до ${fmt(GymViewModel.displayWeight(suggested, unit))} ${GymViewModel.unitLabel(unit)}", color = Accent, fontSize = 11.sp)
                    }
                }
                Checkbox(checked = selected.contains(e.id), onCheckedChange = { onToggle(e.id) }, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg))
                if (allowDelete) {
                    IconButton(onClick = { pendingDelete = e }) {
                        Icon(Icons.Default.Delete, "Удалить", tint = Muted)
                    }
                }
            }
        }
    }
    trailing?.invoke(this)
    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Удалить упражнение?") },
            text = { Text("«${target.name}» будет удалено вместе со всеми его подходами в истории тренировок. Действие необратимо.") },
            confirmButton = {
                TextButton(onClick = { onDelete(target); pendingDelete = null }) { Text("Удалить", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Отмена") } },
            containerColor = SurfaceDark
        )
    }
}

@Composable
fun TemplatesScreen(
    templates: List<TemplateWithExercises>,
    exercises: List<ExerciseRow>,
    unit: String,
    onEdit: (TemplateWithExercises) -> Unit,
    onStart: (TemplateWithExercises) -> Unit
) {
    Header("Шаблоны A / B / C", "Настраивай состав, подходы и повторения")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        items(templates, key = { it.template.id }) { t ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.template.code, color = Accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.template.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("${t.items.size} упражнений · ${t.items.sumOf { it.sets }} подходов", color = Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                val names = exercises.associateBy { it.id }
                t.items.sortedBy { it.position }.forEach { item ->
                    Text("• ${names[item.exerciseId]?.name ?: "—"} — ${item.sets} × ${item.reps}", color = Muted, fontSize = 13.sp)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { onEdit(t) }, modifier = Modifier.fillMaxWidth()) { Text("Редактировать шаблон") }
                Spacer(Modifier.height(6.dp))
                Button(onClick = { onStart(t) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Начать тренировку ${t.template.code}")
                }
            }
        }
    }
}

@Composable
fun TemplateEditorDialog(
    template: TemplateWithExercises,
    exercises: List<ExerciseRow>,
    onDismiss: () -> Unit,
    onSave: (List<Triple<Long, Int, Int>>) -> Unit
) {
    var items by remember(template.template.id) {
        mutableStateOf(
            template.items.sortedBy { it.position }.mapNotNull { item ->
                exercises.firstOrNull { it.id == item.exerciseId }?.let { e -> TemplateItem(item.exerciseId, e.name, item.sets, item.reps) }
            }
        )
    }
    var addMenu by remember { mutableStateOf(false) }
    val available = exercises.filter { e -> items.none { it.exerciseId == e.id } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Шаблон ${template.template.code}") },
        text = {
            Column(Modifier.heightIn(max = 520.dp)) {
                Text("Добавляй упражнения, меняй порядок и настраивай объём работы.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEachIndexed { index, item ->
                        var setsText by remember(item.exerciseId) { mutableStateOf(item.sets.toString()) }
                        var repsText by remember(item.exerciseId) { mutableStateOf(item.reps.toString()) }
                        Column(Modifier.fillMaxWidth().background(Surface2, RoundedCornerShape(12.dp)).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = { if (index > 0) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index - 1, x) } }, enabled = index > 0, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↑") }
                                TextButton(onClick = { if (index < items.lastIndex) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index + 1, x) } }, enabled = index < items.lastIndex, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↓") }
                                TextButton(onClick = { items = items.filterNot { it.exerciseId == item.exerciseId } }, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("✕", color = Danger) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(setsText, { value ->
                                    val v = value.toIntOrNull()
                                    if (v == null) setsText = value
                                    else {
                                        val c = v.coerceIn(1, 10); setsText = c.toString()
                                        items = items.map { if (it.exerciseId == item.exerciseId) it.copy(sets = c) else it }
                                    }
                                }, Modifier.weight(1f), label = { Text("Подходы") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                                OutlinedTextField(repsText, { value ->
                                    val v = value.toIntOrNull()
                                    if (v == null) repsText = value
                                    else {
                                        val c = v.coerceIn(1, 100); repsText = c.toString()
                                        items = items.map { if (it.exerciseId == item.exerciseId) it.copy(reps = c) else it }
                                    }
                                }, Modifier.weight(1f), label = { Text("Повторения") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box {
                    OutlinedButton(onClick = { addMenu = true }, enabled = available.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Добавить упражнение")
                    }
                    androidx.compose.material3.DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                        available.forEach { e ->
                            androidx.compose.material3.DropdownMenuItem(text = { Text(e.name) }, onClick = {
                                items = items + TemplateItem(e.id, e.name, e.sets, e.reps)
                                addMenu = false
                            })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(items.map { Triple(it.exerciseId, it.sets, it.reps) }) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}

data class TemplateItem(val exerciseId: Long, val name: String, val sets: Int, val reps: Int)

@Composable
fun ColumnScope.WorkoutScreen(
    workoutId: Long?,
    workoutTitle: String,
    sets: List<WorkoutSetRow>,
    remaining: Int,
    exercises: List<ExerciseRow>,
    suggestions: Map<Long, Double>,
    unit: String,
    selected: Set<Long>,
    onToggle: (Long) -> Unit,
    onStart: (List<Long>) -> Unit,
    onUpdateSet: (Long, Double, Int, Boolean) -> Unit,
    onDeleteSet: (Long) -> Unit,
    onMoveExercise: (Long, Int) -> Unit = { _, _ -> },
    onAddToWorkout: (Long) -> Unit = {},
    onFinish: () -> Unit
) {
    if (workoutId == null) {
        Header("Зал", "Собери тренировку из выбранных упражнений")
        ExerciseListScreen(
            exercises = exercises,
            suggestions = suggestions,
            selected = selected,
            unit = unit,
            onToggle = onToggle,
            onAdd = {},
            onDelete = {},
            allowDelete = false,
            trailing = {
                Button(
                    onClick = { if (selected.isNotEmpty()) onStart(selected.toList()) },
                    enabled = selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)
                ) { Text("Начать · ${selected.size} упражн.") }
            }
        )
    } else {
        var restSeconds by remember { mutableStateOf(90) }
        Header("Тренировка", workoutTitle)
        val done = sets.count { it.done == 1 }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Выполнено", color = Muted)
            Text("$done / ${sets.size}", color = Accent, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { if (sets.isEmpty()) 0f else done.toFloat() / sets.size },
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), color = Accent, trackColor = Surface2
        )
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, null, tint = Accent)
                Spacer(Modifier.width(8.dp))
                Text("Отдых между подходами", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text(
                    if (remaining > 0) "${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}" else "Готов",
                    color = Accent, fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
                listOf(60, 90, 120).forEach { sec -> FilterChip(selected = restSeconds == sec, onClick = { restSeconds = sec }, label = { Text("${sec}с") }) }
                Button(onClick = { RestTimer.start(restSeconds) }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Text("Старт") }
                TextButton(onClick = { RestTimer.stop() }) { Text("Сброс") }
            }
        }
        var showAddToWorkout by remember { mutableStateOf(false) }
        val groups = remember(sets) { sets.groupBy { it.exerciseId }.values.toList() }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            groups.forEachIndexed { gi, group ->
                val exerciseId = group.first().exerciseId
                item(key = "head$exerciseId") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                        Text(group.first().exerciseName, Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        TextButton(
                            onClick = { onMoveExercise(exerciseId, -1) },
                            enabled = gi > 0,
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("↑", fontWeight = FontWeight.Bold) }
                        TextButton(
                            onClick = { onMoveExercise(exerciseId, 1) },
                            enabled = gi < groups.lastIndex,
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) { Text("↓", fontWeight = FontWeight.Bold) }
                    }
                }
                items(group, key = { it.id }) { s ->
                    SetRow(s, unit, onUpdateSet, onDeleteSet)
                }
            }
        }
        OutlinedButton(onClick = { showAddToWorkout = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(6.dp))
            Text("Добавить упражнение в тренировку")
        }
        Spacer(Modifier.height(6.dp))
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
            Icon(Icons.Default.Check, null)
            Spacer(Modifier.width(8.dp))
            Text("Завершить тренировку")
        }
        if (showAddToWorkout) {
            AddExerciseToWorkoutDialog(
                exercises = exercises,
                usedIds = sets.map { it.exerciseId }.toSet(),
                onDismiss = { showAddToWorkout = false },
                onSelect = { id -> onAddToWorkout(id); showAddToWorkout = false }
            )
        }
    }
}

@Composable
fun AddExerciseToWorkoutDialog(
    exercises: List<ExerciseRow>,
    usedIds: Set<Long>,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val available = exercises.filter { it.id !in usedIds }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить упражнение") },
        text = {
            if (available.isEmpty()) {
                Text("Все упражнения уже добавлены в тренировку.", color = Muted)
            } else {
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    available.forEach { e ->
                        Row(
                            Modifier.fillMaxWidth().background(Surface2, RoundedCornerShape(12.dp)).clickable { onSelect(e.id) }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(e.name, fontWeight = FontWeight.SemiBold)
                                Text("${e.muscle} · ${e.sets} × ${e.reps}", color = Muted, fontSize = 12.sp)
                            }
                            Icon(Icons.Default.Add, null, tint = Accent)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}

@Composable
fun SetRow(s: WorkoutSetRow, unit: String, onChange: (Long, Double, Int, Boolean) -> Unit, onDelete: (Long) -> Unit) {
    // Единица ввода подхода: по умолчанию — из профиля, но можно переключить на lb
    // для тренажёров с разметкой в фунтах. В базе вес всегда хранится в кг.
    var entryUnit by remember(s.id) { mutableStateOf(unit) }
    var weight by remember(s.id, s.weight, entryUnit) { mutableStateOf(if (s.weight == 0.0) "" else fmt(GymViewModel.displayWeight(s.weight, entryUnit))) }
    var reps by remember(s.id, s.reps) { mutableStateOf(s.reps.toString()) }
    fun parsedKg(): Double {
        val v = parseDecimal(weight) ?: return 0.0
        return GymViewModel.toKg(v, entryUnit)
    }
    Row(
        Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(42.dp)) { Text("${s.setNo}", color = Muted); Text("подх.", color = Muted, fontSize = 9.sp) }
        OutlinedTextField(
            weight, { weight = it; onChange(s.id, parsedKg(), reps.toIntOrNull() ?: 0, s.done == 1) },
            Modifier.weight(1f), label = { Text(GymViewModel.unitLabel(entryUnit)) }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        TextButton(
            onClick = { entryUnit = if (entryUnit == "LB") "KG" else "LB" },
            contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.width(44.dp)
        ) { Text(GymViewModel.unitLabel(if (entryUnit == "LB") "KG" else "LB"), color = Accent, fontSize = 12.sp) }
        Spacer(Modifier.width(3.dp))
        OutlinedTextField(
            reps, { reps = it; onChange(s.id, parsedKg(), it.toIntOrNull() ?: 0, s.done == 1) },
            Modifier.width(70.dp), label = { Text("повт.") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Spacer(Modifier.width(2.dp))
        Checkbox(
            checked = s.done == 1,
            onCheckedChange = { onChange(s.id, parsedKg(), reps.toIntOrNull() ?: 0, it) },
            colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg)
        )
        IconButton(onClick = { onDelete(s.id) }, modifier = Modifier.width(34.dp)) {
            Text("✕", color = Danger, fontSize = 15.sp)
        }
    }
}

@Composable
fun AddExerciseDialog(onDismiss: () -> Unit, onSave: (String, String, Int, Int) -> Unit) {
    var name by remember { mutableStateOf("") }; var muscle by remember { mutableStateOf("") }; var sets by remember { mutableStateOf("3") }; var reps by remember { mutableStateOf("10") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новое упражнение") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                OutlinedTextField(muscle, { muscle = it }, label = { Text("Группа мышц") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sets, { sets = it }, Modifier.weight(1f), label = { Text("Подходы") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(reps, { reps = it }, Modifier.weight(1f), label = { Text("Повторения") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = sets.toIntOrNull() ?: 3; val r = reps.toIntOrNull() ?: 10
                if (name.isNotBlank()) onSave(name.trim(), muscle.ifBlank { "Другое" }, s.coerceIn(1, 10), r.coerceIn(1, 100))
            }, enabled = name.isNotBlank()) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}
