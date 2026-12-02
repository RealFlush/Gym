package com.gymprogress.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Bg = Color(0xFF101114)
private val SurfaceDark = Color(0xFF1B1D22)
private val Surface2 = Color(0xFF252830)
private val Accent = Color(0xFFB7F36B)
private val Muted = Color(0xFF9BA1AC)

class MainActivity : ComponentActivity() {
    private lateinit var db: GymDb
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = GymDb(this)
        setContent { GymApp(db) }
    }
}

data class Exercise(val id: Long, val name: String, val muscle: String, val defaultSets: Int, val defaultReps: Int, val lastWeight: Double, val suggestedWeight: Double, val personalRecord: Double)
data class WorkoutSet(val id: Long, val exerciseId: Long, val exerciseName: String, val setNo: Int, val weight: Double, val reps: Int, val done: Boolean)
data class ProgressPoint(val label: String, val weight: Double)
data class TemplateExercise(val exerciseId: Long, val name: String, val sets: Int, val reps: Int)
data class TrainingTemplate(val id: Long, val code: String, val name: String, val items: List<TemplateExercise>)
data class BodyPoint(val label: String, val weight: Double)

class GymDb(context: android.content.Context) : SQLiteOpenHelper(context, "gym_progress.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        createCoreTables(db)
        seedExercises(db)
        seedTemplates(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createTemplateTables(db)
            seedTemplates(db)
        }
        if (oldVersion == 2) {
            db.execSQL("ALTER TABLE template_exercises ADD COLUMN sets INTEGER NOT NULL DEFAULT 3")
            db.execSQL("ALTER TABLE template_exercises ADD COLUMN reps INTEGER NOT NULL DEFAULT 10")
            db.execSQL("UPDATE template_exercises SET sets=COALESCE((SELECT sets FROM exercises WHERE exercises.id=template_exercises.exercise_id),3), reps=COALESCE((SELECT reps FROM exercises WHERE exercises.id=template_exercises.exercise_id),10)")
        }
    }
    private fun createCoreTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE exercises(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, muscle TEXT NOT NULL, sets INTEGER NOT NULL, reps INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE workouts(id INTEGER PRIMARY KEY AUTOINCREMENT, started INTEGER NOT NULL, title TEXT NOT NULL)")
        db.execSQL("CREATE TABLE workout_sets(id INTEGER PRIMARY KEY AUTOINCREMENT, workout_id INTEGER NOT NULL, exercise_id INTEGER NOT NULL, set_no INTEGER NOT NULL, weight REAL NOT NULL, reps INTEGER NOT NULL, done INTEGER NOT NULL DEFAULT 0)")
        createTemplateTables(db)
    }
    private fun createTemplateTables(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS templates(id INTEGER PRIMARY KEY AUTOINCREMENT, code TEXT NOT NULL UNIQUE, name TEXT NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS template_exercises(template_id INTEGER NOT NULL, exercise_id INTEGER NOT NULL, position INTEGER NOT NULL, sets INTEGER NOT NULL DEFAULT 3, reps INTEGER NOT NULL DEFAULT 10, PRIMARY KEY(template_id, exercise_id))")
        db.execSQL("CREATE TABLE IF NOT EXISTS body_weight(id INTEGER PRIMARY KEY AUTOINCREMENT, measured_at INTEGER NOT NULL, weight REAL NOT NULL)")
    }
    private fun seedExercises(db: SQLiteDatabase) {
        val starter = listOf(
            arrayOf("Shoulder Press", "Плечи", "3", "10"), arrayOf("Incline Press", "Грудь", "3", "10"),
            arrayOf("Seated Row", "Спина", "3", "12"), arrayOf("Lat Pulldown", "Спина", "3", "12"),
            arrayOf("Leg Curl", "Ноги", "3", "12"), arrayOf("Leg Press", "Ноги", "3", "12"),
            arrayOf("Chest Press", "Грудь", "3", "10"), arrayOf("Biceps Curl", "Бицепс", "3", "12"),
            arrayOf("Triceps Extension", "Трицепс", "3", "12"), arrayOf("Romanian Deadlift", "Ноги / ягодицы", "3", "12")
        )
        starter.forEach { a -> db.insert("exercises", null, ContentValues().apply { put("name", a[0]); put("muscle", a[1]); put("sets", a[2].toInt()); put("reps", a[3].toInt()) }) }
    }
    private fun seedTemplates(db: SQLiteDatabase) {
        val plans = listOf(
            Triple("A", "Верх тела · жим и тяга", listOf("Incline Press", "Shoulder Press", "Seated Row", "Lat Pulldown", "Triceps Extension", "Biceps Curl")),
            Triple("B", "Ноги и ягодицы", listOf("Leg Press", "Leg Curl", "Romanian Deadlift")),
            Triple("C", "Смешанная тренировка", listOf("Chest Press", "Lat Pulldown", "Shoulder Press", "Leg Curl", "Biceps Curl", "Triceps Extension"))
        )
        plans.forEach { (code, name, exerciseNames) ->
            val id = db.insertWithOnConflict("templates", null, ContentValues().apply { put("code", code); put("name", name) }, SQLiteDatabase.CONFLICT_IGNORE)
            val templateId = if (id == -1L) db.rawQuery("SELECT id FROM templates WHERE code=?", arrayOf(code)).use { c -> c.moveToFirst(); c.getLong(0) } else id
            exerciseNames.forEachIndexed { index, exerciseName ->
                db.rawQuery("SELECT id FROM exercises WHERE name=? LIMIT 1", arrayOf(exerciseName)).use { c -> if (c.moveToFirst()) db.insertWithOnConflict("template_exercises", null, ContentValues().apply { put("template_id", templateId); put("exercise_id", c.getLong(0)); put("position", index); put("sets", 3); put("reps", 10) }, SQLiteDatabase.CONFLICT_IGNORE) }
            }
        }
    }
    fun exercises(): List<Exercise> {
        val out = mutableListOf<Exercise>()
        readableDatabase.rawQuery("SELECT e.id,e.name,e.muscle,e.sets,e.reps,COALESCE((SELECT ws.weight FROM workout_sets ws WHERE ws.exercise_id=e.id AND ws.done=1 ORDER BY ws.id DESC LIMIT 1),0),COALESCE((SELECT MAX(ws2.weight) FROM workout_sets ws2 WHERE ws2.exercise_id=e.id AND ws2.done=1),0) FROM exercises e ORDER BY e.name", null).use { c ->
            while (c.moveToNext()) {
                val last = c.getDouble(5); val pr = c.getDouble(6)
                out.add(Exercise(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4), last, suggestedWeight(c.getLong(0), last, c.getInt(4)), pr))
            }
        }
        return out
    }
    fun addExercise(name: String, muscle: String, sets: Int, reps: Int) {
        writableDatabase.insert("exercises", null, ContentValues().apply { put("name", name); put("muscle", muscle); put("sets", sets); put("reps", reps) })
    }
    private fun suggestedWeight(exerciseId: Long, lastWeight: Double, targetReps: Int): Double {
        if (lastWeight <= 0) return 0.0
        // Учитываем только тренировки, где упражнение реально выполнялось: незавершённые/брошенные занятия не должны ломать прогрессию.
        val result = readableDatabase.rawQuery("SELECT ws.workout_id, COUNT(*), SUM(CASE WHEN ws.done=1 AND ws.reps>=? THEN 1 ELSE 0 END), MAX(CASE WHEN ws.done=1 THEN ws.weight END) FROM workout_sets ws JOIN workouts w ON w.id=ws.workout_id WHERE ws.exercise_id=? AND ws.workout_id IN (SELECT workout_id FROM workout_sets WHERE exercise_id=? AND done=1) GROUP BY ws.workout_id ORDER BY w.started DESC LIMIT 1", arrayOf(targetReps.toString(), exerciseId.toString(), exerciseId.toString())).use { c ->
            if (c.moveToFirst()) Triple(c.getInt(1), c.getInt(2), c.getDouble(3)) else null
        } ?: return lastWeight
        return if (result.first > 0 && result.first == result.second) result.third + if (result.third < 40) 1.25 else 2.5 else lastWeight
    }
    fun templates(): List<TrainingTemplate> {
        val out = mutableListOf<TrainingTemplate>()
        readableDatabase.rawQuery("SELECT id,code,name FROM templates ORDER BY code", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0); val items = mutableListOf<TemplateExercise>()
                readableDatabase.rawQuery("SELECT te.exercise_id,e.name,te.sets,te.reps FROM template_exercises te JOIN exercises e ON e.id=te.exercise_id WHERE te.template_id=? ORDER BY te.position", arrayOf(id.toString())).use { ec ->
                    while (ec.moveToNext()) items.add(TemplateExercise(ec.getLong(0), ec.getString(1), ec.getInt(2), ec.getInt(3)))
                }
                out.add(TrainingTemplate(id, c.getString(1), c.getString(2), items))
            }
        }
        return out
    }
    fun saveTemplateItems(templateId: Long, items: List<TemplateExercise>) {
        val d = writableDatabase
        d.beginTransaction()
        try {
            d.delete("template_exercises", "template_id=?", arrayOf(templateId.toString()))
            items.distinctBy { it.exerciseId }.forEachIndexed { index, item ->
                d.insert("template_exercises", null, ContentValues().apply {
                    put("template_id", templateId); put("exercise_id", item.exerciseId); put("position", index)
                    put("sets", item.sets.coerceIn(1, 10)); put("reps", item.reps.coerceIn(1, 100))
                })
            }
            d.setTransactionSuccessful()
        } finally { d.endTransaction() }
    }
    fun startWorkout(template: TrainingTemplate, title: String): Long {
        val d = writableDatabase
        val wid = d.insert("workouts", null, ContentValues().apply { put("started", System.currentTimeMillis()); put("title", title) })
        val all = exercises().associateBy { it.id }
        template.items.forEach { item ->
            val e = all[item.exerciseId] ?: return@forEach
            repeat(item.sets.coerceIn(1, 10)) { i -> d.insert("workout_sets", null, ContentValues().apply {
                put("workout_id", wid); put("exercise_id", item.exerciseId); put("set_no", i + 1)
                put("weight", e.suggestedWeight); put("reps", item.reps.coerceIn(1, 100)); put("done", 0)
            }) }
        }
        return wid
    }
    fun startWorkout(ids: List<Long>, title: String = "Тренировка"): Long {
        val d = writableDatabase
        val wid = d.insert("workouts", null, ContentValues().apply { put("started", System.currentTimeMillis()); put("title", title) })
        val all = exercises().associateBy { it.id }
        ids.forEach { id ->
            val e = all[id] ?: return@forEach
            repeat(e.defaultSets) { i -> d.insert("workout_sets", null, ContentValues().apply { put("workout_id", wid); put("exercise_id", id); put("set_no", i + 1); put("weight", e.suggestedWeight); put("reps", e.defaultReps); put("done", 0) }) }
        }
        return wid
    }
    fun sets(workoutId: Long): List<WorkoutSet> {
        val out = mutableListOf<WorkoutSet>()
        readableDatabase.rawQuery("SELECT ws.id,ws.exercise_id,e.name,ws.set_no,ws.weight,ws.reps,ws.done FROM workout_sets ws JOIN exercises e ON e.id=ws.exercise_id WHERE ws.workout_id=? ORDER BY ws.id", arrayOf(workoutId.toString())).use { c ->
            while (c.moveToNext()) out.add(WorkoutSet(c.getLong(0), c.getLong(1), c.getString(2), c.getInt(3), c.getDouble(4), c.getInt(5), c.getInt(6) == 1))
        }
        return out
    }
    fun updateSet(id: Long, weight: Double, reps: Int, done: Boolean) {
        writableDatabase.update("workout_sets", ContentValues().apply { put("weight", weight); put("reps", reps); put("done", if (done) 1 else 0) }, "id=?", arrayOf(id.toString()))
    }
    fun history(exerciseId: Long): List<ProgressPoint> {
        val out = mutableListOf<ProgressPoint>()
        readableDatabase.rawQuery("SELECT w.started, MAX(ws.weight) FROM workouts w JOIN workout_sets ws ON ws.workout_id=w.id WHERE ws.done=1 AND ws.exercise_id=? GROUP BY w.id ORDER BY w.started DESC LIMIT 20", arrayOf(exerciseId.toString())).use { c ->
            while (c.moveToNext()) out.add(ProgressPoint(SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(c.getLong(0))), c.getDouble(1)))
        }
        return out.reversed()
    }
    fun bodyHistory(): List<BodyPoint> {
        val out = mutableListOf<BodyPoint>()
        readableDatabase.rawQuery("SELECT measured_at,weight FROM body_weight ORDER BY measured_at DESC LIMIT 30", null).use { c -> while (c.moveToNext()) out.add(BodyPoint(SimpleDateFormat("dd.MM", Locale.getDefault()).format(Date(c.getLong(0))), c.getDouble(1))) }
        return out.reversed()
    }
    fun addBodyWeight(weight: Double) { writableDatabase.insert("body_weight", null, ContentValues().apply { put("measured_at", System.currentTimeMillis()); put("weight", weight) }) }
    fun personalRecord(exerciseId: Long): Double = readableDatabase.rawQuery("SELECT COALESCE(MAX(weight),0) FROM workout_sets WHERE exercise_id=? AND done=1", arrayOf(exerciseId.toString())).use { c -> c.moveToFirst(); c.getDouble(0) }
    fun workoutCount(): Int = readableDatabase.rawQuery("SELECT COUNT(*) FROM workouts", null).use { c -> c.moveToFirst(); c.getInt(0) }
    fun lastWorkoutDate(): String = readableDatabase.rawQuery("SELECT MAX(started) FROM workouts", null).use { c -> if (c.moveToFirst() && !c.isNull(0)) SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(c.getLong(0))) else "Пока нет тренировок" }
    fun exportCsv(): String {
        val sb = StringBuilder("\uFEFFДата;Тренировка;Упражнение;Подход;Вес, кг;Повторения;Выполнено\r\n")
        readableDatabase.rawQuery("SELECT w.started,w.title,e.name,ws.set_no,ws.weight,ws.reps,ws.done FROM workout_sets ws JOIN workouts w ON w.id=ws.workout_id JOIN exercises e ON e.id=ws.exercise_id ORDER BY w.started,ws.id", null).use { c ->
            while (c.moveToNext()) {
                val date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(c.getLong(0)))
                val values = listOf(date, c.getString(1), c.getString(2), c.getInt(3).toString(), fmtCsv(c.getDouble(4)), c.getInt(5).toString(), if (c.getInt(6) == 1) "Да" else "Нет")
                sb.append(values.joinToString(";") { "\"${it.replace("\"", "\"\"")}\"" }).append("\r\n")
            }
        }
        sb.append("\r\nДата;Вес тела, кг\r\n")
        readableDatabase.rawQuery("SELECT measured_at,weight FROM body_weight ORDER BY measured_at", null).use { c -> while (c.moveToNext()) sb.append(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(c.getLong(0)))).append(';').append(fmtCsv(c.getDouble(1))).append("\r\n") }
        return sb.toString()
    }
}

