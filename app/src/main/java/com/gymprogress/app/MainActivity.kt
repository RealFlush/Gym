package com.gymprogress.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gymprogress.app.rest.RestTimer
import com.gymprogress.app.ui.AddExerciseDialog
import com.gymprogress.app.ui.CardioScreen
import com.gymprogress.app.ui.ExerciseListScreen
import com.gymprogress.app.ui.GymTheme
import com.gymprogress.app.ui.HomeScreen
import com.gymprogress.app.ui.ProgressScreen
import com.gymprogress.app.ui.TemplateEditorDialog
import com.gymprogress.app.ui.TemplatesScreen
import com.gymprogress.app.ui.NewTemplateDialog
import com.gymprogress.app.ui.WorkoutDetailsDialog
import com.gymprogress.app.ui.WorkoutScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GymTheme { GymApp() }
        }
    }
}

@Composable
fun GymApp(vm: GymViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<com.gymprogress.app.data.TemplateWithExercises?>(null) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var showNewTemplate by remember { mutableStateOf(false) }
    var detailsWorkoutId by remember { mutableStateOf<Long?>(null) }
    var pendingPhotoFor by remember { mutableStateOf<com.gymprogress.app.data.ExerciseRow?>(null) }
    var recognizedCardioText by remember { mutableStateOf<String?>(null) }

    val exercises by vm.exercises.collectAsState()
    val suggestions by vm.suggestions.collectAsState()
    val templates by vm.templates.collectAsState()
    val workoutCount by vm.workoutCount.collectAsState()
    val lastWorkoutStarted by vm.lastWorkoutStarted.collectAsState()
    val profile by vm.profile.collectAsState()
    val cardioActivities by vm.cardioActivities.collectAsState()
    val activeSets by vm.activeSets.collectAsState()
    val activeWorkoutId by vm.activeWorkoutId.collectAsState()
    val activeTitle by vm.activeTitle.collectAsState()
    val unit = profile?.weightUnit ?: "KG"

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var remaining by remember { mutableIntStateOf(0) }
    val restEndsAt by RestTimer.endsAt.collectAsState()
    LaunchedEffect(restEndsAt) {
        val endsAt = restEndsAt
        if (endsAt == 0L) {
            remaining = 0
            return@LaunchedEffect
        }
        while (isActive) {
            remaining = RestTimer.remainingSeconds(endsAt)
            if (remaining <= 0) {
                RestTimer.notifyFinished(context)
                break
            }
            delay(250)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = vm.exportCsv()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                }
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val ex = pendingPhotoFor
        if (uri != null && ex != null) vm.attachExercisePhoto(ex.id, uri, context.contentResolver)
        pendingPhotoFor = null
    }

    val cardioPhotoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            runCatching { InputImage.fromFilePath(context, uri) }
                .onSuccess { image ->
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    recognizer.process(image)
                        .addOnSuccessListener { result -> recognizedCardioText = result.text }
                        .addOnFailureListener { recognizedCardioText = null }
                        .addOnCompleteListener { recognizer.close() }
                }
                .onFailure { recognizedCardioText = null }
        }
    }

    GymTheme {
        Scaffold(containerColor = com.gymprogress.app.ui.Bg, bottomBar = {
            NavigationBar(containerColor = com.gymprogress.app.ui.SurfaceDark, contentColor = androidx.compose.ui.graphics.Color.White) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Главная") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Default.List, null) }, label = { Text("Упражнения") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Default.FitnessCenter, null) }, label = { Text("Планы") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Default.PlayArrow, null) }, label = { Text("Зал") })
                NavigationBarItem(selected = tab == 4, onClick = { tab = 4 }, icon = { Icon(Icons.Default.Insights, null) }, label = { Text("Прогресс") })
            NavigationBarItem(selected = tab == 5, onClick = { tab = 5 }, icon = { Icon(Icons.Default.FitnessCenter, null) }, label = { Text("Кардио") })
            }
        }) { padding ->
            val scrollable = tab == 0 || tab == 4 || tab == 5
            Column(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp)
                    .then(if (scrollable) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            ) {
                Spacer(Modifier.height(18.dp))
                when (tab) {
                    0 -> HomeScreen(
                        exerciseCount = exercises.size,
                        workoutCount = workoutCount,
                        lastWorkoutDate = lastWorkoutStarted?.let { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(Date(it)) } ?: "Пока нет тренировок",
                        activeWorkoutTitle = activeWorkoutId?.let { activeTitle },
                        onContinue = { tab = 3 },
                        onStart = {
                            if (activeWorkoutId != null) tab = 3
                            else if (selected.isNotEmpty()) {
                                val title = "Своя тренировка"
                                vm.startWorkout(selected.toList(), title) { id -> vm.setActiveWorkout(id, title); selected = emptySet(); tab = 3 }
                            } else tab = 1
                        },
                        onExercises = { tab = 1 },
                        onPlans = { tab = 2 }
                    )
                    1 -> ExerciseListScreen(
                        exercises = exercises,
                        suggestions = suggestions,
                        selected = selected,
                        unit = unit,
                        onToggle = { id -> selected = if (selected.contains(id)) selected - id else selected + id },
                        onAdd = { showAdd = true },
                        onArchive = { vm.archiveExercise(it.id) },
                        onAttachPhoto = { e -> pendingPhotoFor = e; photoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    )
                    2 -> TemplatesScreen(
                        templates = templates,
                        exercises = exercises,
                        unit = unit,
                        onEdit = { editingTemplate = it },
                        onCopy = { t -> vm.copyTemplate(t.template.id) { } },
                        onCreate = { showNewTemplate = true },
                        onStart = { t ->
                            if (activeWorkoutId != null) { tab = 3 } else {
                                val title = "${t.template.code} · ${t.template.name}"
                                vm.startWorkout(t, title) { id -> vm.setActiveWorkout(id, title); tab = 3 }
                            }
                        }
                    )
                    3 -> WorkoutScreen(
                        workoutId = activeWorkoutId,
                        workoutTitle = activeTitle,
                        sets = activeSets,
                        remaining = remaining,
                        exercises = exercises,
                        suggestions = suggestions,
                        unit = unit,
                        selected = selected,
                        onToggle = { id -> selected = if (selected.contains(id)) selected - id else selected + id },
                        onStart = { ids ->
                            if (activeWorkoutId == null && ids.isNotEmpty()) {
                                val title = "Своя тренировка"
                                vm.startWorkout(ids, title) { id -> vm.setActiveWorkout(id, title) }
                            }
                        },
                        onUpdateSet = { id, w, r, d -> vm.updateSet(id, w, r, d) },
                        onDeleteSet = { id -> vm.deleteSet(id) },
                        onMoveExercise = { exerciseId, delta -> activeWorkoutId?.let { vm.moveExercise(it, exerciseId, delta) } },
                        onAddToWorkout = { exerciseId -> activeWorkoutId?.let { vm.addExerciseToWorkout(it, exerciseId) } },
                        onFinish = { vm.finishWorkout { vm.setActiveWorkout(null, null); tab = 0 } }
                    )
                    5 -> CardioScreen(
                        activities = cardioActivities,
                        onAdd = { vm.addCardio(it) },
                        onDelete = { vm.deleteCardio(it) },
                        onScanPhoto = { cardioPhotoPicker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        recognizedText = recognizedCardioText
                    )
                    4 -> ProgressScreen(
                        vm = vm,
                        exercises = exercises,
                        suggestions = suggestions,
                        bodyWeights = vm.bodyWeights.collectAsState().value,
                        measurements = vm.measurements.collectAsState().value,
                        compositions = vm.compositions.collectAsState().value,
                        workoutHistory = vm.workoutHistory.collectAsState().value,
                        profile = profile,
                        unit = unit,
                        onProfileChange = { h, s, a, tw, u -> vm.saveProfile(h, s, a, tw, u) },
                        onAddBodyWeight = { vm.addBodyWeight(it) },
                        onAddMeasurement = { vm.addMeasurement(it) },
                        onDeleteMeasurement = { vm.deleteMeasurement(it) },
                        onAddComposition = { vm.addComposition(it) },
                        onDeleteComposition = { vm.deleteComposition(it) },
                        onDeleteWorkout = { id -> if (id == activeWorkoutId) vm.setActiveWorkout(null, null); vm.deleteWorkout(id) },
                        activeWorkoutId = activeWorkoutId,
                        onOpenWorkout = { id -> detailsWorkoutId = id },
                        onExport = { exportLauncher.launch("gym_progress_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}.csv") }
                    )
                }
            }
        }
        if (showAdd) AddExerciseDialog(onDismiss = { showAdd = false }, onSave = { n, m, s, r -> vm.addExercise(n, m, s, r); showAdd = false })
        if (showNewTemplate) {
            NewTemplateDialog(
                onDismiss = { showNewTemplate = false },
                onCreate = { code, name ->
                    showNewTemplate = false
                    vm.createTemplate(code, name) { t -> editingTemplate = t }
                }
            )
        }
        editingTemplate?.let { template ->
            TemplateEditorDialog(
                template = template,
                exercises = exercises,
                onDismiss = { editingTemplate = null },
                onSave = { name, items ->
                    vm.saveTemplateItems(
                        template.template.id, name,
                        items.map { com.gymprogress.app.data.TemplateDraft(it.exerciseId, it.sets, it.reps, it.rest) }
                    )
                    editingTemplate = null
                }
            )
        }
        detailsWorkoutId?.let { id ->
            WorkoutDetailsDialog(
                workoutId = id,
                unit = unit,
                onDelete = { vm.deleteWorkout(it) },
                onUpdateSet = { id, weight, reps, done, onUpdated -> vm.updatePastSet(id, weight, reps, done, onUpdated) },
                onUpdateWorkout = { id, title, started -> vm.updateWorkoutDetails(id, title, started) },
                onDismiss = { detailsWorkoutId = null }
            )
        }
    }
}
