package com.meltir.jym.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.meltir.jym.data.dao.ExerciseDao;
import com.meltir.jym.data.dao.SetCustomExerciseDao;
import com.meltir.jym.data.dao.SetExerciseDao;
import com.meltir.jym.data.dao.WorkoutDao;
import com.meltir.jym.data.dao.WorkoutExerciseDao;
import com.meltir.jym.data.dao.WorkoutSetDao;
import com.meltir.jym.data.entity.Exercise;
import com.meltir.jym.data.entity.SetCustomExercise;
import com.meltir.jym.data.entity.SetExercise;
import com.meltir.jym.data.entity.Workout;
import com.meltir.jym.data.entity.WorkoutExercise;
import com.meltir.jym.data.entity.WorkoutSet;

@Database(
        entities = {
                Exercise.class,
                WorkoutSet.class,
                SetExercise.class,
                Workout.class,
                WorkoutExercise.class,
                SetCustomExercise.class
        },
        version = 4,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract ExerciseDao exerciseDao();
    public abstract WorkoutSetDao workoutSetDao();
    public abstract SetExerciseDao setExerciseDao();
    public abstract WorkoutDao workoutDao();
    public abstract WorkoutExerciseDao workoutExerciseDao();
    public abstract SetCustomExerciseDao setCustomExerciseDao();



    /**
     * Миграция 1 → 4 (одним прыжком).
     *
     * Добавляет:
     *  - таблицу set_custom_exercises;
     *  - поле reps_list в workout_exercises (если его ещё нет).
     *
     * Поле active в sets и другие поля v1 уже содержатся.
     */
    static final Migration MIGRATION_1_4 = new Migration(1, 4) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {
            // 1. Добавляем поле reps_list в workout_exercises (если его нет).
            //    SQLite не поддерживает "ADD COLUMN IF NOT EXISTS",
            //    поэтому оборачиваем в try-catch.
            try {
                database.execSQL(
                        "ALTER TABLE `workout_exercises` ADD COLUMN `reps_list` TEXT"
                );
            } catch (Exception ignored) {
                // Колонка уже есть — ничего страшного.
            }

            // 2. Создаём таблицу set_custom_exercises.
            database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `set_custom_exercises` (" +
                            "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "`set_id` INTEGER NOT NULL, " +
                            "`exercise_id` INTEGER NOT NULL)"
            );
        }
    };

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "jym_database"
                            )
                            .addMigrations(MIGRATION_1_4)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}