@Composable fun GymApp(db: GymDb) {
    var tab by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    var activeWorkout by remember { mutableStateOf<Long?>(null) }
    var activeTitle by remember { mutableStateOf("Тренировка") }
    var showAdd by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<TrainingTemplate?>(null) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    val scrollState = androidx.compose.foundation.rememberScrollState()
    val exercises = remember(refresh) { db.exercises() }
    val templates = remember(refresh) { db.templates() }
    val appContext = androidx.compose.ui.platform.LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) runCatching { appContext.contentResolver.openOutputStream(uri)?.use { it.write(db.exportCsv().toByteArray(Charsets.UTF_8)) } }
    }
    MaterialTheme(colorScheme = darkColorScheme(primary = Accent, background = Bg, surface = SurfaceDark, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = SurfaceDark, contentColor = Color.White) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Главная") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.List, null) }, label = { Text("Упражнения") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.FitnessCenter, null) }, label = { Text("Планы") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.PlayArrow, null) }, label = { Text("Зал") })
                NavigationBarItem(selected = tab == 4, onClick = { tab = 4 }, icon = { Icon(Icons.Default.Insights, null) }, label = { Text("Прогресс") })
            }
        }) { padding ->
            // Главная и прогресс не содержат ленивых списков, поэтому их можно прокручивать целиком.
            val scrollable = tab == 0 || tab == 4
            Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp).then(if (scrollable) Modifier.verticalScroll(scrollState) else Modifier)) {
                Spacer(Modifier.height(18.dp))
                when (tab) {
                    0 -> HomeScreen(db, exercises.size, onStart = { if (selected.isNotEmpty()) { activeTitle = "Своя тренировка"; activeWorkout = db.startWorkout(selected.toList(), activeTitle); selected = emptySet(); tab = 3; refresh++ } else tab = 1 }, onExercises = { tab = 1 }, onPlans = { tab = 2 })
                    1 -> ExerciseScreen(exercises, onAdd = { showAdd = true }, onToggle = { id -> selected = if (selected.contains(id)) selected - id else selected + id }, selected = selected)
                    2 -> TemplatesScreen(templates, onEdit = { editingTemplate = it }, onStart = { t -> activeTitle = "${t.code} · ${t.name}"; activeWorkout = db.startWorkout(t, activeTitle); tab = 3; refresh++ })
                    3 -> WorkoutScreen(db, activeWorkout, activeTitle, onStart = { ids -> activeTitle = "Своя тренировка"; activeWorkout = db.startWorkout(ids, activeTitle); refresh++ }, onRefresh = { refresh++ }, onFinish = { activeWorkout = null; refresh++; tab = 0 }, exercises = exercises)
                    4 -> ProgressScreen(db, exercises, onExport = { exportLauncher.launch("gym_progress_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.csv") }, onRefresh = { refresh++ })
                }
            }
        }
        if (showAdd) AddExerciseDialog(onDismiss = { showAdd = false }, onSave = { n, m, s, r -> db.addExercise(n, m, s, r); showAdd = false; refresh++ })
        editingTemplate?.let { template ->
            TemplateEditorDialog(template, exercises, onDismiss = { editingTemplate = null }, onSave = { items ->
                db.saveTemplateItems(template.id, items); editingTemplate = null; refresh++
            })
        }
    }
}

