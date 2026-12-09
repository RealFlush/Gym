package com.gymprogress.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ExercisesDao {
    @Query(
        """SELECT e.id, e.name, e.muscle, e.sets, e.reps, e.image,
            COALESCE((SELECT ws.weight FROM workout_sets ws WHERE ws.exercise_id = e.id AND ws.done = 1 ORDER BY ws.id DESC LIMIT 1), 0) AS lastWeight,
            COALESCE((SELECT MAX(ws2.weight) FROM workout_sets ws2 WHERE ws2.exercise_id = e.id AND ws2.done = 1), 0) AS personalRecord
            FROM exercises e WHERE e.archived = 0 ORDER BY e.name"""
    )
    fun observeAll(): Flow<List<ExerciseRow>>

    @Query("SELECT * FROM exercises ORDER BY name")
    suspend fun all(): List<ExerciseEntity>

    @Insert
    suspend fun insert(e: ExerciseEntity): Long

    @Query("DELETE FROM exercises WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE exercises SET archived = 1 WHERE id = :id")
    suspend fun archive(id: Long)

    @Query("UPDATE exercises SET image = :path WHERE id = :id")
    suspend fun setImage(id: Long, path: String?)
}

@Dao
interface WorkoutsDao {
    @Insert
    suspend fun insert(w: WorkoutEntity): Long

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT COUNT(*) FROM workouts")
    fun observeCount(): Flow<Int>

    @Query("SELECT MAX(started) FROM workouts")
    fun observeLastStarted(): Flow<Long?>

    @Query("SELECT * FROM workouts ORDER BY started DESC")
    fun observeHistory(): Flow<List<WorkoutEntity>>

    @Query("SELECT COUNT(*) FROM workouts WHERE id = :id")
    suspend fun exists(id: Long): Int

    @Query("UPDATE workouts SET finished = :finishedAt WHERE id = :id")
    suspend fun finish(id: Long, finishedAt: Long)

    @Query("SELECT * FROM workouts WHERE id = :id")
    suspend fun byId(id: Long): WorkoutEntity?

    @Query("UPDATE workouts SET title = :title, started = :started WHERE id = :id")
    suspend fun updateDetails(id: Long, title: String, started: Long)

    @Query(
        """SELECT COALESCE(SUM(ws.weight * ws.reps), 0) FROM workout_sets ws
            JOIN workouts w ON w.id = ws.workout_id
            WHERE w.title = :title AND w.started < :started AND ws.done = 1"""
    )
    suspend fun prevVolume(title: String, started: Long): Double
}

@Dao
interface WorkoutSetsDao {
    @Query(
        """SELECT ws.id, ws.workout_id, ws.exercise_id, e.name AS exerciseName, ws.set_no, ws.weight, ws.reps, ws.done, ws.pos, ws.target_reps, ws.rest_seconds
            FROM workout_sets ws JOIN exercises e ON e.id = ws.exercise_id
            WHERE ws.workout_id = :workoutId ORDER BY ws.pos, ws.id"""
    )
    fun observeForWorkout(workoutId: Long): Flow<List<WorkoutSetRow>>

    @Query(
        """SELECT ws.id, ws.exercise_id, e.name AS exerciseName, ws.set_no, ws.weight, ws.reps, ws.target_reps, ws.done
            FROM workout_sets ws JOIN exercises e ON e.id = ws.exercise_id
            WHERE ws.workout_id = :workoutId ORDER BY ws.pos, ws.id"""
    )
    suspend fun detailSets(workoutId: Long): List<DetailSetRow>

    @Query("SELECT * FROM workout_sets WHERE workout_id = :workoutId ORDER BY pos, id")
    suspend fun forWorkout(workoutId: Long): List<WorkoutSetEntity>

    @Query("UPDATE workout_sets SET pos = :pos WHERE id = :id")
    suspend fun updatePos(id: Long, pos: Int)

    @Query("UPDATE workout_sets SET weight = :weight, reps = :reps, done = :done WHERE id = :id")
    suspend fun update(id: Long, weight: Double, reps: Int, done: Int)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    suspend fun deleteSet(id: Long)

    @Query("DELETE FROM workout_sets WHERE workout_id = :workoutId")
    suspend fun deleteForWorkout(workoutId: Long)

    @Query("DELETE FROM workout_sets WHERE exercise_id = :exerciseId")
    suspend fun deleteForExercise(exerciseId: Long)

    @Insert
    suspend fun insertAll(sets: List<WorkoutSetEntity>)

    @Query(
        """SELECT COUNT(*) AS total,
            SUM(CASE WHEN ws.done = 1 AND ws.reps >= CASE WHEN ws.target_reps > 0 THEN ws.target_reps ELSE :targetReps END THEN 1 ELSE 0 END) AS completed,
            MAX(CASE WHEN ws.done = 1 THEN ws.weight END) AS maxWeight
            FROM workout_sets ws JOIN workouts w ON w.id = ws.workout_id
            WHERE ws.exercise_id = :exerciseId
            AND ws.workout_id IN (SELECT workout_id FROM workout_sets WHERE exercise_id = :exerciseId AND done = 1)
            GROUP BY ws.workout_id ORDER BY w.started DESC LIMIT 1"""
    )
    suspend fun lastWorkoutSummary(exerciseId: Long, targetReps: Int): LastWorkoutSummary?

