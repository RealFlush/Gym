package com.gymprogress.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gymprogress.app.data.BodyCompositionEntity
import com.gymprogress.app.data.BodyMeasurementEntity
import com.gymprogress.app.data.BodyWeightEntity\nimport com.gymprogress.app.data.CardioActivityEntity
import com.gymprogress.app.data.ExerciseEntity
import com.gymprogress.app.data.ExerciseRow
import com.gymprogress.app.data.GymDatabase
import com.gymprogress.app.data.GymRepository
import com.gymprogress.app.data.ProfileEntity
import com.gymprogress.app.data.TemplateDraft
import com.gymprogress.app.data.TemplateWithExercises
import com.gymprogress.app.data.WorkoutSetRow
import com.gymprogress.app.data.WorkoutEntity
import com.gymprogress.app.ui.KG_IN_LB
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GymViewModel(app: Application) : AndroidViewModel(app) {
    private val db = GymDatabase.build(app)
    private val repo = GymRepository(db)
    private val dao = db.progressDao()\n    private val cardioDao = db.cardioDao()\n\n    val cardioActivities: StateFlow<List<CardioActivityEntity>> = cardioDao.observeAll()\n        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())\n\n    fun addCardio(activity: CardioActivityEntity) = viewModelScope.launch { cardioDao.insert(activity) }\n    fun deleteCardio(id: Long) = viewModelScope.launch { cardioDao.delete(id) }
    private val prefs = app.getSharedPreferences("gym_prefs", Context.MODE_PRIVATE)

    val exercises: StateFlow<List<ExerciseRow>> = db.exercisesDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suggestions: StateFlow<Map<Long, Double>> = db.exercisesDao().observeAll()
        .map { list -> list.associate { e -> e.id to repo.suggestedWeight(e) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val templates: StateFlow<List<TemplateWithExercises>> = db.templatesDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutCount: StateFlow<Int> = db.workoutsDao().observeCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val lastWorkoutStarted: StateFlow<Long?> = db.workoutsDao().observeLastStarted()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workoutHistory: StateFlow<List<WorkoutEntity>> = db.workoutsDao().observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val bodyWeights: StateFlow<List<BodyWeightEntity>> = dao.observeBodyWeights()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<BodyMeasurementEntity>> = dao.observeMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val compositions: StateFlow<List<BodyCompositionEntity>> = dao.observeCompositions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val profile: StateFlow<ProfileEntity?> = dao.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Активная тренировка живёт в SharedPreferences: переживает поворот экрана,
    // сворачивание и смерть процесса — тренировка больше не «обрывается» сама.
    private val _activeWorkoutId = MutableStateFlow(prefs.getLong(PREF_ACTIVE_ID, -1L).takeIf { it > 0 })
    val activeWorkoutId: StateFlow<Long?> = _activeWorkoutId

    private val _activeTitle = MutableStateFlow(prefs.getString(PREF_ACTIVE_TITLE, null) ?: "Тренировка")
    val activeTitle: StateFlow<String> = _activeTitle

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSets: StateFlow<List<WorkoutSetRow>> = _activeWorkoutId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(emptyList()) else db.workoutSetsDao().observeForWorkout(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val restored = _activeWorkoutId.value
        if (restored != null) {
            viewModelScope.launch {
                if (db.workoutsDao().exists(restored) == 0) setActiveWorkout(null, null)
            }
        }
    }

    fun setActiveWorkout(id: Long?, title: String? = null) {
        _activeWorkoutId.value = id
        if (title != null) _activeTitle.value = title
        prefs.edit().apply {
            if (id == null) {
                remove(PREF_ACTIVE_ID)
                remove(PREF_ACTIVE_TITLE)
            } else {
                putLong(PREF_ACTIVE_ID, id)
                title?.let { putString(PREF_ACTIVE_TITLE, it) }
            }
        }.apply()
    }

    fun exerciseHistory(exerciseId: Long) = dao.observeHistory(exerciseId)

    fun personalRecord(exerciseId: Long) = dao.observePersonalRecord(exerciseId)

    fun addExercise(name: String, muscle: String, sets: Int, reps: Int) = viewModelScope.launch {
        db.exercisesDao().insert(ExerciseEntity(name = name, muscle = muscle, sets = sets, reps = reps))
    }

    fun archiveExercise(id: Long) = viewModelScope.launch { repo.archiveExercise(id) }

    fun attachExercisePhoto(id: Long, uri: android.net.Uri, resolver: android.content.ContentResolver) = viewModelScope.launch {
        runCatching {
            val file = java.io.File(getApplication<Application>().filesDir, "exercise_$id.jpg")
            resolver.openInputStream(uri)?.use { input -> file.outputStream().use { input.copyTo(it) } }
            db.exercisesDao().setImage(id, file.absolutePath)
        }
    }

    fun deleteWorkout(id: Long) = viewModelScope.launch { repo.deleteWorkout(id) }

    fun updateWorkoutDetails(id: Long, title: String, started: Long) = viewModelScope.launch {
        repo.updateWorkoutDetails(id, title, started)
    }

    fun updatePastSet(id: Long, weightKg: Double, reps: Int, done: Boolean, onUpdated: () -> Unit = {}) = viewModelScope.launch {
        repo.updateWorkoutSet(id, weightKg, reps, done)
        onUpdated()
    }

    fun startWorkout(ids: List<Long>, title: String, onStarted: (Long) -> Unit) = viewModelScope.launch {
        onStarted(repo.startWorkout(ids, title))
    }

    fun startWorkout(template: TemplateWithExercises, title: String, onStarted: (Long) -> Unit) = viewModelScope.launch {
        onStarted(repo.startWorkout(template, title))
    }

    fun updateSet(id: Long, weight: Double, reps: Int, done: Boolean) = viewModelScope.launch {
        db.workoutSetsDao().update(id, weight, reps, if (done) 1 else 0)
    }

    fun deleteSet(id: Long) = viewModelScope.launch { db.workoutSetsDao().deleteSet(id) }

    fun moveExercise(workoutId: Long, exerciseId: Long, delta: Int) = viewModelScope.launch {
        repo.moveExerciseGroup(workoutId, exerciseId, delta)
    }

    fun addExerciseToWorkout(workoutId: Long, exerciseId: Long) = viewModelScope.launch {
        repo.addExerciseToWorkout(workoutId, exerciseId)
    }

    fun saveTemplateItems(templateId: Long, name: String, items: List<TemplateDraft>) = viewModelScope.launch {
        repo.saveTemplateItems(templateId, name, items)
    }

    fun createTemplate(code: String, name: String, onCreated: (TemplateWithExercises) -> Unit) = viewModelScope.launch {
        onCreated(repo.createTemplate(code, name))
    }

    fun copyTemplate(templateId: Long, onCopied: (TemplateWithExercises?) -> Unit) = viewModelScope.launch {
        onCopied(repo.copyTemplate(templateId))
    }

    fun finishWorkout(onFinished: () -> Unit = {}) = viewModelScope.launch {
        activeWorkoutId.value?.let { repo.finishWorkout(it) }
        onFinished()
    }

    suspend fun workoutDetails(id: Long) = repo.workoutDetails(id)

    fun addBodyWeight(kg: Double) = viewModelScope.launch {
        dao.addBodyWeight(BodyWeightEntity(measuredAt = System.currentTimeMillis(), weight = kg))
    }

    fun saveProfile(height: Double, sex: String, age: Int, targetWeight: Double, unit: String) = viewModelScope.launch {
        val current = profile.value ?: ProfileEntity()
        dao.saveProfile(current.copy(height = height, sex = sex, age = age, targetWeight = targetWeight, weightUnit = unit))
    }

    fun addMeasurement(m: BodyMeasurementEntity) = viewModelScope.launch {
        dao.addMeasurement(m.copy(measuredAt = System.currentTimeMillis()))
    }

    fun deleteMeasurement(id: Long) = viewModelScope.launch { dao.deleteMeasurement(id) }

    fun addComposition(c: BodyCompositionEntity) = viewModelScope.launch {
        dao.addComposition(c.copy(measuredAt = System.currentTimeMillis()))
    }

    fun deleteComposition(id: Long) = viewModelScope.launch { dao.deleteComposition(id) }

    suspend fun exportCsv(): String = repo.exportCsv()

    companion object {
        fun displayWeight(kg: Double, unit: String): Double = if (unit == "LB") kg / KG_IN_LB else kg
        fun toKg(value: Double, unit: String): Double = if (unit == "LB") value * KG_IN_LB else value
        fun unitLabel(unit: String): String = if (unit == "LB") "lb" else "кг"

        private const val PREF_ACTIVE_ID = "active_workout_id"
        private const val PREF_ACTIVE_TITLE = "active_workout_title"
    }
}
