package com.gymprogress.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val muscle: String,
    val sets: Int,
    val reps: Int,
    @ColumnInfo(name = "archived", defaultValue = "0") val archived: Int = 0,
    val image: String? = null
)

@Entity(tableName = "workouts")
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val started: Long,
    val title: String,
    val finished: Long? = null
)

@Entity(tableName = "workout_sets")
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "set_no") val setNo: Int,
    val weight: Double,
    val reps: Int,
    val done: Int,
    @ColumnInfo(name = "pos", defaultValue = "0") val pos: Int = 0,
    @ColumnInfo(name = "target_reps", defaultValue = "0") val targetReps: Int = 0,
    @ColumnInfo(name = "rest_seconds", defaultValue = "0") val restSeconds: Int = 0
)

@Entity(tableName = "templates", indices = [Index(value = ["code"], unique = true)])
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val code: String,
    val name: String
)

@Entity(tableName = "template_exercises", primaryKeys = ["template_id", "exercise_id"])
data class TemplateExerciseEntity(
    @ColumnInfo(name = "template_id") val templateId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val position: Int,
    val sets: Int,
    val reps: Int,
    @ColumnInfo(name = "rest_seconds", defaultValue = "0") val restSeconds: Int = 0
)

@Entity(tableName = "body_weight")
data class BodyWeightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    val weight: Double
)

@Entity(tableName = "body_measurements")
data class BodyMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    val neck: Double = 0.0,
    val chest: Double = 0.0,
    val waist: Double = 0.0,
    val hips: Double = 0.0,
    @ColumnInfo(name = "biceps_left") val bicepsLeft: Double = 0.0,
    @ColumnInfo(name = "biceps_right") val bicepsRight: Double = 0.0,
    @ColumnInfo(name = "forearm_left") val forearmLeft: Double = 0.0,
    @ColumnInfo(name = "forearm_right") val forearmRight: Double = 0.0,
    @ColumnInfo(name = "thigh_left") val thighLeft: Double = 0.0,
    @ColumnInfo(name = "thigh_right") val thighRight: Double = 0.0,
    @ColumnInfo(name = "calf_left") val calfLeft: Double = 0.0,
    @ColumnInfo(name = "calf_right") val calfRight: Double = 0.0
)

@Entity(tableName = "body_composition")
data class BodyCompositionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "measured_at") val measuredAt: Long,
    @ColumnInfo(name = "fat_pct") val fatPct: Double = 0.0,
    @ColumnInfo(name = "muscle_kg") val muscleKg: Double = 0.0,
    @ColumnInfo(name = "water_pct") val waterPct: Double = 0.0,
    val visceral: Int = 0
)

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val height: Double = 0.0,
    val sex: String = "",
    val age: Int = 0,
    @ColumnInfo(name = "target_weight") val targetWeight: Double = 0.0,
    @ColumnInfo(name = "weight_unit") val weightUnit: String = "KG"
)

data class ExerciseRow(
    val id: Long,
    val name: String,
    val muscle: String,
    val sets: Int,
    val reps: Int,
    val lastWeight: Double,
    val personalRecord: Double,
    val image: String? = null
)

data class WorkoutSetRow(
    val id: Long,
    @ColumnInfo(name = "workout_id") val workoutId: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    val exerciseName: String,
    @ColumnInfo(name = "set_no") val setNo: Int,
    val weight: Double,
    val reps: Int,
    val done: Int,
    val pos: Int,
    @ColumnInfo(name = "target_reps") val targetReps: Int,
    @ColumnInfo(name = "rest_seconds") val restSeconds: Int
)

data class DetailSetRow(
    val id: Long,
    @ColumnInfo(name = "exercise_id") val exerciseId: Long,
    @ColumnInfo(name = "exerciseName") val exerciseName: String,
    @ColumnInfo(name = "set_no") val setNo: Int,
    val weight: Double,
    val reps: Int,
    @ColumnInfo(name = "target_reps") val targetReps: Int,
    val done: Int
)

data class WorkoutDetails(
    val workout: WorkoutEntity,
    val sets: List<DetailSetRow>,
    val volume: Double,
    val prevVolume: Double?
)

data class HistoryPoint(
    @ColumnInfo(name = "startedAt") val startedAt: Long,
    @ColumnInfo(name = "maxWeight") val maxWeight: Double
)

data class TemplateWithExercises(
    @Embedded val template: TemplateEntity,
    @Relation(parentColumn = "id", entityColumn = "template_id")
    val items: List<TemplateExerciseEntity>
)

data class ProgressPoint(val label: String, val weight: Double)

data class LastWorkoutSummary(
    val total: Int,
    val completed: Int?,
    val maxWeight: Double?
)


@Entity(tableName = "cardio_activities")
data class CardioActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "started_at") val startedAt: Long,
    val activity: String = "Ходьба",
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Int,
    @ColumnInfo(name = "distance_km") val distanceKm: Double = 0.0,
    val calories: Double = 0.0,
    @ColumnInfo(name = "avg_heart_rate") val avgHeartRate: Int = 0,
    @ColumnInfo(name = "avg_speed") val avgSpeed: Double = 0.0,
    val incline: Double = 0.0,
    val pace: String = "",
    val mets: Double = 0.0,
    val notes: String = ""
)