@Composable fun Header(title: String, subtitle: String? = null) {
    Text(title, fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
    if (subtitle != null) { Spacer(Modifier.height(4.dp)); Text(subtitle, color = Muted, fontSize = 13.sp) }
    Spacer(Modifier.height(18.dp))
}
@Composable fun Panel(content: @Composable ColumnScope.() -> Unit) { Column(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(20.dp)).padding(16.dp), content = content) }
@Composable fun HomeScreen(db: GymDb, exerciseCount: Int, onStart: () -> Unit, onExercises: () -> Unit, onPlans: () -> Unit) {
    Header("Gym Progress", "Твой тренировочный дневник")
    Panel {
        Text("ГОТОВ К ТРЕНИРОВКЕ?", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp)); Text("Сегодня — шаг к новому рекорду", fontSize = 21.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(8.dp)); Text("Начать свою тренировку", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(8.dp)); OutlinedButton(onClick = onPlans, modifier = Modifier.fillMaxWidth()) { Text("Выбрать шаблон A / B / C") }
        Text("Сначала отметь упражнения во вкладке «Упражнения»", color = Muted, fontSize = 12.sp)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatCard("Упражнения", exerciseCount.toString(), Modifier.weight(1f)); StatCard("Тренировки", db.workoutCount().toString(), Modifier.weight(1f)) }
    Spacer(Modifier.height(14.dp)); Panel { Text("ПОСЛЕДНЯЯ ТРЕНИРОВКА", color = Muted, fontSize = 12.sp); Spacer(Modifier.height(8.dp)); Text(db.lastWorkoutDate(), fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
    Spacer(Modifier.height(14.dp)); OutlinedButton(onClick = onExercises, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.List, null); Spacer(Modifier.width(8.dp)); Text("Настроить упражнения") }
}
@Composable fun StatCard(label: String, value: String, modifier: Modifier = Modifier) { Column(modifier.background(SurfaceDark, RoundedCornerShape(18.dp)).padding(16.dp)) { Text(label, color = Muted, fontSize = 12.sp); Spacer(Modifier.height(8.dp)); Text(value, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Accent) } }

