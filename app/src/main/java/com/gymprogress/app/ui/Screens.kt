package com.gymprogress.app.ui

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.onFocusChanged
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

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.ExerciseListScreen(
    exercises: List<ExerciseRow>,
    suggestions: Map<Long, Double>,
    selected: Set<Long>,
    unit: String,
    onToggle: (Long) -> Unit,
    onAdd: () -> Unit,
    onArchive: (ExerciseRow) -> Unit,
    allowDelete: Boolean = true,
    onAttachPhoto: (ExerciseRow) -> Unit = {},
    trailing: (@Composable ColumnScope.() -> Unit)? = null
) {
    var pendingDelete by remember { mutableStateOf<ExerciseRow?>(null) }
    var detailsExercise by remember { mutableStateOf<ExerciseRow?>(null) }
    var query by remember { mutableStateOf("") }
    var muscleFilter by remember { mutableStateOf<String?>(null) }
    var compact by remember { mutableStateOf(false) }

    Header("Упражнения", "Отметь нужные для своей тренировки")
    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(6.dp))
        Text("Добавить упражнение")
    }
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        query, { query = it }, Modifier.fillMaxWidth(),
        label = { Text("Поиск по названию") }, singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) }
    )
    Spacer(Modifier.height(8.dp))
    val muscles = exercises.map { it.muscle }.filter { it.isNotBlank() }.distinct().sorted()
    if (muscles.isNotEmpty()) {
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = muscleFilter == null, onClick = { muscleFilter = null }, label = { Text("Все") })
            muscles.forEach { m ->
                FilterChip(selected = muscleFilter == m, onClick = { muscleFilter = if (muscleFilter == m) null else m }, label = { Text(m) })
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        Text("Выбрано: ${selected.size}", color = Accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        FilterChip(selected = compact, onClick = { compact = !compact }, label = { Text(if (compact) "Компактно" else "Подробно") })
    }
    val filtered = exercises
        .filter { muscleFilter == null || it.muscle == muscleFilter }
        .filter { query.isBlank() || it.name.contains(query.trim(), ignoreCase = true) }
        .sortedWith(compareBy({ it.muscle }, { it.name }))
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(filtered, key = { it.id }) { e ->
            val suggested = suggestions[e.id] ?: 0.0
            Row(
                Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).clickable { onToggle(e.id) }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExerciseImage(e.image, if (compact) 40.dp else 56.dp, fallbackName = e.name)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(e.name, fontWeight = FontWeight.SemiBold)
                    Text("${e.muscle} · ${e.sets} × ${e.reps}", color = Muted, fontSize = 12.sp)
                    if (!compact) {
                        Text(
                            if (e.lastWeight > 0) "Последний: ${fmt(GymViewModel.displayWeight(e.lastWeight, unit))} ${GymViewModel.unitLabel(unit)} · рекорд: ${fmt(GymViewModel.displayWeight(e.personalRecord, unit))} ${GymViewModel.unitLabel(unit)}"
                            else "Вес ещё не задан",
                            color = Accent, fontSize = 12.sp
                        )
                        if (suggested > e.lastWeight && e.lastWeight > 0) {
                            Text("Предлагаем увеличить до ${fmt(GymViewModel.displayWeight(suggested, unit))} ${GymViewModel.unitLabel(unit)}", color = Accent, fontSize = 11.sp)
                        }
                    }
                }
                if (allowDelete) {
                    TextButton(onClick = { onAttachPhoto(e) }, contentPadding = PaddingValues(horizontal = 2.dp)) { Text("📷", fontSize = 15.sp) }
                }
                IconButton(onClick = { detailsExercise = e }) {
                    Icon(Icons.Default.Info, contentDescription = "Техника выполнения", tint = Accent)
                }
                Checkbox(checked = selected.contains(e.id), onCheckedChange = { onToggle(e.id) }, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg))
                if (allowDelete) {
                    IconButton(onClick = { pendingDelete = e }) {
                        Icon(Icons.Default.Delete, "В архив", tint = Muted)
                    }
                }
            }
        }
    }
    trailing?.invoke(this)
    detailsExercise?.let { target ->
        val instruction = if (target.name.contains("планк", ignoreCase = true)) {
            "Упрись предплечьями в пол, локти держи под плечами. Выстрой тело в прямую линию, напряги пресс и ягодицы, не прогибай поясницу. Дыши ровно и удерживай положение заданное время."
        } else if (target.name.contains("жим", ignoreCase = true) || target.name.contains("press", ignoreCase = true)) {
            "Зафиксируй спину и стопы. Опускай рукояти подконтрольно, затем выжимай без рывков. Не отрывай спину от опоры."
        } else if (target.name.contains("тяга", ignoreCase = true) || target.name.contains("row", ignoreCase = true) || target.name.contains("pulldown", ignoreCase = true)) {
            "Сохраняй нейтральное положение спины. Начинай движение лопатками, тяни рукоять к корпусу и медленно возвращай её. Не используй инерцию."
        } else {
            "Сохраняй устойчивое положение корпуса, выполняй движение плавно и в комфортной амплитуде. Не используй рывки и контролируй возврат веса."
        }
        AlertDialog(
            onDismissRequest = { detailsExercise = null },
            title = { Text(target.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseImage(target.image, 180.dp, fallbackName = target.name)
                    Text("${target.muscle} · ${target.sets} подхода × ${target.reps} повторений", color = Muted, fontSize = 12.sp)
                    Text("Техника выполнения", fontWeight = FontWeight.SemiBold)
                    Text(instruction, fontSize = 13.sp)
                    Text("Начинай с лёгкой нагрузки и сначала отработай правильную технику.", color = Muted, fontSize = 12.sp)
                }
            },
            confirmButton = { TextButton(onClick = { detailsExercise = null }) { Text("Закрыть") } },
            containerColor = SurfaceDark
        )
    }
    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Убрать в архив?") },
            text = { Text("«${target.name}» скроется из каталога и списков выбора, но все подходы в истории тренировок сохранятся.") },
            confirmButton = {
                TextButton(onClick = { onArchive(target); pendingDelete = null }) { Text("В архив", color = Danger) }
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
    onCopy: (TemplateWithExercises) -> Unit,
    onCreate: () -> Unit,
    onStart: (TemplateWithExercises) -> Unit
) {
    Header("Шаблоны", "Рекомендуемая программа A / B / C и свои шаблоны")
    OutlinedButton(onClick = onCreate, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(6.dp))
        Text("Новый шаблон (D / E / F …)")
    }
    Spacer(Modifier.height(10.dp))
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
                    val rest = if (item.restSeconds > 0) " · отдых ${item.restSeconds}с" else ""
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        ExerciseImage(names[item.exerciseId]?.image, 30.dp, corner = 7.dp, fallbackName = names[item.exerciseId]?.name)
                        Spacer(Modifier.width(8.dp))
                        Text("${names[item.exerciseId]?.name ?: "—"} — ${item.sets} × ${item.reps}$rest", color = Muted, fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onEdit(t) }, modifier = Modifier.weight(1f)) { Text("Редактировать") }
                    OutlinedButton(onClick = { onCopy(t) }, modifier = Modifier.weight(1f)) { Text("Копировать") }
                }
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
fun NewTemplateDialog(onDismiss: () -> Unit, onCreate: (String, String) -> Unit) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Новый шаблон") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(code, { code = it }, label = { Text("Код (например D, E, F)") }, singleLine = true)
                OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = { if (code.isNotBlank()) onCreate(code, name.ifBlank { "Мой шаблон" }) }, enabled = code.isNotBlank()) { Text("Создать") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}

