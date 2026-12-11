package com.miamo.core5.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector
import com.miamo.core5.R

sealed class NavRoute(val route: String, val labelId: Int = 0, val icon: ImageVector? = null) {
    // Main Tabs
    object Library : NavRoute("library", R.string.nav_library, Icons.AutoMirrored.Filled.LibraryBooks)
    object Workout : NavRoute("workout", R.string.nav_workout, Icons.Default.FitnessCenter)
    object Statistics : NavRoute("statistics", R.string.nav_statistics, Icons.Default.BarChart)
    object Photos : NavRoute("photos", R.string.nav_photos, Icons.Default.PhotoLibrary)
    object Settings : NavRoute("settings", R.string.nav_settings, Icons.Default.Settings)

    // Sub-screens
    object Onboarding : NavRoute("onboarding")
    object ExerciseDetail : NavRoute("exerciseDetail/{exerciseId}") {
        fun createRoute(exerciseId: Int) = "exerciseDetail/$exerciseId"
    }
    object WorkoutSummary : NavRoute("workoutSummary")
    object PlanList : NavRoute("planList")
    object PlanEditor : NavRoute("planEditor?planId={planId}") {
        fun createRoute(planId: Int = -1) = "planEditor?planId=$planId"
    }
    object Achievements : NavRoute("achievements")
    object UserProfile : NavRoute("userProfile")
    object Calibration : NavRoute("calibration")

    companion object {
        val bottomNavItems: List<NavRoute>
            get() = listOf(Library, Workout, Statistics, Photos, Settings)
    }
}
