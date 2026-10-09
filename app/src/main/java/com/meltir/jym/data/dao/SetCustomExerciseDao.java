package com.meltir.jym.data.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.meltir.jym.data.entity.SetCustomExercise;

import java.util.List;

@Dao
public interface SetCustomExerciseDao {

    /** Добавить упражнение в "добавку" шаблона. */
    @Insert
    long insert(SetCustomExercise item);

    /** Получить все "добавки" конкретного шаблона. */
    @Query("SELECT * FROM set_custom_exercises WHERE set_id = :setId")
    List<SetCustomExercise> getBySetIdSync(int setId);

    /** Проверить, есть ли уже такое упражнение в добавке шаблона. */
    @Query("SELECT COUNT(*) FROM set_custom_exercises WHERE set_id = :setId AND exercise_id = :exerciseId")
    int countInSet(int setId, int exerciseId);

    /** Удалить конкретное упражнение из добавки. */
    @Query("DELETE FROM set_custom_exercises WHERE set_id = :setId AND exercise_id = :exerciseId")
    void deleteBySetAndExercise(int setId, int exerciseId);

    /** Полностью очистить добавку шаблона. */
    @Query("DELETE FROM set_custom_exercises WHERE set_id = :setId")
    void deleteBySetId(int setId);
}