@Composable
fun TemplateEditorDialog(
    template: TemplateWithExercises,
    exercises: List<ExerciseRow>,
    onDismiss: () -> Unit,
    onSave: (String, List<TemplateItem>) -> Unit
) {
    var name by remember(template.template.id) { mutableStateOf(template.template.name) }
    var items by remember(template.template.id) {
        mutableStateOf(
            template.items.sortedBy { it.position }.mapNotNull { item ->
                exercises.firstOrNull { it.id == item.exerciseId }?.let { e -> TemplateItem(item.exerciseId, e.name, item.sets, item.reps, item.restSeconds) }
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
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Название шаблона") }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                Text("Добавляй упражнения, меняй порядок, настраивай объём и время отдыха.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEachIndexed { index, item ->
                        var setsText by remember(item.exerciseId) { mutableStateOf(item.sets.toString()) }
                        var repsText by remember(item.exerciseId) { mutableStateOf(item.reps.toString()) }
                        var restText by remember(item.exerciseId) { mutableStateOf(if (item.rest > 0) item.rest.toString() else "") }
                        Column(Modifier.fillMaxWidth().background(Surface2, RoundedCornerShape(12.dp)).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = { if (index > 0) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index - 1, x) } }, enabled = index > 0, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↑") }
                                TextButton(onClick = { if (index < items.lastIndex) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index + 1, x) } }, enabled = index < items.lastIndex, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↓") }
                                TextButton(onClick = { items = items.filterNot { it.exerciseId == item.exerciseId } }, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("✕", color = Danger) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                                        val c = v.coerceIn(1, 300); repsText = c.toString()
                                        items = items.map { if (it.exerciseId == item.exerciseId) it.copy(reps = c) else it }
                                    }
                                }, Modifier.weight(1f), label = { Text("Повторения") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                                OutlinedTextField(restText, { value ->
                                    val v = value.toIntOrNull()
                                    if (v == null) restText = value
                                    else {
                                        val c = v.coerceIn(0, 600); restText = if (c == 0) "" else c.toString()
                                        items = items.map { if (it.exerciseId == item.exerciseId) it.copy(rest = c) else it }
                                    }
                                }, Modifier.weight(1f), label = { Text("Отдых, с") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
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
                                items = items + TemplateItem(e.id, e.name, e.sets, e.reps, 90)
                                addMenu = false
                            })
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name.ifBlank { template.template.name }, items) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}

data class TemplateItem(val exerciseId: Long, val name: String, val sets: Int, val reps: Int, val rest: Int = 0)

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
            onArchive = {},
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
        val exercisesById = remember(exercises) { exercises.associateBy { it.id } }
        val groups = remember(sets) { sets.groupBy { it.exerciseId }.values.toList() }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            groups.forEachIndexed { gi, group ->
                val exerciseId = group.first().exerciseId
                val groupRest = group.first().restSeconds.takeIf { it > 0 }
                item(key = "head$exerciseId") {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) {
                        ExerciseImage(exercisesById[exerciseId]?.image, 44.dp, fallbackName = exercisesById[exerciseId]?.name)
                        if (exercisesById[exerciseId]?.image != null) Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(group.first().exerciseName, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            if (groupRest != null) {
                                Text("отдых ${groupRest}с", color = Muted, fontSize = 11.sp)
                            }
                        }
                        if (groupRest != null) {
                            TextButton(onClick = { RestTimer.start(groupRest) }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                                Icon(Icons.Default.Timer, null, tint = Accent)
                            }
                        }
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
    // Ввод хранится локально и уходит в базу только при потере фокуса,
    // нажатии «Готово» на клавиатуре или отметке подхода — так текст
    // и курсор не сбрасываются во время ввода.
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // Единица ввода подхода: по умолчанию — из профиля, но можно переключить на lb
    // для тренажёров с разметкой в фунтах. В базе вес всегда хранится в кг.
    var entryUnit by remember(s.id) { mutableStateOf(unit) }
    var weight by remember(s.id) { mutableStateOf(if (s.weight == 0.0) "" else fmt(GymViewModel.displayWeight(s.weight, entryUnit))) }
    var reps by remember(s.id) { mutableStateOf(if (s.reps > 0) s.reps.toString() else "") }
    val isTimed = s.exerciseName.contains("планк", ignoreCase = true)

    fun parsedKg(): Double {
        val v = parseDecimal(weight) ?: return 0.0
        return if (isTimed) 0.0 else GymViewModel.toKg(v, entryUnit)
    }
    fun commit(done: Boolean = s.done == 1) {
        onChange(s.id, parsedKg(), reps.toIntOrNull() ?: 0, done)
    }
    fun toggleUnit() {
        val kg = parsedKg()
        entryUnit = if (entryUnit == "LB") "KG" else "LB"
        weight = if (kg <= 0.0) "" else fmt(GymViewModel.displayWeight(kg, entryUnit))
        commit()
    }
    Row(
        Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.width(42.dp)) { Text("${s.setNo}", color = Muted); Text("подх.", color = Muted, fontSize = 9.sp) }
        if (!isTimed) {
            OutlinedTextField(
                weight, { weight = it },
                Modifier.weight(1f).onFocusChanged { if (!it.isFocused) commit() },
                label = { Text(GymViewModel.unitLabel(entryUnit)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            TextButton(
                onClick = { toggleUnit() },
                contentPadding = PaddingValues(horizontal = 4.dp),
                modifier = Modifier.width(44.dp)
            ) { Text(GymViewModel.unitLabel(if (entryUnit == "LB") "KG" else "LB"), color = Accent, fontSize = 12.sp) }
            Spacer(Modifier.width(3.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }
        OutlinedTextField(
            reps, { reps = it },
            Modifier.width(76.dp).onFocusChanged { if (!it.isFocused) commit() },
            label = { Text(if (isTimed) "сек." else if (s.targetReps > 0) "повт. из ${s.targetReps}" else "повт.") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = androidx.compose.ui.text.input.ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )
        Spacer(Modifier.width(2.dp))
        Checkbox(
            checked = s.done == 1,
            onCheckedChange = { commit(done = it) },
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

@Composable
private fun EditableHistorySetRow(
    id: Long, setNo: Int, initialWeightKg: Double, initialReps: Int, initiallyDone: Boolean,
    unit: String, onSave: (Long, Double, Int, Boolean, () -> Unit) -> Unit,
    onSaved: () -> Unit
) {
    var weight by remember(id) { mutableStateOf(fmt(GymViewModel.displayWeight(initialWeightKg, unit))) }
    var reps by remember(id) { mutableStateOf(initialReps.toString()) }
    var done by remember(id) { mutableStateOf(initiallyDone) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("#$setNo", color = Muted, fontSize = 11.sp)
        OutlinedTextField(weight, { weight = it }, Modifier.weight(1f), label = { Text(GymViewModel.unitLabel(unit)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedTextField(reps, { reps = it }, Modifier.width(66.dp), label = { Text("Повт.") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Checkbox(checked = done, onCheckedChange = { done = it })
        TextButton(onClick = { val w = parseDecimal(weight); val r = reps.toIntOrNull(); if (w != null && r != null && r >= 0) onSave(id, GymViewModel.toKg(w, unit), r, done) { onSaved() } }, contentPadding = PaddingValues(horizontal = 4.dp)) { Text("OK", color = Accent, fontSize = 12.sp) }
    }
}
@Composable
fun WorkoutDetailsDialog(
    workoutId: Long,
    unit: String,
    onDelete: (Long) -> Unit,
    onUpdateSet: (Long, Double, Int, Boolean, () -> Unit) -> Unit,
    onUpdateWorkout: (Long, String, Long) -> Unit,
    onDismiss: () -> Unit
) {
    val vm: GymViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    var details by remember(workoutId) { mutableStateOf<com.gymprogress.app.data.WorkoutDetails?>(null) }
    var reload by remember(workoutId) { mutableStateOf(0) }
    LaunchedEffect(workoutId, reload) {
        details = vm.workoutDetails(workoutId)
    }
    val d = details
    var editMode by remember(workoutId) { mutableStateOf(false) }
    var title by remember(workoutId) { mutableStateOf("") }
    LaunchedEffect(d?.workout?.title) { title = d?.workout?.title ?: "" }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d?.workout?.title ?: "Тренировка") },
        text = {
            if (d == null) {
                Text("Загрузка…", color = Muted)
            } else {
                Column(Modifier.heightIn(max = 500.dp).verticalScroll(rememberScrollState())) {
                    val dateStr = formatDate(d.workout.started, "dd.MM.yyyy HH:mm")
                    if (editMode) {
                        OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Название тренировки") }, singleLine = true)
                        Text("Дата: $dateStr", color = Muted, fontSize = 13.sp)
                    } else {
                        Text(dateStr, color = Muted, fontSize = 13.sp)
                    }
                    val fin = d.workout.finished
                    if (fin != null && fin > d.workout.started) {
                        val mins = (fin - d.workout.started) / 60000
                        Text("Продолжительность: ~${mins} мин", color = Muted, fontSize = 13.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    val wUnit = GymViewModel.unitLabel(unit)
                    val volume = GymViewModel.displayWeight(d.volume, unit)
                    Text("Объём (Σ вес × повторения): ${fmt(volume)} $wUnit", color = Accent, fontWeight = FontWeight.SemiBold)
                    d.prevVolume?.let { prev ->
                        val delta = d.volume - prev
                        val sign = if (delta >= 0) "+" else ""
                        Text(
                            "Предыдущая такая же тренировка: ${fmt(GymViewModel.displayWeight(prev, unit))} $wUnit ($sign${fmt(GymViewModel.displayWeight(delta, unit))})",
                            color = Muted, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    d.sets.groupBy { it.exerciseName }.forEach { (name, group) ->
                        Text(name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        group.forEach { s ->
                            val mark = if (s.done == 1) "✓" else "○"
                            val target = if (s.targetReps > 0 && s.targetReps != s.reps) " (цель ${s.targetReps})" else ""
                            if (editMode) {
                                EditableHistorySetRow(
                                    s.id, s.setNo, s.weight, s.reps, s.done == 1, unit,
                                    onSave = { id, weight, reps, done, onUpdated -> onUpdateSet(id, weight, reps, done, onUpdated) },
                                    onSaved = { reload++ }
                                )
                            } else {
                                val resultText = if (s.exerciseName.contains("планк", ignoreCase = true)) {
                                    "  $mark подход ${s.setNo}: ${s.reps} сек"
                                } else {
                                    "  $mark подход ${s.setNo}: ${fmt(GymViewModel.displayWeight(s.weight, unit))} $wUnit × ${s.reps}$target"
                                }
                                Text(
                                    resultText,
                                    color = if (s.done == 1) androidx.compose.ui.graphics.Color.White else Muted,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { editMode = !editMode }) { Text(if (editMode) "Готово" else "Изменить") }
                TextButton(onClick = { onDelete(workoutId); onDismiss() }) { Text("Удалить", color = Danger) }
            }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (editMode && d != null) TextButton(onClick = { onUpdateWorkout(workoutId, title, d.workout.started); editMode = false }) { Text("Сохранить название", color = Accent) }
                TextButton(onClick = onDismiss) { Text("Закрыть") }
            }
        },
        containerColor = SurfaceDark
    )
}
