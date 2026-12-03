package com.gymprogress.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gymprogress.app.data.BodyCompositionEntity
import com.gymprogress.app.data.BodyMeasurementEntity
import com.gymprogress.app.data.BodyWeightEntity
import com.gymprogress.app.data.ExerciseEntity
import com.gymprogress.app.data.ExerciseRow
import com.gymprogress.app.data.GymDatabase
import com.gymprogress.app.data.GymRepository
import com.gymprogress.app.data.ProfileEntity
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
    private val dao = db.progressDao()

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

    private val activeWorkoutId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeSets: StateFlow<List<WorkoutSetRow>> = activeWorkoutId
        .flatMapLatest { id -> if (id == null) kotlinx.coroutines.flow.flowOf(emptyList()) else db.workoutSetsDao().observeForWorkout(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setActiveWorkout(id: Long?) {
        activeWorkoutId.value = id
    }

    fun exerciseHistory(exerciseId: Long) = dao.observeHistory(exerciseId)

    fun personalRecord(exerciseId: Long) = dao.observePersonalRecord(exerciseId)

    fun addExercise(name: String, muscle: String, sets: Int, reps: Int) = viewModelScope.launch {
        db.exercisesDao().insert(ExerciseEntity(name = name, muscle = muscle, sets = sets, reps = reps))
    }

    fun deleteExercise(id: Long) = viewModelScope.launch { repo.deleteExercise(id) }

    fun deleteWorkout(id: Long) = viewModelScope.launch { repo.deleteWorkout(id) }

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

    fun saveTemplateItems(templateId: Long, items: List<Triple<Long, Int, Int>>) = viewModelScope.launch {
        repo.saveTemplateItems(templateId, items)
    }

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
    }
}
