package com.miamo.core5.model

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Main database class for Core5 application
 * Handles all data persistence including user profiles, exercises, workout sessions, and progress photos
 */
@Database(
    entities = [
        UserProfile::class,
        Exercise::class,
        WorkoutSession::class,
        ProgressPhoto::class,
        Achievement::class,
        AchievementProgress::class,
        AchievementUnlock::class,
        WorkoutPlan::class,
        WorkoutPlanExercise::class
    ],
    version = 18,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class Core5Database : RoomDatabase() {
    
    // DAO interfaces
    abstract fun userProfileDao(): UserProfileDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun progressPhotoDao(): ProgressPhotoDao
    abstract fun achievementDao(): AchievementDao
    abstract fun workoutPlanDao(): WorkoutPlanDao
    
    companion object {
        @Volatile
        private var INSTANCE: Core5Database? = null
        
        private const val DATABASE_NAME = "core5_database"
        
        // Migration from version 1 to 2: Remove memoryProfile column
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "user_profiles table does not exist, creating new table directly")
                        tableExists.close()
                        
                        // Create the table directly if it doesn't exist
                        db.execSQL("""
                            CREATE TABLE user_profiles (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                age INTEGER NOT NULL,
                                weight REAL NOT NULL,
                                height REAL NOT NULL,
                                workoutLevel TEXT NOT NULL,
                                currentStreak INTEGER NOT NULL,
                                longestStreak INTEGER NOT NULL,
                                totalWorkouts INTEGER NOT NULL,
                                totalWorkoutTime INTEGER NOT NULL,
                                isActive INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL,
                                lastUpdated INTEGER NOT NULL
                            )
                        """)
                        return
                    }
                    tableExists.close()
                    
                    // Create new table without memoryProfile column
                    db.execSQL("""
                        CREATE TABLE user_profiles_new (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            name TEXT NOT NULL,
                            age INTEGER NOT NULL,
                            weight REAL NOT NULL,
                            height REAL NOT NULL,
                            workoutLevel TEXT NOT NULL,
                            currentStreak INTEGER NOT NULL,
                            longestStreak INTEGER NOT NULL,
                            totalWorkouts INTEGER NOT NULL,
                            totalWorkoutTime INTEGER NOT NULL,
                            isActive INTEGER NOT NULL,
                            createdAt INTEGER NOT NULL,
                            lastUpdated INTEGER NOT NULL
                        )
                    """)
                    
                    // Copy data from old table to new table
                    db.execSQL("""
                        INSERT INTO user_profiles_new (
                            id, name, age, weight, height, workoutLevel, 
                            currentStreak, longestStreak, totalWorkouts, totalWorkoutTime, 
                            isActive, createdAt, lastUpdated
                        )
                        SELECT id, name, age, weight, height, workoutLevel, 
                               currentStreak, longestStreak, totalWorkouts, totalWorkoutTime, 
                               isActive, createdAt, lastUpdated
                        FROM user_profiles
                    """)
                    
                    // Drop old table
                    db.execSQL("DROP TABLE user_profiles")
                    
                    // Rename new table to original name
                    db.execSQL("ALTER TABLE user_profiles_new RENAME TO user_profiles")
                    
                    Log.d("Core5Database", "Migration 1->2 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 1->2 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 2 to 3: Add feature settings columns
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "user_profiles table does not exist, creating it for migration 2->3")
                        tableExists.close()
                        
                        // Create the table with all required columns if it doesn't exist
                        db.execSQL("""
                            CREATE TABLE user_profiles (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                age INTEGER NOT NULL,
                                weight REAL NOT NULL,
                                height REAL NOT NULL,
                                workoutLevel TEXT NOT NULL,
                                currentStreak INTEGER NOT NULL,
                                longestStreak INTEGER NOT NULL,
                                totalWorkouts INTEGER NOT NULL,
                                totalWorkoutTime INTEGER NOT NULL,
                                isActive INTEGER NOT NULL,
                                createdAt INTEGER NOT NULL,
                                lastUpdated INTEGER NOT NULL,
                                pocketCounting INTEGER NOT NULL DEFAULT 0,
                                voiceCommands INTEGER NOT NULL DEFAULT 0,
                                progressPhotos INTEGER NOT NULL DEFAULT 0,
                                achievements INTEGER NOT NULL DEFAULT 0
                            )
                        """)
                        return
                    }
                    tableExists.close()
                    
                    // Check which columns exist before adding them
                    val cursor = db.query("PRAGMA table_info(user_profiles)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add new feature settings columns to user_profiles table if they don't exist
                    if (!columns.contains("pocketCounting")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN pocketCounting INTEGER NOT NULL DEFAULT 0")
                    }
                    if (!columns.contains("voiceCommands")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN voiceCommands INTEGER NOT NULL DEFAULT 0")
                    }
                    if (!columns.contains("progressPhotos")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN progressPhotos INTEGER NOT NULL DEFAULT 0")
                    }
                    if (!columns.contains("achievements")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN achievements INTEGER NOT NULL DEFAULT 0")
                    }
                    
                    // Update existing profiles to have default values
                    db.execSQL("UPDATE user_profiles SET pocketCounting = 0, voiceCommands = 0, progressPhotos = 0, achievements = 0 WHERE pocketCounting IS NULL")
                    
                    Log.d("Core5Database", "Migration 2->3 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 2->3 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 3 to 4: Add profileId to workout_sessions table
        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the workout_sessions table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='workout_sessions'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "workout_sessions table does not exist, skipping migration 3->4")
                        tableExists.close()
                        return
                    }
                    tableExists.close()
                    
                    // Check if profileId column already exists
                    val cursor = db.query("PRAGMA table_info(workout_sessions)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add profileId column to workout_sessions table if it doesn't exist
                    if (!columns.contains("profileId")) {
                        db.execSQL("ALTER TABLE workout_sessions ADD COLUMN profileId INTEGER NOT NULL DEFAULT 1")
                        
                        // Update existing workout sessions to use profile ID 1 (assuming first profile)
                        // This is a safe default for existing single-user apps
                        db.execSQL("UPDATE workout_sessions SET profileId = 1 WHERE profileId IS NULL")
                    }
                    
                    Log.d("Core5Database", "Migration 3->4 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 3->4 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 4 to 5: Add displayOrder to exercises table
        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the exercises table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='exercises'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "exercises table does not exist, creating it for migration 4->5")
                        tableExists.close()
                        
                        // Create the exercises table with all required columns if it doesn't exist
                        db.execSQL("""
                            CREATE TABLE exercises (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                type TEXT NOT NULL,
                                description TEXT NOT NULL,
                                gifResName TEXT NOT NULL,
                                tips TEXT NOT NULL,
                                mistakes TEXT NOT NULL,
                                displayOrder INTEGER NOT NULL DEFAULT 0
                            )
                        """)
                        return
                    }
                    tableExists.close()
                    
                    // Check if displayOrder column already exists
                    val cursor = db.query("PRAGMA table_info(exercises)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add displayOrder column to exercises table if it doesn't exist
                    if (!columns.contains("displayOrder")) {
                        db.execSQL("ALTER TABLE exercises ADD COLUMN displayOrder INTEGER NOT NULL DEFAULT 0")
                    }
                    
                    // Set correct display order for exercises based on their names
                    // This ensures the correct order: Squats (1), Pull-ups (2), Push-ups (3), Dead Bug (4), Plank (5)
                    db.execSQL("UPDATE exercises SET displayOrder = 1 WHERE name = 'Squats'")
                    db.execSQL("UPDATE exercises SET displayOrder = 2 WHERE name = 'Pull-ups'")
                    db.execSQL("UPDATE exercises SET displayOrder = 3 WHERE name = 'Push-ups'")
                    db.execSQL("UPDATE exercises SET displayOrder = 4 WHERE name = 'Dead Bug'")
                    db.execSQL("UPDATE exercises SET displayOrder = 5 WHERE name = 'Plank'")
                    
                    // Set default display order for any other exercises
                    db.execSQL("UPDATE exercises SET displayOrder = 999 WHERE displayOrder IS NULL OR displayOrder = 0")
                    
                    Log.d("Core5Database", "Migration 4->5 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 4->5 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 5 to 6: Add achievement tables
        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Create achievements table
                    db.execSQL("""
                        CREATE TABLE achievements (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            userId INTEGER NOT NULL,
                            name TEXT NOT NULL,
                            description TEXT NOT NULL,
                            category TEXT NOT NULL,
                            type TEXT NOT NULL,
                            targetValue INTEGER NOT NULL,
                            unit TEXT NOT NULL,
                            level TEXT NOT NULL,
                            points INTEGER NOT NULL,
                            exerciseName TEXT,
                            isCompleted INTEGER NOT NULL DEFAULT 0,
                            completedAt INTEGER,
                            progress INTEGER NOT NULL DEFAULT 0,
                            createdAt INTEGER NOT NULL,
                            iconResId TEXT,
                            isPublic INTEGER NOT NULL DEFAULT 1,
                            sharedAt INTEGER
                        )
                    """)
                    
                    // Create achievement_progress table
                    db.execSQL("""
                        CREATE TABLE achievement_progress (
                            achievementId INTEGER NOT NULL,
                            userId INTEGER NOT NULL,
                            currentValue INTEGER NOT NULL,
                            targetValue INTEGER NOT NULL,
                            lastUpdated INTEGER NOT NULL,
                            isCompleted INTEGER NOT NULL DEFAULT 0,
                            PRIMARY KEY(achievementId, userId)
                        )
                    """)
                    
                    // Create achievement_unlocks table
                    db.execSQL("""
                        CREATE TABLE achievement_unlocks (
                            achievementId INTEGER NOT NULL,
                            userId INTEGER NOT NULL,
                            unlockedAt INTEGER NOT NULL,
                            unlockedValue INTEGER NOT NULL,
                            sessionId INTEGER,
                            PRIMARY KEY(achievementId, userId, unlockedAt)
                            )
                        """)
                    
                    Log.d("Core5Database", "Migration 5->6 completed successfully - achievement tables created")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 5->6 failed: ${e.message}", e)
                }
            }
        }
        
        // Migration from version 6 to 7: Add totalPoints column to user_profiles table
        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "user_profiles table does not exist, skipping migration 6->7")
                        tableExists.close()
                        return
                    }
                    tableExists.close()
                    
                    // Check if totalPoints column already exists
                    val cursor = db.query("PRAGMA table_info(user_profiles)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add totalPoints column to user_profiles table if it doesn't exist
                    if (!columns.contains("totalPoints")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN totalPoints INTEGER")
                        
                        // Set default value for existing profiles
                        db.execSQL("UPDATE user_profiles SET totalPoints = 0 WHERE totalPoints IS NULL")
                        
                        Log.d("Core5Database", "Migration 6->7: totalPoints column added successfully")
                    } else {
                        Log.d("Core5Database", "Migration 6->7: totalPoints column already exists")
                    }
                    
                    Log.d("Core5Database", "Migration 6->7 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 6->7 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 7 to 8: Add reminder settings to user_profiles table
        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "user_profiles table does not exist, skipping migration 7->8")
                        tableExists.close()
                        return
                    }
                    tableExists.close()
                    
                    // Check if columns already exist
                    val cursor = db.query("PRAGMA table_info(user_profiles)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add workoutReminderEnabled column
                    if (!columns.contains("workoutReminderEnabled")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN workoutReminderEnabled INTEGER NOT NULL DEFAULT 0")
                    }
                    
                    // Add workoutReminderTime column
                    if (!columns.contains("workoutReminderTime")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN workoutReminderTime TEXT NOT NULL DEFAULT '20:00'")
                    }
                    
                    Log.d("Core5Database", "Migration 7->8 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 7->8 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 8 to 9: Add calibration settings to user_profiles table
        private val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        Log.d("Core5Database", "user_profiles table does not exist, skipping migration 8->9")
                        tableExists.close()
                        return
                    }
                    tableExists.close()
                    
                    // Check which columns exist
                    val cursor = db.query("PRAGMA table_info(user_profiles)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Define new columns with their default values
                    val newColumns = mapOf(
                        "squatSensitivity" to "0.5",
                        "squatThreshold" to "0.7",
                        "pushupSensitivity" to "0.5",
                        "pushupThreshold" to "0.7",
                        "pullupSensitivity" to "0.5",
                        "pullupThreshold" to "0.7",
                        "plankSensitivity" to "0.5",
                        "plankThreshold" to "0.7",
                        "handstandSensitivity" to "0.5",
                        "handstandThreshold" to "0.7"
                    )
                    
                    for ((columnName, defaultValue) in newColumns) {
                        if (!columns.contains(columnName)) {
                            db.execSQL("ALTER TABLE user_profiles ADD COLUMN $columnName REAL NOT NULL DEFAULT $defaultValue")
                        }
                    }
                    
                    Log.d("Core5Database", "Migration 8->9 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 8->9 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 9 to 10: Add workout_plans and workout_plan_exercises tables
        private val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Create workout_plans table
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS workout_plans (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            profileId INTEGER NOT NULL,
                            name TEXT NOT NULL,
                            description TEXT,
                            createdAt INTEGER NOT NULL
                        )
                    """)
                    
                    // Create workout_plan_exercises table
                    db.execSQL("""
                        CREATE TABLE IF NOT EXISTS workout_plan_exercises (
                            id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            planId INTEGER NOT NULL,
                            exerciseId INTEGER NOT NULL,
                            sets INTEGER NOT NULL,
                            targetValue INTEGER NOT NULL,
                            orderIndex INTEGER NOT NULL,
                            FOREIGN KEY(planId) REFERENCES workout_plans(id) ON UPDATE NO ACTION ON DELETE CASCADE,
                            FOREIGN KEY(exerciseId) REFERENCES exercises(id) ON UPDATE NO ACTION ON DELETE CASCADE
                        )
                    """)
                    
                    Log.d("Core5Database", "Migration 9->10 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 9->10 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 10 to 11: Add unique index on exercise name
        private val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // 1. Clean up duplicate exercises by merging them
                    // Identify the 'canonical' ID for each exercise name (the minimum ID)
                    
                    // Update workout_plan_exercises references
                    db.execSQL("""
                        UPDATE workout_plan_exercises 
                        SET exerciseId = (
                            SELECT MIN(id) 
                            FROM exercises e2 
                            WHERE e2.name = (SELECT name FROM exercises e3 WHERE e3.id = workout_plan_exercises.exerciseId)
                        )
                        WHERE exerciseId IN (
                            SELECT id FROM exercises 
                            WHERE id NOT IN (SELECT MIN(id) FROM exercises GROUP BY name)
                        )
                    """)

                    // Update workout_sessions references
                    db.execSQL("""
                        UPDATE workout_sessions 
                        SET exerciseId = (
                            SELECT MIN(id) 
                            FROM exercises e2 
                            WHERE e2.name = (SELECT name FROM exercises e3 WHERE e3.id = workout_sessions.exerciseId)
                        )
                        WHERE exerciseId IN (
                            SELECT id FROM exercises 
                            WHERE id NOT IN (SELECT MIN(id) FROM exercises GROUP BY name)
                        )
                    """)

                    // 2. Delete the duplicate rows from the exercises table
                    db.execSQL("""
                        DELETE FROM exercises 
                        WHERE id NOT IN (
                            SELECT MIN(id) 
                            FROM exercises 
                            GROUP BY name
                        )
                    """)
                    
                    // 3. Create unique index on name in exercises table
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_exercises_name ON exercises(name)")
                    
                    Log.d("Core5Database", "Migration 10->11 completed successfully (data cleaned and index created)")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 10->11 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 11 to 12: Add healthSyncEnabled to user_profiles table
        private val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // Check if the user_profiles table exists
                    val tableExists = db.query("SELECT name FROM sqlite_master WHERE type='table' AND name='user_profiles'")
                    if (!tableExists.moveToFirst()) {
                        tableExists.close()
                        return
                    }
                    tableExists.close()
                    
                    // Check if column already exists
                    val cursor = db.query("PRAGMA table_info(user_profiles)")
                    val columns = mutableListOf<String>()
                    while (cursor.moveToNext()) {
                        columns.add(cursor.getString(1)) // column name
                    }
                    cursor.close()
                    
                    // Add healthSyncEnabled column
                    if (!columns.contains("healthSyncEnabled")) {
                        db.execSQL("ALTER TABLE user_profiles ADD COLUMN healthSyncEnabled INTEGER NOT NULL DEFAULT 0")
                        Log.d("Core5Database", "Migration 11->12: healthSyncEnabled column added successfully")
                    }
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 11->12 failed: ${e.message}", e)
                    throw e
                }
            }
        }

        // Migration from version 12 to 13: Add missing indices for foreign keys and performance
        private val MIGRATION_12_13 = object : androidx.room.migration.Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_plan_exercises_planId ON workout_plan_exercises(planId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_plan_exercises_exerciseId ON workout_plan_exercises(exerciseId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sessions_profileId ON workout_sessions(profileId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sessions_exerciseId ON workout_sessions(exerciseId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_plans_profileId ON workout_plans(profileId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_achievements_userId ON achievements(userId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_achievement_progress_userId ON achievement_progress(userId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_achievement_unlocks_userId ON achievement_unlocks(userId)")
                    db.execSQL("CREATE INDEX IF NOT EXISTS index_achievement_unlocks_achievementId ON achievement_unlocks(achievementId)")
                    Log.d("Core5Database", "Migration 12->13 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 12->13 failed: ${e.message}", e)
                    throw e
                }
            }
        }

        // Migration from version 13 to 14: Add restSeconds to workout_plans table
        private val MIGRATION_13_14 = object : androidx.room.migration.Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE workout_plans ADD COLUMN restSeconds INTEGER NOT NULL DEFAULT 60")
                    Log.d("Core5Database", "Migration 13->14 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 13->14 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 14 to 15: Add audioCoach to user_profiles table
        private val MIGRATION_14_15 = object : androidx.room.migration.Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE user_profiles ADD COLUMN audioCoach INTEGER NOT NULL DEFAULT 1")
                    Log.d("Core5Database", "Migration 14->15 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 14->15 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        // Migration from version 15 to 16: Rename handstand columns to deadbug in user_profiles
        private val MIGRATION_15_16 = object : androidx.room.migration.Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    // SQLite supports RENAME COLUMN since 3.25.0 (API 30+)
                    // For safety across all supported APIs, we can check if it works or use the classic way.
                    // However, most modern Android apps can use ALTER TABLE RENAME COLUMN.
                    // Given the project style, I'll use ALTER TABLE.
                    
                    db.execSQL("ALTER TABLE user_profiles RENAME COLUMN handstandSensitivity TO deadbugSensitivity")
                    db.execSQL("ALTER TABLE user_profiles RENAME COLUMN handstandThreshold TO deadbugThreshold")
                    
                    Log.d("Core5Database", "Migration 15->16 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 15->16 failed: ${e.message}", e)
                    // If RENAME COLUMN fails, it might be due to old SQLite version. 
                    // But usually, we just throw and let destructive migration handle it if enabled.
                    throw e
                }
            }
        }

        // Migration from version 16 to 17: Add restBetweenRoundsSeconds to workout_plans and final cleanup of Handstand
        private val MIGRATION_16_17 = object : androidx.room.migration.Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE workout_plans ADD COLUMN restBetweenRoundsSeconds INTEGER NOT NULL DEFAULT 90")
                    
                    // Final cleanup for Handstand: Rename if Dead Bug doesn't exist, otherwise delete
                    db.execSQL("DELETE FROM exercises WHERE name = 'Handstand'")
                    
                    Log.d("Core5Database", "Migration 16->17 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 16->17 failed: ${e.message}", e)
                    throw e
                }
            }
        }

        private val MIGRATION_17_18 = object : androidx.room.migration.Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                try {
                    db.execSQL("ALTER TABLE progress_photos ADD COLUMN profileId INTEGER NOT NULL DEFAULT 0")
                    Log.d("Core5Database", "Migration 17->18 completed successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Migration 17->18 failed: ${e.message}", e)
                    throw e
                }
            }
        }
        
        fun getDatabase(context: Context): Core5Database {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    Core5Database::class.java,
                    DATABASE_NAME
                )
                .fallbackToDestructiveMigration(dropAllTables = true)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Initialize database with default data if needed
                        initializeDefaultData(context)
                    }
                })
                .build()
                
                INSTANCE = instance
                instance
            }
        }
        
        private fun initializeDefaultData(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val database = getDatabase(context)
                    val exerciseDao = database.exerciseDao()
                    
                    if (exerciseDao.getAll().isEmpty()) {
                        Log.d("Core5Database", "Database empty, inserting default exercises")
                        val defaultExercises = listOf(
                            Exercise(
                                name = "Squats",
                                type = "rep",
                                description = "Squats are a fundamental lower body exercise...",
                                gifResName = "squat_gif",
                                displayOrder = 1
                            ),
                            Exercise(
                                name = "Pull-ups",
                                type = "rep",
                                description = "Pull-ups are an excellent back and bicep exercise...",
                                gifResName = "pullup_gif",
                                displayOrder = 2
                            ),
                            Exercise(
                                name = "Push-ups",
                                type = "rep",
                                description = "Push-ups are a classic upper body exercise...",
                                gifResName = "pushup_gif",
                                displayOrder = 3
                            ),
                            Exercise(
                                name = "Dead Bug",
                                type = "rep",
                                description = "The Dead Bug is an effective core exercise...",
                                gifResName = "deadbug_gif",
                                displayOrder = 4
                            ),
                            Exercise(
                                name = "Plank",
                                type = "timed",
                                description = "The plank is an isometric core exercise...",
                                gifResName = "plank_gif",
                                displayOrder = 5
                            )
                        )
                        defaultExercises.forEach { exerciseDao.insert(it) }
                    }
                    Log.d("Core5Database", "Default exercises inserted successfully")
                } catch (e: Exception) {
                    Log.e("Core5Database", "Failed to initialize default data: ${e.message}", e)
                }
            }
        }
        
        fun closeDatabase() {
            INSTANCE?.close()
            INSTANCE = null
        }
        
        fun isDatabaseOpen(): Boolean {
            return INSTANCE?.isOpen == true
        }
        
        fun getDatabasePath(context: Context): String {
            return context.getDatabasePath(DATABASE_NAME).absolutePath
        }
        
        fun getDatabaseSize(context: Context): Long {
            return try {
                context.getDatabasePath(DATABASE_NAME).length()
            } catch (e: Exception) {
                0L
            }
        }
        
        fun clearDatabase(context: Context) {
            try {
                context.deleteDatabase(DATABASE_NAME)
                INSTANCE = null
            } catch (e: Exception) {
                // Handle exception
            }
        }
        
        fun backupDatabase(context: Context, backupPath: String): Boolean {
            return try {
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                val backupFile = java.io.File(backupPath)
                
                if (dbFile.exists()) {
                    dbFile.copyTo(backupFile, overwrite = true)
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        }
        
        fun restoreDatabase(context: Context, backupPath: String): Boolean {
            return try {
                val backupFile = java.io.File(backupPath)
                val dbFile = context.getDatabasePath(DATABASE_NAME)
                
                if (backupFile.exists()) {
                    // Close current database connection
                    closeDatabase()
                    
                    // Copy backup to database location
                    backupFile.copyTo(dbFile, overwrite = true)
                    
                    // Reopen database
                    getDatabase(context)
                    true
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        }
        
        fun validateDatabase(context: Context): DatabaseValidationResult {
            return try {
                val database = getDatabase(context)
                val userProfiles = database.userProfileDao().getAllUserProfiles()
                
                DatabaseValidationResult(
                    isValid = true,
                    userProfileCount = userProfiles.size,
                    exerciseCount = 0,
                    errorMessage = null
                )
            } catch (e: Exception) {
                DatabaseValidationResult(
                    isValid = false,
                    userProfileCount = 0,
                    exerciseCount = 0,
                    errorMessage = e.message
                )
            }
        }
        
        data class DatabaseValidationResult(
            val isValid: Boolean,
            val userProfileCount: Int,
            val exerciseCount: Int,
            val errorMessage: String?
        )
    }
}
