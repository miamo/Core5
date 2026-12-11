package com.miamo.core5.repository

import android.util.Log
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.model.WorkoutSessionDao

class WorkoutSessionRepository(private val workoutSessionDao: WorkoutSessionDao) {
    suspend fun getAllSessions(): List<WorkoutSession> {
        val sessions = workoutSessionDao.getAll()
        Log.d("WorkoutSessionRepository", "Retrieved ${sessions.size} workout sessions")
        return sessions
    }
    
    suspend fun getSessionsForProfile(profileId: Long): List<WorkoutSession> {
        Log.d("WorkoutSessionRepository", "Getting sessions for profile ID: $profileId")
        val sessions = workoutSessionDao.getSessionsForProfile(profileId)
        Log.d("WorkoutSessionRepository", "Retrieved ${sessions.size} workout sessions for profile ID: $profileId")
        
        // Log each session for debugging
        sessions.forEach { session ->
            Log.d("WorkoutSessionRepository", "Session: ID=${session.id}, profileId=${session.profileId}, exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}")
        }
        
        return sessions
    }
    
    suspend fun insertSession(session: WorkoutSession) {
        Log.d("WorkoutSessionRepository", "Inserting workout session: exerciseId=${session.exerciseId}, reps=${session.reps}, duration=${session.durationSeconds}")
        val id = workoutSessionDao.insert(session)
        Log.d("WorkoutSessionRepository", "Inserted workout session with ID: $id")
    }
    
    suspend fun deleteSession(session: WorkoutSession) = workoutSessionDao.delete(session)
    suspend fun deleteAllSessions() = workoutSessionDao.deleteAll()

    suspend fun getTotalRepsForExerciseSince(profileId: Long, exerciseId: Int, sinceTimestamp: Long): Int {
        return workoutSessionDao.getTotalRepsForExerciseSince(profileId, exerciseId, sinceTimestamp)
    }

    suspend fun getTotalDurationForExerciseSince(profileId: Long, exerciseId: Int, sinceTimestamp: Long): Int {
        return workoutSessionDao.getTotalDurationForExerciseSince(profileId, exerciseId, sinceTimestamp)
    }

    suspend fun getPullUpRepsForProfileSince(profileId: Long, sinceTimestamp: Long): Int {
        return workoutSessionDao.getPullUpRepsForProfileSince(profileId, sinceTimestamp)
    }
}