@Composable fun ExerciseScreen(exercises: List<Exercise>, selected: Set<Long>, onToggle: (Long) -> Unit, onAdd: () -> Unit) {
    Header("Упражнения", "Выбери упражнения для своей тренировки")
    Button(onClick = onAdd, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить упражнение") }
    Spacer(Modifier.height(10.dp)); Text("Выбрано: ${selected.size}", color = Accent, fontWeight = FontWeight.SemiBold)
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(exercises, key = { it.id }) { e ->
            Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(16.dp)).clickable { onToggle(e.id) }.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(e.name, fontWeight = FontWeight.SemiBold); Text("${e.muscle} · ${e.defaultSets} × ${e.defaultReps}", color = Muted, fontSize = 12.sp)
                    Text(if (e.lastWeight > 0) "Последний вес: ${fmt(e.lastWeight)} кг · рекорд: ${fmt(e.personalRecord)} кг" else "Вес ещё не задан", color = Accent, fontSize = 12.sp)
                    if (e.suggestedWeight > e.lastWeight && e.lastWeight > 0) Text("Предлагаем увеличить до ${fmt(e.suggestedWeight)} кг", color = Accent, fontSize = 11.sp)
                }
                Checkbox(checked = selected.contains(e.id), onCheckedChange = { onToggle(e.id) }, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg))
            }
        }
    }
}

