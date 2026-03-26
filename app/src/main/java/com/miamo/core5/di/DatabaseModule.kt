package com.miamo.core5.di

import android.content.Context
import androidx.room.Room


import com.miamo.core5.model.*
import com.miamo.core5.repository.*
import com.miamo.core5.service.BackupService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.hilt.android.qualifiers.ApplicationContext

import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    @Suppress("unused")
    fun provideDatabase(
        @ApplicationContext appContext: Context
    ): Core5Database {
        return Core5Database.getDatabase(appContext)
    }

    @Provides
    @Suppress("unused")
    fun provideExerciseDao(db: Core5Database): ExerciseDao {
        // Explicitly use the database parameter to satisfy the linter
        return db.exerciseDao()
    }

    @Provides
    @Suppress("unused")
    fun provideWorkoutSessionDao(db: Core5Database): WorkoutSessionDao {
        // Explicitly use the database parameter to satisfy the linter
        return db.workoutSessionDao()
    }

    @Provides
    @Suppress("unused")
    fun provideProgressPhotoDao(db: Core5Database): ProgressPhotoDao {
        // Explicitly use the database parameter to satisfy the linter
        return db.progressPhotoDao()
    }

    @Provides
    @Suppress("unused")
    fun provideExerciseRepository(dao: ExerciseDao): ExerciseRepository = ExerciseRepository(dao)

    @Provides
    @Suppress("unused")
    fun provideWorkoutSessionRepository(dao: WorkoutSessionDao): WorkoutSessionRepository = WorkoutSessionRepository(dao)

    @Provides
    @Suppress("unused")
    fun provideProgressPhotoRepository(dao: ProgressPhotoDao): ProgressPhotoRepository = ProgressPhotoRepository(dao)
    
    @Provides
    @Suppress("unused")
    fun provideUserProfileDao(db: Core5Database): UserProfileDao {
        // Explicitly use the database parameter to satisfy the linter
        return db.userProfileDao()
    }
    
    @Provides
    @Suppress("unused")
    fun provideUserProfileRepository(db: Core5Database): UserProfileRepository = UserProfileRepository(db)

    @Provides
    @Suppress("unused")
    fun provideStatisticsRepository(
        userProfileDao: UserProfileDao,
        workoutSessionDao: WorkoutSessionDao,
        exerciseDao: ExerciseDao
    ): StatisticsRepository =
        StatisticsRepository(userProfileDao, workoutSessionDao, exerciseDao)

    @Provides
    @Singleton
    @Suppress("unused")
    fun provideBackupService(
        exerciseRepository: ExerciseRepository,
        workoutSessionRepository: WorkoutSessionRepository,
        userProfileRepository: UserProfileRepository
    ): BackupService = BackupService(exerciseRepository, workoutSessionRepository, userProfileRepository)

    @Provides
    @Singleton
    @Suppress("unused")
    fun provideAchievementDao(db: Core5Database): AchievementDao {
        return db.achievementDao()
    }

    @Provides
    @Singleton
    @Suppress("unused")
    fun provideAchievementRepository(dao: AchievementDao): AchievementRepository = AchievementRepository(dao)

}
