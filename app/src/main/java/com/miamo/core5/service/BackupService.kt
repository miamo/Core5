package com.miamo.core5.service

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutSession
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackupService @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val workoutSessionRepository: WorkoutSessionRepository,
    private val userProfileRepository: UserProfileRepository
) {
    private val gson = Gson()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault())

    data class BackupData(
        val exercises: List<Exercise>,
        val workoutSessions: List<WorkoutSession>,
        val backupDate: String,
        val appVersion: String = "1.0"
    )

    suspend fun createBackup(context: Context): Result<String> = withContext(Dispatchers.IO) {
        try {
            val exercises = exerciseRepository.getAllExercises()
            // Get the active profile to filter sessions
            val activeProfile = userProfileRepository.getActiveUserProfile()
            if (activeProfile == null) {
                Log.e("BackupService", "No active profile found, cannot create backup")
                return@withContext Result.failure(Exception("No active profile found"))
            }
            
            val workoutSessions = workoutSessionRepository.getSessionsForProfile(activeProfile.id)
            
            Log.d("BackupService", "Creating backup with ${exercises.size} exercises and ${workoutSessions.size} workout sessions")
            
            // Log some details about the sessions being backed up
            workoutSessions.forEach { session ->
                Log.d("BackupService", "Session: exerciseId=${session.exerciseId}, reps=${session.reps}, durationSeconds=${session.durationSeconds}, timestamp=${session.timestamp}")
            }
            
            val backupData = BackupData(
                exercises = exercises,
                workoutSessions = workoutSessions,
                backupDate = dateFormat.format(Date())
            )

            // Store backups in Downloads directory so they persist across app installations
            val backupDir = getBackupDirectory()
            
            Log.d("BackupService", "Backup directory path: ${backupDir.absolutePath}")
            Log.d("BackupService", "Backup directory exists: ${backupDir.exists()}")
            Log.d("BackupService", "Backup directory can write: ${backupDir.canWrite()}")
            
            if (!backupDir.exists()) {
                val created = backupDir.mkdirs()
                Log.d("BackupService", "Created backup directory: $created")
                if (!created) {
                    Log.e("BackupService", "Failed to create backup directory")
                    return@withContext Result.failure(Exception("Failed to create backup directory"))
                }
            } else {
                Log.d("BackupService", "Backup directory already exists")
            }

            val backupFile = File(backupDir, "core5_backup_${backupData.backupDate}.json")
            val json = gson.toJson(backupData)
            
            Log.d("BackupService", "Backup JSON size: ${json.length} characters")
            
            // Try using MediaStore first for better persistence
            val mediaStoreResult = createBackupFileUsingMediaStore(context, "core5_backup_${backupData.backupDate}.json", json)
            if (mediaStoreResult.isSuccess) {
                Log.d("BackupService", "Backup created successfully using MediaStore: ${mediaStoreResult.getOrNull()}")
                return@withContext mediaStoreResult
            } else {
                Log.w("BackupService", "MediaStore backup failed, falling back to file system: ${mediaStoreResult.exceptionOrNull()?.message}")
            }
            
            // Fallback to file system
            FileWriter(backupFile).use { writer ->
                writer.write(json)
            }

            Log.d("BackupService", "Backup created successfully: ${backupFile.absolutePath}")
            Log.d("BackupService", "Backup file size: ${backupFile.length()} bytes")
            Result.success(backupFile.absolutePath)
        } catch (e: Exception) {
            Log.e("BackupService", "Error creating backup", e)
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(context: Context, backupFilePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            Log.d("BackupService", "Starting restore from: $backupFilePath")
            
            // Log current database state before restore
            Log.d("BackupService", "Database state BEFORE restore:")
            logCurrentDatabaseState()
            
            val json = if (backupFilePath.startsWith("content://")) {
                // Handle MediaStore URI
                val mediaStoreResult = readBackupFileUsingMediaStore(context, backupFilePath)
                if (mediaStoreResult.isSuccess) {
                    mediaStoreResult.getOrNull() ?: return@withContext Result.failure(Exception("Failed to read MediaStore backup"))
                } else {
                    Log.e("BackupService", "Failed to read MediaStore backup: ${mediaStoreResult.exceptionOrNull()?.message}")
                    return@withContext Result.failure(Exception("Failed to read MediaStore backup"))
                }
            } else {
                // Handle file path
                val backupFile = File(backupFilePath)
                if (!backupFile.exists()) {
                    Log.e("BackupService", "Backup file not found: $backupFilePath")
                    return@withContext Result.failure(Exception("Backup file not found"))
                }
                Log.d("BackupService", "Backup file exists, size: ${backupFile.length()} bytes")
                FileReader(backupFile).readText()
            }
            
            Log.d("BackupService", "Read JSON data, length: ${json.length}")
            
            val backupData = gson.fromJson(json, BackupData::class.java)
            Log.d("BackupService", "Parsed backup data: ${backupData.workoutSessions.size} sessions")
            Log.d("BackupService", "Backup exercises: ${backupData.exercises.map { "${it.name} (ID: ${it.id})" }}")

            // Get current exercises to map old IDs to new IDs
            val currentExercises = exerciseRepository.getAllExercises()
            Log.d("BackupService", "Current exercises: ${currentExercises.map { "${it.name} (ID: ${it.id})" }}")
            
            // Create a mapping from exercise name to current ID
            val exerciseNameToId = currentExercises.associateBy({ it.name }, { it.id })
            Log.d("BackupService", "Exercise name to ID mapping: $exerciseNameToId")
            
            // Create a mapping from old exercise ID to current exercise ID
            val oldToNewExerciseIdMapping = mutableMapOf<Int, Int>()
            backupData.exercises.forEach { backupExercise ->
                val currentExercise = currentExercises.find { it.name == backupExercise.name }
                if (currentExercise != null) {
                    oldToNewExerciseIdMapping[backupExercise.id] = currentExercise.id
                    Log.d("BackupService", "Mapping exercise ID ${backupExercise.id} (${backupExercise.name}) to ${currentExercise.id}")
                }
            }
            Log.d("BackupService", "Old to new exercise ID mapping: $oldToNewExerciseIdMapping")

            // Clear existing data
            Log.d("BackupService", "Clearing existing sessions...")
            workoutSessionRepository.deleteAllSessions()
            
            // Get the active profile ID for restoring sessions
            val activeProfile = userProfileRepository.getActiveUserProfile()
            if (activeProfile == null) {
                Log.e("BackupService", "No active profile found, cannot restore sessions")
                return@withContext Result.failure(Exception("No active profile found"))
            }
            
            Log.d("BackupService", "Using active profile ID: ${activeProfile.id} for restored sessions")
            
            // Restore workout sessions with updated exercise IDs and profileId
            Log.d("BackupService", "Restoring ${backupData.workoutSessions.size} sessions...")
            backupData.workoutSessions.forEach { session ->
                // First try to find the new exercise ID using the mapping
                val newExerciseId = oldToNewExerciseIdMapping[session.exerciseId]
                if (newExerciseId != null) {
                    val updatedSession = session.copy(
                        exerciseId = newExerciseId,
                        profileId = activeProfile.id
                    )
                    val exerciseName = currentExercises.find { it.id == newExerciseId }?.name ?: "Unknown"
                    Log.d("BackupService", "Restoring session: $exerciseName (old ID: ${session.exerciseId} -> new ID: $newExerciseId), profileId: ${activeProfile.id}, reps: ${session.reps}, durationSeconds: ${session.durationSeconds}")
                    workoutSessionRepository.insertSession(updatedSession)
                } else {
                    // Fallback: try to find the exercise name from the backup data
                    val exerciseName = backupData.exercises.find { it.id == session.exerciseId }?.name
                    if (exerciseName != null) {
                        val currentExerciseId = exerciseNameToId[exerciseName]
                        if (currentExerciseId != null) {
                            val updatedSession = session.copy(
                                exerciseId = currentExerciseId,
                                profileId = activeProfile.id
                            )
                            Log.d("BackupService", "Restoring session: $exerciseName (old ID: ${session.exerciseId} -> new ID: $currentExerciseId), profileId: ${activeProfile.id}, reps: ${session.reps}, durationSeconds: ${session.durationSeconds}")
                            workoutSessionRepository.insertSession(updatedSession)
                        } else {
                            Log.w("BackupService", "Could not find current ID for exercise: $exerciseName")
                        }
                    } else {
                        Log.w("BackupService", "Could not find exercise name for ID: ${session.exerciseId} and no mapping found")
                    }
                }
            }

            // Log database state after restore
            Log.d("BackupService", "Database state AFTER restore:")
            logCurrentDatabaseState()

            Log.d("BackupService", "Backup restored successfully from: $backupFilePath")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("BackupService", "Error restoring backup", e)
            Result.failure(e)
        }
    }

    suspend fun getLatestBackup(context: Context): String? = withContext(Dispatchers.IO) {
        try {
            // Try MediaStore first
            val mediaStoreBackups = findBackupFilesUsingMediaStore(context)
            if (mediaStoreBackups.isNotEmpty()) {
                val latestBackup = mediaStoreBackups.first()
                Log.d("BackupService", "Found latest backup using MediaStore: ${latestBackup.first}")
                return@withContext latestBackup.first
            }
            
            // Fallback to file system
            val backupDir = getBackupDirectory()
            if (!backupDir.exists()) return@withContext null

            val backupFiles = backupDir.listFiles { file ->
                file.name.startsWith("core5_backup_") && file.name.endsWith(".json")
            } ?: return@withContext null

            if (backupFiles.isEmpty()) return@withContext null

            // Return the most recent backup file path
            val latestFile = backupFiles.maxByOrNull { it.lastModified() }
            latestFile?.absolutePath
        } catch (e: Exception) {
            Log.e("BackupService", "Error getting latest backup", e)
            null
        }
    }

    suspend fun autoBackup(context: Context): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d("BackupService", "Starting auto backup process")
            
            // Check if there's data to backup
            val hasData = hasCurrentData()
            if (!hasData) {
                Log.d("BackupService", "No data to backup, skipping auto backup")
                return@withContext Result.success("No data to backup")
            }
            
            // Check if we already have a recent backup (within last hour)
            val latestBackupPath = getLatestBackup(context)
            if (latestBackupPath != null) {
                val latestBackupFile = File(latestBackupPath)
                if (latestBackupFile.exists()) {
                    val backupAge = System.currentTimeMillis() - latestBackupFile.lastModified()
                    val oneHour = 60 * 60 * 1000L
                    if (backupAge < oneHour) {
                        Log.d("BackupService", "Recent backup exists (${backupAge / 1000 / 60} minutes old), skipping auto backup")
                        return@withContext Result.success("Recent backup exists")
                    }
                }
            }
            
            Log.d("BackupService", "Starting auto backup")
            
            // Keep only the 5 most recent backups
            val backupDir = getBackupDirectory()
            if (backupDir.exists()) {
                val backupFiles = backupDir.listFiles { file ->
                    file.name.startsWith("core5_backup_") && file.name.endsWith(".json")
                } ?: emptyArray()

                if (backupFiles.size >= 5) {
                    val sortedFiles = backupFiles.sortedBy { it.lastModified() }
                    // Delete oldest backups, keep only 5 most recent
                    for (i in 0 until sortedFiles.size - 4) {
                        sortedFiles[i].delete()
                    }
                }
            }

            val result = createBackup(context)
            Log.d("BackupService", "Auto backup completed: ${result.isSuccess}")
            result
        } catch (e: Exception) {
            Log.e("BackupService", "Error in auto backup", e)
            Result.failure(e)
        }
    }
    
    // Non-suspending version for use in non-coroutine contexts
    fun autoBackupAsync(context: Context) {
        // Use a more robust coroutine scope that won't be cancelled prematurely
        val backupScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        backupScope.launch {
            try {
                Log.d("BackupService", "Starting async auto backup")
                val result = autoBackup(context)
                Log.d("BackupService", "Async auto backup completed: ${result.isSuccess}")
            } catch (e: Exception) {
                Log.e("BackupService", "Error in async auto backup", e)
            } finally {
                // The scope will be cleaned up automatically when the job completes
                // No need to explicitly cancel since it's a SupervisorJob
            }
        }
    }

    suspend fun hasBackupData(context: Context): Boolean = withContext(Dispatchers.IO) {
        try {
            val backup = getLatestBackup(context)
            val hasBackup = backup != null
            Log.d("BackupService", "hasBackupData: $hasBackup, backup path: $backup")
            hasBackup
        } catch (e: Exception) {
            Log.e("BackupService", "Error checking backup data", e)
            false
        }
    }

    suspend fun hasCurrentData(): Boolean = withContext(Dispatchers.IO) {
        try {
            val activeProfile = userProfileRepository.getActiveUserProfile()
            if (activeProfile == null) {
                Log.d("BackupService", "No active profile found")
                return@withContext false
            }
            
            val sessions = workoutSessionRepository.getSessionsForProfile(activeProfile.id)
            val hasData = sessions.isNotEmpty()
            Log.d("BackupService", "hasCurrentData: $hasData, session count: ${sessions.size} for profile ${activeProfile.id}")
            hasData
        } catch (e: Exception) {
            Log.e("BackupService", "Error checking current data", e)
            false
        }
    }

    suspend fun listAllBackups(): List<File> = withContext(Dispatchers.IO) {
        try {
            val backupDir = getBackupDirectory()
            Log.d("BackupService", "Backup directory path: ${backupDir.absolutePath}")
            Log.d("BackupService", "Backup directory exists: ${backupDir.exists()}")
            Log.d("BackupService", "Backup directory can read: ${backupDir.canRead()}")
            
            if (!backupDir.exists()) {
                Log.d("BackupService", "Backup directory does not exist: ${backupDir.absolutePath}")
                return@withContext emptyList()
            }

            // List ALL files in the directory for debugging
            val allFiles = backupDir.listFiles()
            Log.d("BackupService", "All files in backup directory (${allFiles?.size ?: 0}):")
            allFiles?.forEach { file ->
                Log.d("BackupService", "  - ${file.name} (${file.length()} bytes, modified: ${Date(file.lastModified())})")
            }

            val backupFiles = backupDir.listFiles { file ->
                file.name.startsWith("core5_backup_") && file.name.endsWith(".json")
            }?.toList() ?: emptyList()

            Log.d("BackupService", "Found ${backupFiles.size} backup files:")
            backupFiles.forEach { file ->
                Log.d("BackupService", "  - ${file.name} (${file.length()} bytes, modified: ${Date(file.lastModified())})")
            }

            backupFiles
        } catch (e: Exception) {
            Log.e("BackupService", "Error listing backups", e)
            emptyList()
        }
    }

    suspend fun logCurrentDatabaseState() {
        try {
            val activeProfile = userProfileRepository.getActiveUserProfile()
            if (activeProfile == null) {
                Log.d("BackupService", "No active profile found, cannot log database state")
                return
            }
            
            val sessions = workoutSessionRepository.getSessionsForProfile(activeProfile.id)
            Log.d("BackupService", "Current database state for profile ${activeProfile.id}: ${sessions.size} sessions")
            sessions.forEach { session ->
                Log.d("BackupService", "  - exerciseId=${session.exerciseId}: ${session.reps} reps, ${session.durationSeconds} durationSeconds, timestamp=${session.timestamp}")
            }
        } catch (e: Exception) {
            Log.e("BackupService", "Error logging database state", e)
        }
    }

    private fun getBackupDirectory(): File {
        // Try Downloads directory first (most accessible and persistent)
        val downloadsDir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS), "Core5Backups")
        Log.d("BackupService", "Trying Downloads directory: ${downloadsDir.absolutePath}")
        Log.d("BackupService", "Downloads directory exists: ${downloadsDir.exists()}")
        Log.d("BackupService", "Downloads directory can write: ${downloadsDir.canWrite()}")
        
        if (downloadsDir.exists() || downloadsDir.mkdirs()) {
            Log.d("BackupService", "Using Downloads directory: ${downloadsDir.absolutePath}")
            return downloadsDir
        }
        
        // Fallback to Documents directory
        val documentsDir = File(android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOCUMENTS), "Core5Backups")
        Log.d("BackupService", "Trying Documents directory: ${documentsDir.absolutePath}")
        if (documentsDir.exists() || documentsDir.mkdirs()) {
            Log.d("BackupService", "Using Documents directory: ${documentsDir.absolutePath}")
            return documentsDir
        }
        
        // Fallback to app's external files directory
        val appExternalDir = File(android.os.Environment.getExternalStorageDirectory(), "Android/data/com.miamo.core5/files/backups")
        Log.d("BackupService", "Trying app external directory: ${appExternalDir.absolutePath}")
        if (appExternalDir.exists() || appExternalDir.mkdirs()) {
            Log.d("BackupService", "Using app external directory: ${appExternalDir.absolutePath}")
            return appExternalDir
        }
        
        // Last resort: app's internal files directory (will be deleted on uninstall)
        val internalDir = File(android.os.Environment.getDataDirectory(), "Core5Backups")
        Log.d("BackupService", "Using internal directory: ${internalDir.absolutePath}")
        return internalDir
    }

    private fun createBackupFileUsingMediaStore(context: Context, fileName: String, content: String): Result<String> {
        return try {
            // Check if MediaStore.Downloads is available (API 29+)
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                return Result.failure(Exception("MediaStore.Downloads requires API level 29"))
            }

            val contentValues = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, "application/json")
                put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(content.toByteArray())
                }
                
                contentValues.clear()
                contentValues.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
                
                Log.d("BackupService", "Backup created using MediaStore: $uri")
                Result.success(uri.toString())
            } else {
                Log.e("BackupService", "Failed to create MediaStore entry")
                Result.failure(Exception("Failed to create MediaStore entry"))
            }
        } catch (e: Exception) {
            Log.e("BackupService", "Error creating backup using MediaStore", e)
            Result.failure(e)
        }
    }

    private fun readBackupFileUsingMediaStore(context: Context, uri: String): Result<String> {
        return try {
            // Check if MediaStore.Downloads is available (API 29+)
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                return Result.failure(Exception("MediaStore.Downloads requires API level 29"))
            }

            val contentUri = android.net.Uri.parse(uri)
            val resolver = context.contentResolver
            
            resolver.openInputStream(contentUri)?.use { inputStream ->
                val content = inputStream.bufferedReader().readText()
                Log.d("BackupService", "Successfully read backup using MediaStore: $uri")
                Result.success(content)
            } ?: Result.failure(Exception("Failed to open input stream"))
        } catch (e: Exception) {
            Log.e("BackupService", "Error reading backup using MediaStore", e)
            Result.failure(e)
        }
    }

    private fun findBackupFilesUsingMediaStore(context: Context): List<Pair<String, Long>> {
        return try {
            // Check if MediaStore.Downloads is available (API 29+)
            if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                return emptyList()
            }

            val resolver = context.contentResolver
            val projection = arrayOf(
                android.provider.MediaStore.Downloads._ID,
                android.provider.MediaStore.Downloads.DISPLAY_NAME,
                android.provider.MediaStore.Downloads.DATE_MODIFIED
            )
            val selection = "${android.provider.MediaStore.Downloads.DISPLAY_NAME} LIKE 'core5_backup_%' AND ${android.provider.MediaStore.Downloads.DISPLAY_NAME} LIKE '%.json'"
            val sortOrder = "${android.provider.MediaStore.Downloads.DATE_MODIFIED} DESC"
            
            val cursor = resolver.query(
                android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
            )
            
            val backupFiles = mutableListOf<Pair<String, Long>>()
            cursor?.use {
                while (it.moveToNext()) {
                    val id = it.getLong(it.getColumnIndexOrThrow(android.provider.MediaStore.Downloads._ID))
                    val uri = android.content.ContentUris.withAppendedId(
                        android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI, 
                        id
                    ).toString()
                    val dateModified = it.getLong(it.getColumnIndexOrThrow(android.provider.MediaStore.Downloads.DATE_MODIFIED))
                    backupFiles.add(Pair(uri, dateModified))
                }
            }
            
            Log.d("BackupService", "Found ${backupFiles.size} backup files using MediaStore")
            backupFiles
        } catch (e: Exception) {
            Log.e("BackupService", "Error finding backup files using MediaStore", e)
            emptyList()
        }
    }
}
