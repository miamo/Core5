package com.miamo.core5.repository

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao

class ExerciseRepository(private val exerciseDao: ExerciseDao) {
    suspend fun getAllExercises(): List<Exercise> = exerciseDao.getAll()
    suspend fun getExerciseByName(name: String): Exercise? = exerciseDao.getExerciseByName(name)
    suspend fun insertExercise(exercise: Exercise) = exerciseDao.insert(exercise)
    suspend fun deleteExercise(exercise: Exercise) = exerciseDao.delete(exercise)
    suspend fun deleteAllExercises() = exerciseDao.deleteAll()
}
