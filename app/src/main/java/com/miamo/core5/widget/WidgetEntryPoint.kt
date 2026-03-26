package com.miamo.core5.widget

import com.miamo.core5.repository.UserProfileRepository
import com.miamo.core5.repository.WorkoutSessionRepository
import com.miamo.core5.repository.ExerciseRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun workoutSessionRepository(): WorkoutSessionRepository
    fun userProfileRepository(): UserProfileRepository
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ExtendedWidgetEntryPoint : WidgetEntryPoint {
    fun exerciseRepository(): ExerciseRepository
}

/**
 * EntryPoint for providing dependencies to PullUpWidgetReceiver.
 * This EntryPoint provides access to the repositories needed by the receiver.
 * IMPORTANT: The path must exactly match your receiver's class path when used.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface PullUpWidgetReceiverEntryPoint {
    fun workoutSessionRepository(): WorkoutSessionRepository
    fun userProfileRepository(): UserProfileRepository
    fun exerciseRepository(): ExerciseRepository
}

