package com.miamo.core5.repository

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao

class ExerciseRepository(private val exerciseDao: ExerciseDao) {
    suspend fun getAllExercises(): List<Exercise> = exerciseDao.getAll()
    suspend fun getExerciseByName(name: String): Exercise? = exerciseDao.getExerciseByName(name)
    suspend fun insertExercise(exercise: Exercise) = exerciseDao.insert(exercise)
    
    suspend fun ensureDefaultExercises() {
        if (exerciseDao.getAll().isEmpty()) {
            val defaults = listOf(
                Exercise(name = "Handstand", type = "timed", description = "The handstand is an advanced exercise...", gifResName = "handstand_gif", displayOrder = 1),
                Exercise(name = "Pull-ups", type = "rep", description = "Pull-ups are an excellent exercise...", gifResName = "pullup_gif", displayOrder = 2),
                Exercise(name = "Push-ups", type = "rep", description = "Push-ups are a classic exercise...", gifResName = "pushup_gif", displayOrder = 3),
                Exercise(name = "Squats", type = "rep", description = "Squats are a fundamental exercise...", gifResName = "squat_gif", displayOrder = 4),
                Exercise(name = "Plank", type = "timed", description = "The plank is a core exercise...", gifResName = "plank_gif", displayOrder = 5)
            )
            defaults.forEach { exerciseDao.insert(it) }
        }
    }

    suspend fun deleteExercise(exercise: Exercise) = exerciseDao.delete(exercise)
    suspend fun deleteAllExercises() = exerciseDao.deleteAll()
}
