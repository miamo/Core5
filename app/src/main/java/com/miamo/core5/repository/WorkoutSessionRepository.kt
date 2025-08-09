package com.miamo.core5.repository

import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.model.WorkoutSessionDao

class WorkoutSessionRepository(private val workoutSessionDao: WorkoutSessionDao) {
    suspend fun getAllSessions(): List<WorkoutSession> = workoutSessionDao.getAll()
    suspend fun insertSession(session: WorkoutSession) = workoutSessionDao.insert(session)
    suspend fun deleteSession(session: WorkoutSession) = workoutSessionDao.delete(session)
    suspend fun deleteAllSessions() = workoutSessionDao.deleteAll()
}