    @Query("SELECT weight FROM workout_sets WHERE exercise_id = :exerciseId AND done = 1 ORDER BY id DESC LIMIT 1")
    suspend fun lastDoneWeight(exerciseId: Long): Double?

    @Query("SELECT MAX(pos) FROM workout_sets WHERE workout_id = :workoutId")
    suspend fun maxPos(workoutId: Long): Int?
}

@Dao
interface TemplatesDao {
    @Transaction
    @Query("SELECT * FROM templates ORDER BY code")
    fun observeAll(): Flow<List<TemplateWithExercises>>

    @Transaction
    @Query("SELECT * FROM templates WHERE id = :id")
    suspend fun byId(id: Long): TemplateWithExercises?

    @Query("SELECT code FROM templates")
    suspend fun allCodes(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(t: TemplateEntity): Long

    @Query("SELECT id FROM templates WHERE code = :code")
    suspend fun idByCode(code: String): Long?

    @Query("DELETE FROM template_exercises WHERE template_id = :templateId")
    suspend fun clearItems(templateId: Long)

    @Insert
    suspend fun insertItems(items: List<TemplateExerciseEntity>)

    @Query("DELETE FROM template_exercises WHERE exercise_id = :exerciseId")
    suspend fun deleteItemsForExercise(exerciseId: Long)

    @Query("UPDATE templates SET name = :name WHERE id = :templateId")
    suspend fun rename(templateId: Long, name: String)
}

@Dao
interface ProgressDao {
    @Query(
        """SELECT w.started AS startedAt, MAX(ws.weight) AS maxWeight
            FROM workouts w JOIN workout_sets ws ON ws.workout_id = w.id
            WHERE ws.done = 1 AND ws.exercise_id = :exerciseId
            GROUP BY w.id ORDER BY w.started DESC LIMIT 20"""
    )
    fun observeHistory(exerciseId: Long): Flow<List<HistoryPoint>>

    @Query("SELECT COALESCE(MAX(weight), 0) FROM workout_sets WHERE exercise_id = :exerciseId AND done = 1")
    fun observePersonalRecord(exerciseId: Long): Flow<Double>

    @Query("SELECT * FROM body_weight ORDER BY measured_at DESC LIMIT 30")
    fun observeBodyWeights(): Flow<List<BodyWeightEntity>>

    @Insert
    suspend fun addBodyWeight(e: BodyWeightEntity)

    @Query("DELETE FROM body_weight WHERE id = :id")
    suspend fun deleteBodyWeight(id: Long)

    @Query("SELECT * FROM body_measurements ORDER BY measured_at DESC")
    fun observeMeasurements(): Flow<List<BodyMeasurementEntity>>

    @Insert
    suspend fun addMeasurement(e: BodyMeasurementEntity)

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: Long)

    @Query("SELECT * FROM body_composition ORDER BY measured_at DESC")
    fun observeCompositions(): Flow<List<BodyCompositionEntity>>

    @Insert
    suspend fun addComposition(e: BodyCompositionEntity)

    @Query("DELETE FROM body_composition WHERE id = :id")
    suspend fun deleteComposition(id: Long)

    @Query("SELECT * FROM profile WHERE id = 1")
    fun observeProfile(): Flow<ProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(p: ProfileEntity)
}

@Dao
interface ExportDao {
    @Query(
        """SELECT w.started AS startedAt, w.title AS title, e.name AS exerciseName, ws.set_no AS setNo, ws.weight AS weight, ws.reps AS reps, ws.done AS done
            FROM workout_sets ws JOIN workouts w ON w.id = ws.workout_id JOIN exercises e ON e.id = ws.exercise_id
            ORDER BY w.started, ws.id"""
    )
    suspend fun workoutRows(): List<ExportWorkoutRow>

    @Query("SELECT * FROM body_weight ORDER BY measured_at")
    suspend fun bodyWeightRows(): List<BodyWeightEntity>

    @Query("SELECT * FROM body_measurements ORDER BY measured_at")
    suspend fun measurementRows(): List<BodyMeasurementEntity>

    @Query("SELECT * FROM body_composition ORDER BY measured_at")
    suspend fun compositionRows(): List<BodyCompositionEntity>
}

data class ExportWorkoutRow(
    @androidx.room.ColumnInfo(name = "startedAt") val startedAt: Long,
    val title: String,
    @androidx.room.ColumnInfo(name = "exerciseName") val exerciseName: String,
    @androidx.room.ColumnInfo(name = "setNo") val setNo: Int,
    val weight: Double,
    val reps: Int,
    val done: Int
)


@Dao
interface CardioDao {
    @Query("SELECT * FROM cardio_activities ORDER BY started_at DESC")
    fun observeAll(): Flow<List<CardioActivityEntity>>

    @Insert
    suspend fun insert(activity: CardioActivityEntity)

    @Query("DELETE FROM cardio_activities WHERE id = :id")
    suspend fun delete(id: Long)
}
