package com.gymprogress.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class,
        WorkoutEntity::class,
        WorkoutSetEntity::class,
        TemplateEntity::class,
        TemplateExerciseEntity::class,
        BodyWeightEntity::class,
        BodyMeasurementEntity::class,
        BodyCompositionEntity::class,
        ProfileEntity::class,
        CardioActivityEntity::class
    ],
    version = 9,
    exportSchema = true
)
abstract class GymDatabase : RoomDatabase() {
    abstract fun exercisesDao(): ExercisesDao
    abstract fun workoutsDao(): WorkoutsDao
    abstract fun workoutSetsDao(): WorkoutSetsDao
    abstract fun templatesDao(): TemplatesDao
    abstract fun progressDao(): ProgressDao
    abstract fun exportDao(): ExportDao
    abstract fun cardioDao(): CardioDao

    companion object {
        private val STARTER_EXERCISES = listOf(
            listOf("Shoulder Press", "Плечи", 3, 10), listOf("Incline Press", "Грудь", 3, 10),
            listOf("Seated Row", "Спина", 3, 12), listOf("Lat Pulldown", "Спина", 3, 12),
            listOf("Leg Curl", "Ноги", 3, 12), listOf("Leg Press", "Ноги", 3, 12),
            listOf("Chest Press", "Грудь", 3, 10), listOf("Biceps Curl", "Бицепс", 3, 12),
            listOf("Triceps Extension", "Трицепс", 3, 12), listOf("Romanian Deadlift", "Ноги / ягодицы", 3, 10),
            listOf("Разведение гантелей в стороны", "Плечи", 3, 12), listOf("Face Pull", "Плечи", 3, 12),
            listOf("Hip Thrust", "Ягодицы", 3, 12), listOf("Подъём на носки", "Икры", 3, 15),
            listOf("Cable Crunch", "Пресс", 3, 12), listOf("Reverse Pec Deck", "Плечи", 3, 12),
            listOf("Планка", "Пресс", 3, 45),
            listOf("Разгибание ног в тренажёре", "Ноги", 3, 12), listOf("Гиперэкстензия", "Поясница", 3, 12),
            listOf("Разгибание поясницы в тренажёре", "Поясница", 3, 12), listOf("Кроссовер на блоке", "Грудь", 3, 12),
            listOf("Сгибание рук на блоке", "Бицепс", 3, 12), listOf("Жим штанги лёжа", "Грудь", 3, 10)
        )

        // Рекомендуемая программа: 2 тренировки с акцентом на верх тела + 1 на ноги.
        // Формат: код, название, список (упражнение, подходы, повторения, отдых в секундах).
        private val STARTER_TEMPLATES = listOf(
            Quint("A", "Верх тела · грудь, спина, руки", listOf(
                listOf("Incline Press", 3, 10, 90), listOf("Seated Row", 3, 12, 90),
                listOf("Lat Pulldown", 3, 12, 90), listOf("Shoulder Press", 3, 10, 90),
                listOf("Chest Press", 2, 12, 90), listOf("Biceps Curl", 3, 12, 60),
                listOf("Triceps Extension", 3, 12, 60)
            )),
            Quint("B", "Ноги и ягодицы", listOf(
                listOf("Leg Press", 3, 12, 120), listOf("Leg Curl", 3, 12, 90),
                listOf("Разгибание ног в тренажёре", 3, 12, 90), listOf("Romanian Deadlift", 3, 10, 120),
                listOf("Hip Thrust", 3, 12, 90), listOf("Подъём на носки", 3, 15, 60)
            )),
            Quint("C", "Верх тела + корпус", listOf(
                listOf("Chest Press", 3, 10, 90), listOf("Lat Pulldown", 3, 12, 90),
                listOf("Seated Row", 3, 12, 90), listOf("Разведение гантелей в стороны", 3, 12, 60),
                listOf("Face Pull", 3, 12, 60), listOf("Biceps Curl", 2, 12, 60),
                listOf("Планка", 3, 45, 60)
            ))
        )

        private val EXTRA_EXERCISES = listOf(
            listOf("Жим гантелей лёжа", "Грудь", 3, 10),
            listOf("Тяга гантели одной рукой", "Спина", 3, 12),
            listOf("Тяга с упором грудью", "Спина", 3, 12),
            listOf("Молотковые сгибания", "Бицепс", 3, 12),
            listOf("Разгибание рук с канатом", "Трицепс", 3, 12),
            listOf("Сведение рук в кроссовере", "Грудь", 3, 12),
            listOf("Гоблет-присед", "Ноги", 3, 12),
            listOf("Болгарские выпады", "Ноги / ягодицы", 3, 10),
            listOf("Подъём коленей в висе", "Пресс", 3, 12),
            listOf("Dead Bug", "Пресс", 3, 10),
            listOf("Боковая планка", "Пресс", 3, 30),
            listOf("Подтягивания в гравитроне", "Спина", 3, 8)
        )

        private data class Quint(val code: String, val name: String, val items: List<List<Any>>)

        fun seedExercises(db: SupportSQLiteDatabase) {
            STARTER_EXERCISES.forEach { e ->
                db.execSQL("INSERT INTO exercises(name, muscle, sets, reps) VALUES(?, ?, ?, ?)", arrayOf(e[0], e[1], e[2], e[3]))
            }
            seedExtraExercises(db)
        }

        private fun seedExtraExercises(db: SupportSQLiteDatabase) {
            EXTRA_EXERCISES.forEach { e ->
                db.execSQL(
                    "INSERT INTO exercises(name, muscle, sets, reps) SELECT ?, ?, ?, ? " +
                        "WHERE NOT EXISTS(SELECT 1 FROM exercises WHERE name = ?)",
                    arrayOf(e[0], e[1], e[2], e[3], e[0])
                )
            }
        }

        fun seedTemplates(db: SupportSQLiteDatabase) {
            STARTER_TEMPLATES.forEach { t ->
                db.execSQL("INSERT OR IGNORE INTO templates(code, name) VALUES(?, ?)", arrayOf(t.code, t.name))
                t.items.forEachIndexed { index, item ->
                    db.execSQL(
                        "INSERT OR IGNORE INTO template_exercises(template_id, exercise_id, position, sets, reps, rest_seconds) " +
                            "SELECT (SELECT id FROM templates WHERE code = ?), e.id, ?, ?, ?, ? FROM exercises e WHERE e.name = ?",
                        arrayOf(t.code, index, item[1], item[2], item[3], item[0])
                    )
                }
            }
        }

        // Фото тренажёров (снимки пользователя из папки photo/) привязаны к упражнениям.
        private val EXERCISE_IMAGES = listOf(
            "Chest Press" to "asset:machines/chest_press.jpg",
            "Lat Pulldown" to "asset:machines/lat_pulldown.jpg",
            "Разгибание ног в тренажёре" to "asset:machines/leg_extension.jpg",
            "Гиперэкстензия" to "asset:machines/back_extension.jpg",
            "Разгибание поясницы в тренажёре" to "asset:machines/low_back.jpg",
            "Кроссовер на блоке" to "asset:machines/crossover.jpg",
            "Сгибание рук на блоке" to "asset:machines/cable_column.jpg",
            "Жим штанги лёжа" to "asset:machines/bench_press.jpg",
            "Face Pull" to "asset:machines/functional_trainer.jpg"
        )

        private fun applyExerciseImages(db: SupportSQLiteDatabase) {
            EXERCISE_IMAGES.forEach { (name, path) ->
                // Не перезаписываем фото, которое пользователь добавил сам.
                db.execSQL(
                    "UPDATE exercises SET image = ? WHERE name = ? AND (image IS NULL OR image = '')",
                    arrayOf(path, name)
                )
            }
        }

        private val seedCallback = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                seedExercises(db)
                seedTemplates(db)
                applyExerciseImages(db)
            }
        }

        fun build(context: Context): GymDatabase =
            Room.databaseBuilder(context, GymDatabase::class.java, "gym_progress.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                .addCallback(seedCallback)
                .build()

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS templates(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, code TEXT NOT NULL, name TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS template_exercises(template_id INTEGER NOT NULL, exercise_id INTEGER NOT NULL, position INTEGER NOT NULL, sets INTEGER NOT NULL DEFAULT 3, reps INTEGER NOT NULL DEFAULT 10, PRIMARY KEY(template_id, exercise_id))")
                seedTemplates(db)
            }
        }

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE template_exercises ADD COLUMN sets INTEGER NOT NULL DEFAULT 3")
                db.execSQL("ALTER TABLE template_exercises ADD COLUMN reps INTEGER NOT NULL DEFAULT 10")
                db.execSQL(
                    "UPDATE template_exercises SET sets = COALESCE((SELECT sets FROM exercises WHERE exercises.id = template_exercises.exercise_id), 3), " +
                        "reps = COALESCE((SELECT reps FROM exercises WHERE exercises.id = template_exercises.exercise_id), 10)"
                )
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS workout_sets_new(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, workout_id INTEGER NOT NULL, exercise_id INTEGER NOT NULL, set_no INTEGER NOT NULL, weight REAL NOT NULL, reps INTEGER NOT NULL, done INTEGER NOT NULL)")
                db.execSQL("INSERT INTO workout_sets_new(id, workout_id, exercise_id, set_no, weight, reps, done) SELECT id, workout_id, exercise_id, set_no, weight, reps, done FROM workout_sets")
                db.execSQL("DROP TABLE workout_sets")
                db.execSQL("ALTER TABLE workout_sets_new RENAME TO workout_sets")

                db.execSQL("CREATE TABLE IF NOT EXISTS templates_new(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, code TEXT NOT NULL, name TEXT NOT NULL)")
                db.execSQL("INSERT INTO templates_new(id, code, name) SELECT id, code, name FROM templates")
                db.execSQL("DROP TABLE templates")
                db.execSQL("ALTER TABLE templates_new RENAME TO templates")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_templates_code ON templates(code)")

                db.execSQL("CREATE TABLE IF NOT EXISTS template_exercises_new(template_id INTEGER NOT NULL, exercise_id INTEGER NOT NULL, position INTEGER NOT NULL, sets INTEGER NOT NULL, reps INTEGER NOT NULL, PRIMARY KEY(template_id, exercise_id))")
                db.execSQL("INSERT INTO template_exercises_new(template_id, exercise_id, position, sets, reps) SELECT template_id, exercise_id, position, sets, reps FROM template_exercises")
                db.execSQL("DROP TABLE template_exercises")
                db.execSQL("ALTER TABLE template_exercises_new RENAME TO template_exercises")

                db.execSQL("CREATE TABLE IF NOT EXISTS body_measurements(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, measured_at INTEGER NOT NULL, neck REAL NOT NULL, chest REAL NOT NULL, waist REAL NOT NULL, hips REAL NOT NULL, biceps_left REAL NOT NULL, biceps_right REAL NOT NULL, forearm_left REAL NOT NULL, forearm_right REAL NOT NULL, thigh_left REAL NOT NULL, thigh_right REAL NOT NULL, calf_left REAL NOT NULL, calf_right REAL NOT NULL)")

                db.execSQL("CREATE TABLE IF NOT EXISTS body_composition(id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, measured_at INTEGER NOT NULL, fat_pct REAL NOT NULL, muscle_kg REAL NOT NULL, water_pct REAL NOT NULL, visceral INTEGER NOT NULL)")

                db.execSQL("CREATE TABLE IF NOT EXISTS profile(id INTEGER NOT NULL, height REAL NOT NULL, sex TEXT NOT NULL, age INTEGER NOT NULL, target_weight REAL NOT NULL, weight_unit TEXT NOT NULL, PRIMARY KEY(id))")
            }
        }

        // Тренажёры с фото из папки photo/ репозитория:
        // chest press (уже есть), lat pulldown (уже есть), leg extension, back extension,
        // low-back машина Paramount, функциональный тренажёр (кроссовер),
        // блочная рама (сгибание на бицепс), скамья со стойками (жим штанги лёжа).
        private val MACHINE_EXERCISES = listOf(
            listOf("Разгибание ног в тренажёре", "Ноги", 3, 12),
            listOf("Гиперэкстензия", "Поясница", 3, 12),
            listOf("Разгибание поясницы в тренажёре", "Поясница", 3, 12),
            listOf("Кроссовер на блоке", "Грудь", 3, 12),
            listOf("Сгибание рук на блоке", "Бицепс", 3, 12),
            listOf("Жим штанги лёжа", "Грудь", 3, 10)
        )

        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN pos INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE workout_sets SET pos = id")
                MACHINE_EXERCISES.forEach { e ->
                    db.execSQL(
                        "INSERT INTO exercises(name, muscle, sets, reps) SELECT ?, ?, ?, ? " +
                            "WHERE NOT EXISTS(SELECT 1 FROM exercises WHERE name = ?)",
                        arrayOf(e[0], e[1], e[2], e[3], e[0])
                    )
                }
            }
        }

        /**
         * Привязка встроенных фото для уже установленных копий приложения.
         * Заполняем только пустые image, не затрагивая фото пользователя.
         */
        private val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {\n            override fun migrate(db: SupportSQLiteDatabase) {\n                db.execSQL(\"CREATE TABLE IF NOT EXISTS cardio_activities (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, started_at INTEGER NOT NULL, activity TEXT NOT NULL, duration_seconds INTEGER NOT NULL, distance_km REAL NOT NULL, calories REAL NOT NULL, avg_heart_rate INTEGER NOT NULL, avg_speed REAL NOT NULL, incline REAL NOT NULL, pace TEXT NOT NULL, mets REAL NOT NULL, notes TEXT NOT NULL)\")\n            }\n        }\n\n        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                seedExtraExercises(db)
            }
        }

        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                applyExerciseImages(db)
            }
        }

        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN archived INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE exercises ADD COLUMN image TEXT")
                db.execSQL("ALTER TABLE workouts ADD COLUMN finished INTEGER")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN target_reps INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN rest_seconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE template_exercises ADD COLUMN rest_seconds INTEGER NOT NULL DEFAULT 0")

                MACHINE_EXERCISES.forEach { e ->
                    db.execSQL(
                        "INSERT INTO exercises(name, muscle, sets, reps) SELECT ?, ?, ?, ? " +
                            "WHERE NOT EXISTS(SELECT 1 FROM exercises WHERE name = ?)",
                        arrayOf(e[0], e[1], e[2], e[3], e[0])
                    )
                }

                // Новые упражнения из плана A/B/C
                listOf(
                    listOf("Разведение гантелей в стороны", "Плечи", 3, 12),
                    listOf("Face Pull", "Плечи", 3, 12),
                    listOf("Hip Thrust", "Ягодицы", 3, 12),
                    listOf("Подъём на носки", "Икры", 3, 15),
                    listOf("Cable Crunch", "Пресс", 3, 12),
                    listOf("Reverse Pec Deck", "Плечи", 3, 12),
                    listOf("Планка", "Пресс", 3, 45)
                ).forEach { e ->
                    db.execSQL(
                        "INSERT INTO exercises(name, muscle, sets, reps) SELECT ?, ?, ?, ? " +
                            "WHERE NOT EXISTS(SELECT 1 FROM exercises WHERE name = ?)",
                        arrayOf(e[0], e[1], e[2], e[3], e[0])
                    )
                }

                EXERCISE_IMAGES.forEach { (name, path) ->
                    db.execSQL("UPDATE exercises SET image = ? WHERE name = ?", arrayOf(path, name))
                }

                // Добавляем недостающие стандартные шаблоны, но не изменяем существующие:
                // это сохраняет пользовательский состав, порядок и настройки A/B/C.
                STARTER_TEMPLATES.forEach { t ->
                    db.execSQL("INSERT OR IGNORE INTO templates(code, name) VALUES(?, ?)", arrayOf(t.code, t.name))
                    t.items.forEachIndexed { index, item ->
                        db.execSQL(
                            "INSERT OR IGNORE INTO template_exercises(template_id, exercise_id, position, sets, reps, rest_seconds) " +
                                "SELECT (SELECT id FROM templates WHERE code = ?), e.id, ?, ?, ?, ? FROM exercises e " +
                                "WHERE e.name = ? AND NOT EXISTS (SELECT 1 FROM template_exercises te WHERE te.template_id = (SELECT id FROM templates WHERE code = ?) AND te.exercise_id = e.id)",
                            arrayOf(t.code, index, item[1], item[2], item[3], item[0], t.code)
                        )
                    }
                }
            }
        }
    }
}