@Composable fun TemplatesScreen(templates: List<TrainingTemplate>, onEdit: (TrainingTemplate) -> Unit, onStart: (TrainingTemplate) -> Unit) {
    Header("Шаблоны A / B / C", "Настраивай состав, подходы и повторения")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 18.dp)) {
        items(templates, key = { it.id }) { t ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.code, color = Accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text(t.name, fontWeight = FontWeight.Bold, fontSize = 17.sp); Text("${t.items.size} упражнений · ${t.items.sumOf { it.sets }} подходов", color = Muted, fontSize = 12.sp) }
                }
                Spacer(Modifier.height(10.dp))
                t.items.forEach { item -> Text("• ${item.name} — ${item.sets} × ${item.reps}", color = Muted, fontSize = 13.sp) }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = { onEdit(t) }, modifier = Modifier.fillMaxWidth()) { Text("Редактировать шаблон") }
                Spacer(Modifier.height(6.dp))
                Button(onClick = { onStart(t) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Начать тренировку ${t.code}") }
            }
        }
    }
}

@Composable fun TemplateEditorDialog(template: TrainingTemplate, exercises: List<Exercise>, onDismiss: () -> Unit, onSave: (List<TemplateExercise>) -> Unit) {
    var items by remember(template.id) { mutableStateOf(template.items) }
    var addMenu by remember { mutableStateOf(false) }
    val available = exercises.filter { e -> items.none { it.exerciseId == e.id } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Шаблон ${template.code}") },
        text = {
            Column(Modifier.heightIn(max = 520.dp)) {
                Text("Добавляй упражнения, меняй порядок и настраивай объём работы.", color = Muted, fontSize = 12.sp)
                Spacer(Modifier.height(10.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(androidx.compose.foundation.rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items.forEachIndexed { index, item ->
                        var setsText by remember(item.exerciseId) { mutableStateOf(item.sets.toString()) }
                        var repsText by remember(item.exerciseId) { mutableStateOf(item.reps.toString()) }
                        Column(Modifier.fillMaxWidth().background(Surface2, RoundedCornerShape(12.dp)).padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                                TextButton(onClick = { if (index > 0) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index - 1, x) } }, enabled = index > 0, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↑") }
                                TextButton(onClick = { if (index < items.lastIndex) items = items.toMutableList().also { val x = it.removeAt(index); it.add(index + 1, x) } }, enabled = index < items.lastIndex, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("↓") }
                                TextButton(onClick = { items = items.filterNot { it.exerciseId == item.exerciseId } }, contentPadding = PaddingValues(horizontal = 5.dp)) { Text("✕", color = Color(0xFFFF7777)) }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                // Текст поля сразу приводится к допустимому диапазону, чтобы на экране было то же значение, что сохранится.
                                OutlinedTextField(setsText, { value ->
                                    val v = value.toIntOrNull()
                                    if (v == null) setsText = value
                                    else { val c = v.coerceIn(1, 10); setsText = c.toString(); items = items.map { if (it.exerciseId == item.exerciseId) it.copy(sets = c) else it } }
                                }, Modifier.weight(1f), label = { Text("Подходы") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                                OutlinedTextField(repsText, { value ->
                                    val v = value.toIntOrNull()
                                    if (v == null) repsText = value
                                    else { val c = v.coerceIn(1, 100); repsText = c.toString(); items = items.map { if (it.exerciseId == item.exerciseId) it.copy(reps = c) else it } }
                                }, Modifier.weight(1f), label = { Text("Повторения") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Box {
                    OutlinedButton(onClick = { addMenu = true }, enabled = available.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(6.dp)); Text("Добавить упражнение") }
                    DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                        available.forEach { e -> DropdownMenuItem(text = { Text(e.name) }, onClick = {
                            items = items + TemplateExercise(e.id, e.name, e.defaultSets, e.defaultReps); addMenu = false
                        }) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onSave(items) }) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        containerColor = SurfaceDark
    )
}

@Composable fun ColumnScope.WorkoutScreen(db: GymDb, workoutId: Long?, workoutTitle: String, onStart: (List<Long>) -> Unit, onRefresh: () -> Unit, onFinish: () -> Unit, exercises: List<Exercise>) {
    var chosen by remember { mutableStateOf(setOf<Long>()) }
    var localRefresh by remember { mutableIntStateOf(0) }
    var restSeconds by remember { mutableIntStateOf(90) }
    var remaining by remember { mutableIntStateOf(0) }
    LaunchedEffect(remaining) { if (remaining > 0) { delay(1000); remaining-- } }
    Header("Тренировка", if (workoutId == null) "Собери тренировку на сегодня" else workoutTitle)
    if (workoutId == null) {
        Text("Выбери упражнения", color = Muted)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(exercises, key = { it.id }) { e -> Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).clickable { chosen = if (chosen.contains(e.id)) chosen - e.id else chosen + e.id }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) { Text(e.name, Modifier.weight(1f)); Checkbox(chosen.contains(e.id), { chosen = if (it) chosen + e.id else chosen - e.id }) } }
        }
        Button(onClick = { if (chosen.isNotEmpty()) onStart(chosen.toList()) }, enabled = chosen.isNotEmpty(), modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Text("Начать · ${chosen.size} упражн.") }
    } else {
        val sets = remember(workoutId, localRefresh) { db.sets(workoutId) }
        val done = sets.count { it.done }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text("Выполнено", color = Muted); Text("$done / ${sets.size}", color = Accent, fontWeight = FontWeight.Bold) }
        LinearProgressIndicator(progress = { if (sets.isEmpty()) 0f else done.toFloat() / sets.size }, modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), color = Accent, trackColor = Surface2)
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Timer, null, tint = Accent); Spacer(Modifier.width(8.dp)); Text("Отдых между подходами", fontWeight = FontWeight.SemiBold); Spacer(Modifier.weight(1f)); Text(if (remaining > 0) "${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}" else "Готов", color = Accent, fontWeight = FontWeight.Bold) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) { listOf(60, 90, 120).forEach { sec -> FilterChip(selected = restSeconds == sec, onClick = { restSeconds = sec }, label = { Text("${sec}с") }) }; Button(onClick = { remaining = restSeconds }, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Text("Старт") }; TextButton(onClick = { remaining = 0 }) { Text("Сброс") } }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            sets.groupBy { it.exerciseId }.forEach { (_, group) ->
                item(key = "head${group.first().exerciseId}") { Text(group.first().exerciseName, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)) }
                items(group, key = { it.id }) { s -> SetRow(s) { w, r, d -> db.updateSet(s.id, w, r, d); if (d != s.done) { localRefresh++; onRefresh() }; if (d && !s.done) remaining = restSeconds } }
            }
        }
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Icon(Icons.Default.Check, null); Spacer(Modifier.width(8.dp)); Text("Завершить тренировку") }
    }
}

