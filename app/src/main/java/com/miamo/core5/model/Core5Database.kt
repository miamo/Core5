package com.miamo.core5.model

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Exercise::class, WorkoutSession::class, ProgressPhoto::class, UserProfile::class],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class Core5Database : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun progressPhotoDao(): ProgressPhotoDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        // Migration from version 1 to 2: Add displayOrder column to exercises table
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Add displayOrder column with default value 0
                database.execSQL("ALTER TABLE exercises ADD COLUMN displayOrder INTEGER NOT NULL DEFAULT 0")
                
                // Update existing exercises with correct displayOrder values
                // Handstand = 1, Pull-ups = 2, Push-ups = 3, Squats = 4, Plank = 5
                database.execSQL("UPDATE exercises SET displayOrder = 1 WHERE name = 'Handstand'")
                database.execSQL("UPDATE exercises SET displayOrder = 2 WHERE name = 'Pull-ups'")
                database.execSQL("UPDATE exercises SET displayOrder = 3 WHERE name = 'Push-ups'")
                database.execSQL("UPDATE exercises SET displayOrder = 4 WHERE name = 'Squats'")
                database.execSQL("UPDATE exercises SET displayOrder = 5 WHERE name = 'Plank'")
            }
        }
        
        // Migration from version 2 to 3: Add user_profiles table
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                // Create user_profiles table
                database.execSQL("""
                    CREATE TABLE user_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        age INTEGER NOT NULL,
                        weight REAL NOT NULL,
                        height REAL NOT NULL,
                        workoutLevel TEXT NOT NULL,
                        preferredWorkoutDuration INTEGER NOT NULL,
                        restTimeBetweenExercises INTEGER NOT NULL,
                        targetWorkoutsPerWeek INTEGER NOT NULL,
                        favoriteExercises TEXT NOT NULL,
                        avoidExercises TEXT NOT NULL,
                        memoryProfile TEXT NOT NULL,
                        personalRecords TEXT NOT NULL,
                        weeklyGoal INTEGER NOT NULL,
                        currentStreak INTEGER NOT NULL,
                        enableVoiceCommands INTEGER NOT NULL,
                        enableAutoCounting INTEGER NOT NULL,
                        enableProgressPhotos INTEGER NOT NULL,
                        enableAchievements INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        lastUpdated INTEGER NOT NULL
                    )
                """)
                
                // Insert default profile
                val currentTime = System.currentTimeMillis()
                database.execSQL("""
                    INSERT INTO user_profiles (
                        name, age, weight, height, workoutLevel, preferredWorkoutDuration,
                        restTimeBetweenExercises, targetWorkoutsPerWeek, favoriteExercises,
                        avoidExercises, memoryProfile, personalRecords, weeklyGoal,
                        currentStreak, enableVoiceCommands, enableAutoCounting,
                        enableProgressPhotos, enableAchievements, createdAt, lastUpdated
                    ) VALUES (
                        'Default User', 25, 70.0, 170.0, 'BEGINNER', 30, 60, 3,
                        '[]', '[]', 'BALANCED', '{}', 3, 0, 1, 1, 1, 1,
                        $currentTime, $currentTime
                    )
                """)
            }
        }
        
        // Migration from version 3 to 4: Add isActive column to user_profiles table
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                try {
                    // Check if isActive column already exists
                    val cursor = database.query("PRAGMA table_info(user_profiles)")
                    var columnExists = false
                    
                    cursor.use { 
                        while (it.moveToNext()) {
                            val columnName = it.getString(1) // column name is at index 1
                            if (columnName == "isActive") {
                                columnExists = true
                                break
                            }
                        }
                    }
                    
                    if (!columnExists) {
                        // Add isActive column with default value 0 (false)
                        database.execSQL("ALTER TABLE user_profiles ADD COLUMN isActive INTEGER NOT NULL DEFAULT 0")
                        android.util.Log.d("Core5Database", "Added isActive column to user_profiles table")
                        
                        // Set the first profile (Default User) as active
                        database.execSQL("UPDATE user_profiles SET isActive = 1 WHERE id = 1")
                        android.util.Log.d("Core5Database", "Set first profile as active")
                    } else {
                        android.util.Log.d("Core5Database", "isActive column already exists")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("Core5Database", "Error in migration 3_4: ${e.message}", e)
                    // Continue with migration even if there's an error
                }
            }
        }
    }
}
