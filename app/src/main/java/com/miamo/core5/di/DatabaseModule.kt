package com.miamo.core5.di

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.miamo.core5.model.*
import com.miamo.core5.repository.*
import com.miamo.core5.service.BackupService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext appContext: Context,
        callback: RoomDatabase.Callback
    ): Core5Database =
        Room.databaseBuilder(appContext, Core5Database::class.java, "core5_database")
            .addCallback(callback)
            .addMigrations(Core5Database.MIGRATION_1_2, Core5Database.MIGRATION_2_3, Core5Database.MIGRATION_3_4)
            .fallbackToDestructiveMigration() // This will recreate the database if migrations fail
            .build()

    @Provides
    fun provideExerciseDao(db: Core5Database): ExerciseDao = db.exerciseDao()

    @Provides
    fun provideWorkoutSessionDao(db: Core5Database): WorkoutSessionDao = db.workoutSessionDao()

    @Provides
    fun provideProgressPhotoDao(db: Core5Database): ProgressPhotoDao = db.progressPhotoDao()

    @Provides
    fun provideExerciseRepository(dao: ExerciseDao): ExerciseRepository = ExerciseRepository(dao)

    @Provides
    fun provideWorkoutSessionRepository(dao: WorkoutSessionDao): WorkoutSessionRepository = WorkoutSessionRepository(dao)

    @Provides
    fun provideProgressPhotoRepository(dao: ProgressPhotoDao): ProgressPhotoRepository = ProgressPhotoRepository(dao)
    
    @Provides
    fun provideUserProfileDao(db: Core5Database): UserProfileDao = db.userProfileDao()
    
    @Provides
    fun provideUserProfileRepository(dao: UserProfileDao): UserProfileRepository = UserProfileRepository(dao)

    @Provides
    fun provideStatisticsRepository(
        exerciseDao: ExerciseDao,
        workoutSessionDao: WorkoutSessionDao
    ): com.miamo.core5.repository.StatisticsRepository =
        com.miamo.core5.repository.StatisticsRepository(exerciseDao, workoutSessionDao)

    @Provides
    @Singleton
    fun provideBackupService(
        exerciseRepository: ExerciseRepository,
        workoutSessionRepository: WorkoutSessionRepository
    ): BackupService = BackupService(exerciseRepository, workoutSessionRepository)

    @Provides
    @Singleton
    fun provideRoomCallback(): RoomDatabase.Callback {
        return object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                // Database seeding will be handled separately to avoid circular dependencies
            }
        }
    }
}
