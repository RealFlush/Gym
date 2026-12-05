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
        return if (summary.total > 0 && summary.total == (summary.completed ?: 0) && maxDone > 0) {
            maxDone + progressionStep(exercise.muscle, maxDone)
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
                sets.add(WorkoutSetEntity(workoutId = workoutId, exerciseId = id, setNo = i + 1, weight = weight, reps = e.reps, done = 0, pos = ++pos, targetReps = e.reps))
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
                sets.add(WorkoutSetEntity(workoutId = workoutId, exerciseId = item.exerciseId, setNo = i + 1, weight = weight, reps = item.reps.coerceIn(1, 100), done = 0, pos = ++pos, targetReps = item.reps.coerceIn(1, 100), restSeconds = item.restSeconds))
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
            WorkoutSetEntity(workoutId = workoutId, exerciseId = exerciseId, setNo = i, weight = weight, reps = e.reps, done = 0, pos = base + i, targetReps = e.reps)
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
        return if (summary.total > 0 && summary.total == (summary.completed ?: 0) && maxDone > 0) maxDone + progressionStep(entity.muscle, maxDone) else exercise.lastWeight
    }

    /**
     * Консервативная двойная прогрессия: увеличиваем вес только если каждый
     * запланированный подход выполнен с целевыми повторениями. Для малых
     * мышечных групп шаг меньше; для тяжёлых базовых движений — по 2.5%,
     * округляя к удобному шагу 0.5 кг.
     */
    /**
     * Двойная прогрессия: прибавка только после выполнения целевых повторений
     * во всех подходах последней тренировки. Малые мышечные группы получают
     * небольшой шаг, тяжёлые базовые упражнения — больший.
     */
    private fun progressionStep(muscle: String, weight: Double): Double {
        val smallMuscles = setOf("Бицепс", "Трицепс", "Плечи", "Икры", "Предплечье")
        return when {
            muscle in smallMuscles -> 0.5
            weight < 40.0 -> 1.25
            else -> 2.5
        }
    }

    private suspend fun weightFor(e: ExerciseEntity): Double {
        val suggested = suggestionFor(e)
        if (suggested > 0) return suggested
        return setsDao.lastDoneWeight(e.id) ?: 0.0
    }

    /** Архивирование вместо удаления: история тренировок сохраняется. */
    suspend fun archiveExercise(id: Long) {
        exercisesDao.archive(id)
    }

    suspend fun deleteWorkout(id: Long) {
        setsDao.deleteForWorkout(id)
        workoutsDao.delete(id)
    }

    suspend fun saveTemplateItems(templateId: Long, name: String, items: List<TemplateDraft>) {
        templatesDao.rename(templateId, name)
        templatesDao.clearItems(templateId)
        templatesDao.insertItems(
            items.mapIndexed { index, item ->
                TemplateExerciseEntity(
                    templateId = templateId, exerciseId = item.exerciseId, position = index,
                    sets = item.sets.coerceIn(1, 10), reps = item.reps.coerceIn(1, 300),
                    restSeconds = item.restSeconds.coerceIn(0, 600)
                )
            }
        )
    }

    suspend fun createTemplate(code: String, name: String): TemplateWithExercises {
        val c = code.trim().uppercase().take(3).ifBlank { nextTemplateCode() }
        val id = templatesDao.insert(TemplateEntity(code = c, name = name.trim()))
        return TemplateWithExercises(TemplateEntity(id = id, code = c, name = name.trim()), emptyList())
    }

    private suspend fun nextTemplateCode(): String {
        val used = templatesDao.allCodes().toSet()
        for (letter in 'D'..'Z') if (letter.toString() !in used) return letter.toString()
        for (n in 1..99) if ("T$n" !in used) return "T$n"
        return "T"
    }

    suspend fun copyTemplate(templateId: Long): TemplateWithExercises? {
        val source = templatesDao.byId(templateId) ?: return null
        val code = nextTemplateCode().let { candidate ->
            var c = candidate
            var i = 1
            while (templatesDao.allCodes().contains(c)) { c = candidate + i; i++ }
            c
        }
        val newId = templatesDao.insert(TemplateEntity(code = code, name = "${source.template.name} (копия)"))
        templatesDao.insertItems(
            source.items.map { TemplateExerciseEntity(templateId = newId, exerciseId = it.exerciseId, position = it.position, sets = it.sets, reps = it.reps, restSeconds = it.restSeconds) }
        )
        return templatesDao.byId(newId)
    }

    suspend fun finishWorkout(id: Long) {
        workoutsDao.finish(id, System.currentTimeMillis())
    }

    suspend fun updateWorkoutDetails(id: Long, title: String, started: Long) {
        workoutsDao.updateDetails(id, title.trim().ifBlank { "Тренировка" }, started)
    }

    suspend fun updateWorkoutSet(id: Long, weightKg: Double, reps: Int, done: Boolean) {
        setsDao.update(id, weightKg.coerceAtLeast(0.0), reps.coerceIn(0, 300), if (done) 1 else 0)
    }

    suspend fun workoutDetails(id: Long): WorkoutDetails? {
        val w = workoutsDao.byId(id) ?: return null
        val sets = setsDao.detailSets(id)
        val volume = sets.filter { it.done == 1 }.sumOf { it.weight * it.reps }
        val prev = if (sets.isEmpty()) null else {
            val p = workoutsDao.prevVolume(w.title, w.started)
            if (p > 0) p else null
        }
        return WorkoutDetails(w, sets, volume, prev)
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

data class TemplateDraft(val exerciseId: Long, val sets: Int, val reps: Int, val restSeconds: Int)
