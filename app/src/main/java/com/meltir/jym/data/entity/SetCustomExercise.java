package com.meltir.jym.data.entity;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Упражнение, которое пользователь добавил ВРУЧНУЮ в конкретный шаблон
 * (сет) тренировки. Например, во время тренировки "Ноги" он добавил
 * "Отжимания" → в шаблоне "Ноги" теперь есть дополнительное упражнение.
 *
 * Хранится отдельно от set_exercises, чтобы:
 *  - не путать с "родными" упражнениями шаблона;
 *  - при "Очистить добавку" удалять только эти записи;
 *  - у каждого шаблона была своя добавка.
 */
@Entity(tableName = "set_custom_exercises")
public class SetCustomExercise {

    @PrimaryKey(autoGenerate = true)
    public int id;

    /** ID шаблона тренировки (WorkoutSet). */
    @ColumnInfo(name = "set_id")
    public int setId;

    /** ID упражнения из справочника. */
    @ColumnInfo(name = "exercise_id")
    public int exerciseId;

    public SetCustomExercise() {
    }

    public SetCustomExercise(int setId, int exerciseId) {
        this.setId = setId;
        this.exerciseId = exerciseId;
    }
}