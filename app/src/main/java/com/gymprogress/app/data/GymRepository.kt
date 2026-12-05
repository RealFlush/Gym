package com.gymprogress.app.data

import androidx.room.withTransaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GymRepository(
    private val db: GymDatabase,
    private val exercisesDao: ExercisesDao = db.exercisesDao(),
    private val workoutsDao: WorkoutsDao = db.workoutsDao(),
    private val setsDao: WorkoutSetsDao = db.workoutSetsDao(),
    private val templatesDao: TemplatesDao = db.templatesDao(),
    private val progressDao: ProgressDao = db.progressDao(),
    private val exportDao: ExportDao = db.exportDao()
) {
    suspend fun suggestionFor(exercise: ExerciseEntity): Double {
        if (exercise.reps <= 0) return 0.0
        val summary = setsDao.lastWorkoutSummary(exercise.id, exercise.reps) ?: return 0.0
        val maxDone = summary.maxWeight ?: 0.0
        return if (summary.total > 0 && summary.total == (summary.completed ?: 0)) {
            maxDone + if (maxDone < 40) 1.25 else 2.5
        } else 0.0
    }

    suspend fun startWorkout(ids: List<Long>, title: String = "Тренировка"): Long {
        val workoutId = workoutsDao.insert(WorkoutEntity(started = System.currentTimeMillis(), title = title))
        val all = exercisesDao.all().associateBy { it.id }
        val sets = mutableListOf<WorkoutSetEntity>()
        var pos = 0
        ids.forEach { id ->
            val e = all[id] ?: return@forEach
            val weight = weightFor(e)
            repeat(e.sets.coerceIn(1, 10)) { i ->
                sets.add(WorkoutSetEntity(workoutId = workoutId, exerciseId = id, setNo = i + 1, weight = weight, reps = e.reps, done = 0, pos = ++pos))
            }
        }
        setsDao.insertAll(sets)
        return workoutId
    }

    suspend fun startWorkout(template: TemplateWithExercises, title: String): Long {
        val workoutId = workoutsDao.insert(WorkoutEntity(started = System.currentTimeMillis(), title = title))
        val all = exercisesDao.all().associateBy { it.id }
        val sets = mutableListOf<WorkoutSetEntity>()
        var pos = 0
        template.items.sortedBy { it.position }.forEach { item ->
            val e = all[item.exerciseId] ?: return@forEach
            val weight = weightFor(e)
            repeat(item.sets.coerceIn(1, 10)) { i ->
                sets.add(WorkoutSetEntity(workoutId = workoutId, exerciseId = item.exerciseId, setNo = i + 1, weight = weight, reps = item.reps.coerceIn(1, 100), done = 0, pos = ++pos))
            }
        }
        setsDao.insertAll(sets)
        return workoutId
    }

    /** Добавить упражнение прямо в идущую тренировку — блок подходов в конце списка. */
    suspend fun addExerciseToWorkout(workoutId: Long, exerciseId: Long) {
        val e = exercisesDao.all().firstOrNull { it.id == exerciseId } ?: return
        val weight = weightFor(e)
        val base = setsDao.maxPos(workoutId) ?: 0
        val sets = (1..e.sets.coerceIn(1, 10)).map { i ->
            WorkoutSetEntity(workoutId = workoutId, exerciseId = exerciseId, setNo = i, weight = weight, reps = e.reps, done = 0, pos = base + i)
        }
        setsDao.insertAll(sets)
    }

    /** Переставить блок подходов упражнения на позицию выше/ниже внутри тренировки. */
    suspend fun moveExerciseGroup(workoutId: Long, exerciseId: Long, delta: Int) = db.withTransaction {
        val all = setsDao.forWorkout(workoutId)
        val order = LinkedHashSet<Long>().also { acc -> all.forEach { acc.add(it.exerciseId) } }.toList()
        val from = order.indexOf(exerciseId)
        val to = from + delta
        if (from < 0 || to < 0 || to >= order.size) return@withTransaction
        val newOrder = order.toMutableList().also { val g = it.removeAt(from); it.add(to, g) }
        var pos = 1
        newOrder.forEach { eid ->
            all.filter { it.exerciseId == eid }.forEach { setsDao.updatePos(it.id, pos++) }
        }
    }

    suspend fun suggestedWeight(exercise: ExerciseRow): Double {
        if (exercise.lastWeight <= 0) return 0.0
        val entity = exercisesDao.all().firstOrNull { it.id == exercise.id } ?: return 0.0
        val summary = setsDao.lastWorkoutSummary(exercise.id, exercise.reps) ?: return exercise.lastWeight
        val maxDone = summary.maxWeight ?: 0.0
        return if (summary.total > 0 && summary.total == (summary.completed ?: 0)) maxDone + if (maxDone < 40) 1.25 else 2.5 else exercise.lastWeight
    }

    private suspend fun weightFor(e: ExerciseEntity): Double {
        val suggested = suggestionFor(e)
        if (suggested > 0) return suggested
        return setsDao.lastDoneWeight(e.id) ?: 0.0
    }

    suspend fun deleteExercise(id: Long) {
        setsDao.deleteForExercise(id)
        templatesDao.deleteItemsForExercise(id)
        exercisesDao.delete(id)
    }

    suspend fun deleteWorkout(id: Long) {
        setsDao.deleteForWorkout(id)
        workoutsDao.delete(id)
    }

    suspend fun saveTemplateItems(templateId: Long, items: List<Triple<Long, Int, Int>>) {
        templatesDao.clearItems(templateId)
        templatesDao.insertItems(
            items.mapIndexed { index, (exerciseId, sets, reps) ->
                TemplateExerciseEntity(templateId = templateId, exerciseId = exerciseId, position = index, sets = sets.coerceIn(1, 10), reps = reps.coerceIn(1, 100))
            }
        )
    }

    suspend fun exportCsv(): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val sb = StringBuilder("\uFEFFДата;Тренировка;Упражнение;Подход;Вес, кг;Повторения;Выполнено\r\n")
        exportDao.workoutRows().forEach { r ->
            val values = listOf(
                dateFmt.format(Date(r.startedAt)), r.title, r.exerciseName, r.setNo.toString(),
                fmtCsv(r.weight), r.reps.toString(), if (r.done == 1) "Да" else "Нет"
            )
            sb.append(values.joinToString(";") { "\"${it.replace("\"", "\"\"")}\"" }).append("\r\n")
        }
        sb.append("\r\nДата;Вес тела, кг\r\n")
        exportDao.bodyWeightRows().forEach { sb.append(dayFmt.format(Date(it.measuredAt))).append(';').append(fmtCsv(it.weight)).append("\r\n") }
        sb.append("\r\nДата;Шея;Грудь;Талия;Бёдра;Бицепс Л;Бицепс П;Предплечье Л;Предплечье П;Бедро Л;Бедро П;Голень Л;Голень П, см\r\n")
        exportDao.measurementRows().forEach { m ->
            val values = listOf(dayFmt.format(Date(m.measuredAt))) + listOf(m.neck, m.chest, m.waist, m.hips, m.bicepsLeft, m.bicepsRight, m.forearmLeft, m.forearmRight, m.thighLeft, m.thighRight, m.calfLeft, m.calfRight).map { fmtCsv(it) }
            sb.append(values.joinToString(";")).append("\r\n")
        }
        sb.append("\r\nДата;% жира;Мышцы, кг;Вода, %;Висцеральный жир\r\n")
        exportDao.compositionRows().forEach { c ->
            sb.append(dayFmt.format(Date(c.measuredAt))).append(';').append(fmtCsv(c.fatPct)).append(';').append(fmtCsv(c.muscleKg)).append(';').append(fmtCsv(c.waterPct)).append(';').append(c.visceral).append("\r\n")
        }
        return sb.toString()
    }

    private fun fmtCsv(v: Double): String = fmt(v).replace('.', ',')

    private fun fmt(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
}