@Composable fun SetRow(s: WorkoutSet, onChange: (Double, Int, Boolean) -> Unit) {
    var weight by remember(s.id, s.weight) { mutableStateOf(if (s.weight == 0.0) "" else fmt(s.weight)) }
    var reps by remember(s.id, s.reps) { mutableStateOf(s.reps.toString()) }
    Row(Modifier.fillMaxWidth().background(SurfaceDark, RoundedCornerShape(14.dp)).padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(42.dp)) { Text("${s.setNo}", color = Muted); Text("подх.", color = Muted, fontSize = 9.sp) }
        OutlinedTextField(weight, { weight = it; onChange(parseDecimal(it) ?: 0.0, reps.toIntOrNull() ?: 0, s.done) }, Modifier.weight(1f), label = { Text("кг") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Spacer(Modifier.width(7.dp)); OutlinedTextField(reps, { reps = it; onChange(parseDecimal(weight) ?: 0.0, it.toIntOrNull() ?: 0, s.done) }, Modifier.width(75.dp), label = { Text("повт.") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Spacer(Modifier.width(4.dp)); Checkbox(checked = s.done, onCheckedChange = { onChange(parseDecimal(weight) ?: 0.0, reps.toIntOrNull() ?: 0, it) }, colors = CheckboxDefaults.colors(checkedColor = Accent, checkmarkColor = Bg))
    }
}

@Composable fun ProgressScreen(db: GymDb, exercises: List<Exercise>, onExport: () -> Unit, onRefresh: () -> Unit) {
    Header("Прогресс", "Рабочие веса, рекорды и масса тела")
    // Выбор упражнения хранится отдельно, поэтому не сбрасывается после каждого обновления списка.
    var pickedExercise by remember { mutableStateOf<Long?>(null) }
    val selectedExercise = pickedExercise?.takeIf { id -> exercises.any { it.id == id } } ?: exercises.firstOrNull()?.id
    var bodyInput by remember { mutableStateOf("") }
    val points = remember(selectedExercise, exercises) { selectedExercise?.let { db.history(it) } ?: emptyList() }
    val bodyPoints = remember(exercises) { db.bodyHistory() }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { StatCard("Тренировки", db.workoutCount().toString(), Modifier.weight(1f)); StatCard("Упражнения", exercises.size.toString(), Modifier.weight(1f)) }
    Spacer(Modifier.height(12.dp))
    Panel {
        Text("ВЕС ТЕЛА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.CenterVertically) { OutlinedTextField(bodyInput, { bodyInput = it }, Modifier.weight(1f), label = { Text("Вес, кг") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)); Spacer(Modifier.width(8.dp)); Button(onClick = { parseDecimal(bodyInput)?.let { db.addBodyWeight(it); bodyInput = ""; onRefresh() } }, enabled = parseDecimal(bodyInput) != null, colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Text("Сохранить") } }
        Spacer(Modifier.height(8.dp)); SimpleLineChart(bodyPoints.map { ProgressPoint(it.label, it.weight) }, "Добавь измерения, чтобы увидеть динамику веса тела")
    }
    Spacer(Modifier.height(12.dp))
    Panel {
        Text("ДИНАМИКА РАБОЧЕГО ВЕСА", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        var menuOpen by remember { mutableStateOf(false) }
        Box {
            OutlinedButton(onClick = { menuOpen = true }, modifier = Modifier.fillMaxWidth()) { Text(exercises.firstOrNull { it.id == selectedExercise }?.name ?: "Нет упражнений") }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) { exercises.forEach { e -> DropdownMenuItem(text = { Text(e.name) }, onClick = { pickedExercise = e.id; menuOpen = false }) } }
        }
        val pr = selectedExercise?.let { db.personalRecord(it) } ?: 0.0
        Spacer(Modifier.height(8.dp)); Text("Личный рекорд: ${fmt(pr)} кг", color = Accent, fontWeight = FontWeight.Bold)
        SimpleLineChart(points, "График появится после выполнения подходов")
    }
    Spacer(Modifier.height(12.dp))
    Button(onClick = onExport, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Bg)) { Icon(Icons.Default.FileDownload, null); Spacer(Modifier.width(8.dp)); Text("Экспорт истории для Excel (CSV)") }
    Text("CSV-файл открывается в Excel и содержит все подходы и измерения веса тела.", color = Muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
}

@Composable fun SimpleLineChart(points: List<ProgressPoint>, emptyText: String) {
    if (points.isEmpty()) { Text(emptyText, color = Muted, fontSize = 12.sp); return }
    val max = (points.maxOfOrNull { it.weight } ?: 1.0).coerceAtLeast(1.0)
    val min = (points.minOfOrNull { it.weight } ?: 0.0).coerceAtLeast(0.0)
    Canvas(Modifier.fillMaxWidth().height(135.dp).padding(vertical = 8.dp)) {
        val span = (max - min).coerceAtLeast(1.0)
        val step = size.width / (points.size.coerceAtLeast(2) - 1)
        val coords = points.mapIndexed { i, p -> Offset(i * step, size.height - ((p.weight - min) / span).toFloat() * (size.height - 14f) - 7f) }
        coords.zipWithNext().forEach { (a, b) -> drawLine(Accent, a, b, strokeWidth = 5f, cap = StrokeCap.Round) }
        coords.forEach { drawCircle(Accent, 6f, it) }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(points.first().label, color = Muted, fontSize = 10.sp); Text("${fmt(points.last().weight)} кг", color = Accent, fontSize = 11.sp); Text(points.last().label, color = Muted, fontSize = 10.sp) }
}

@Composable fun AddExerciseDialog(onDismiss: () -> Unit, onSave: (String, String, Int, Int) -> Unit) {
    var name by remember { mutableStateOf("") }; var muscle by remember { mutableStateOf("") }; var sets by remember { mutableStateOf("3") }; var reps by remember { mutableStateOf("10") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Новое упражнение") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
            OutlinedTextField(muscle, { muscle = it }, label = { Text("Группа мышц") }, singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { OutlinedTextField(sets, { sets = it }, Modifier.weight(1f), label = { Text("Подходы") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true); OutlinedTextField(reps, { reps = it }, Modifier.weight(1f), label = { Text("Повторения") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true) }
        }
    }, confirmButton = { TextButton(onClick = { val s = sets.toIntOrNull() ?: 3; val r = reps.toIntOrNull() ?: 10; if (name.isNotBlank()) onSave(name.trim(), muscle.ifBlank { "Другое" }, s.coerceIn(1, 10), r.coerceIn(1, 100)) }, enabled = name.isNotBlank()) { Text("Сохранить") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }, containerColor = SurfaceDark)
}
private fun fmt(v: Double): String = if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
// Русская клавиатура вводит десятичную запятую ("72,5"), которую Double.toDoubleOrNull не понимает.
private fun parseDecimal(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()
// Excel в русской локали с разделителем ';' ожидает десятичную запятую.
private fun fmtCsv(v: Double): String = fmt(v).replace('.', ',')
