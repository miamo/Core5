package com.miamo.core5.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.miamo.core5.R

@Composable
fun MainAppScaffold(
    onLanguageChange: (String) -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    
    val userProfileViewModel: UserProfileViewModel = hiltViewModel()
    val workoutViewModel: WorkoutViewModel = hiltViewModel()
    
    val activeProfile by userProfileViewModel.activeProfile.collectAsState()
    val startRoute = remember(activeProfile) {
        if (activeProfile == null) NavRoute.Onboarding.route else NavRoute.Library.route
    }

    // Show bottom bar only on top-level tabs
    val showBottomBar = currentDestination?.route in NavRoute.bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    NavRoute.bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { screen.icon?.let { Icon(it, contentDescription = null) } },
                            label = { Text(stringResource(screen.labelId)) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colorResource(id = R.color.workout_primary),
                                selectedTextColor = colorResource(id = R.color.workout_primary),
                                unselectedIconColor = colorResource(id = R.color.text_tertiary),
                                unselectedTextColor = colorResource(id = R.color.text_tertiary),
                                indicatorColor = colorResource(id = R.color.surface_medium)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startRoute,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoute.Onboarding.route) {
                OnboardingScreen(
                    onFinished = { name, age, weight, height, level ->
                        userProfileViewModel.createProfile(name, age, weight, height, level)
                        navController.navigate(NavRoute.Library.route) {
                            popUpTo(NavRoute.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(NavRoute.Library.route) {
                val exercises by workoutViewModel.exercises.collectAsState()
                ExerciseLibraryScreen(
                    exercises = exercises,
                    onExerciseClick = { exercise ->
                        navController.navigate(NavRoute.ExerciseDetail.createRoute(exercise.id))
                    }
                )
            }

            composable(
                route = NavRoute.ExerciseDetail.route,
                arguments = listOf(navArgument("exerciseId") { type = NavType.IntType })
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getInt("exerciseId") ?: 0
                val exercises by workoutViewModel.exercises.collectAsState()
                ExerciseDetailScreen(
                    exerciseId = exerciseId,
                    exercises = exercises,
                    onBackClick = { navController.popBackStack() },
                    onStartWorkoutClick = { exercise ->
                        workoutViewModel.selectExercise(exercise)
                        navController.navigate(NavRoute.Workout.route)
                    }
                )
            }

            composable(NavRoute.Workout.route) {
                val exercises by workoutViewModel.exercises.collectAsState()
                val selectedExercise by workoutViewModel.selectedExercise.collectAsState()
                val currentRepCount by workoutViewModel.currentRepCount.collectAsState()
                val timerSeconds by workoutViewModel.timerSeconds.collectAsState()
                val isTimerRunning by workoutViewModel.isTimerRunning.collectAsState()
                val isWorkoutMode by workoutViewModel.isWorkoutMode.collectAsState()
                val workoutProgress by workoutViewModel.workoutProgress.collectAsState()
                val currentRound by workoutViewModel.currentRound.collectAsState()
                val currentSet by workoutViewModel.currentSet.collectAsState()
                val totalSets by workoutViewModel.totalSets.collectAsState()
                val targetValue by workoutViewModel.targetValue.collectAsState()
                val currentPlan by workoutViewModel.currentPlan.collectAsState()
                val currentExerciseIndex by workoutViewModel.currentExerciseIndex.collectAsState()
                val isCountdownActive by workoutViewModel.isCountdownActive.collectAsState()
                val countdownSeconds by workoutViewModel.countdownSeconds.collectAsState()
                val isRegenerationActive by workoutViewModel.isRegenerationActive.collectAsState()
                val regenerationSeconds by workoutViewModel.regenerationSeconds.collectAsState()

                WorkoutScreen(
                    exercises = exercises,
                    selectedExercise = selectedExercise,
                    currentRepCount = currentRepCount,
                    timerSeconds = timerSeconds,
                    isTimerRunning = isTimerRunning,
                    isWorkoutMode = isWorkoutMode,
                    workoutProgress = workoutProgress,
                    currentRound = currentRound,
                    currentSet = currentSet,
                    totalSets = totalSets,
                    targetValue = targetValue,
                    currentPlan = currentPlan,
                    currentExerciseIndex = currentExerciseIndex,
                    isCountdownActive = isCountdownActive,
                    countdownSeconds = countdownSeconds,
                    isRegenerationActive = isRegenerationActive,
                    regenerationSeconds = regenerationSeconds,
                    isAutomaticCountingEnabled = activeProfile?.pocketCounting ?: false,
                    isVoiceCommandsEnabled = activeProfile?.voiceCommands ?: false,
                    onExerciseSelected = { workoutViewModel.selectExercise(it) },
                    onStartClick = { workoutViewModel.startCountdown() },
                    onPauseClick = { workoutViewModel.pauseTimer() },
                    onResetClick = { workoutViewModel.reset() },
                    onIncrementClick = { workoutViewModel.incrementRep() },
                    onDecrementClick = { workoutViewModel.decrementRep() },
                    onLogClick = { workoutViewModel.logCurrentWorkout(activeProfile?.id ?: 0, "Manual log") },
                    onToggleWorkoutMode = { 
                        if (workoutViewModel.isWorkoutMode.value) workoutViewModel.endWorkoutMode() 
                        else workoutViewModel.startWorkoutMode() 
                    },
                    onMyPlansClick = { navController.navigate(NavRoute.PlanList.route) },
                    onNextExerciseClick = { workoutViewModel.nextExercise() },
                    onSkipRegeneration = { workoutViewModel.skipRegeneration() }
                )
                
                val completed by workoutViewModel.workoutCompleted.collectAsState()
                if (completed) {
                    LaunchedEffect(Unit) {
                        navController.navigate(NavRoute.WorkoutSummary.route) {
                            popUpTo(NavRoute.Workout.route) { inclusive = true }
                        }
                    }
                }
            }

            composable(NavRoute.WorkoutSummary.route) {
                val summary by workoutViewModel.workoutSummary.collectAsState()
                summary?.let {
                    WorkoutSummaryScreen(
                        summary = it,
                        onDoneClick = { navController.navigate(NavRoute.Workout.route) }
                    )
                }
            }

            composable(NavRoute.PlanList.route) {
                val planViewModel: WorkoutPlanViewModel = hiltViewModel()
                val plans by planViewModel.workoutPlans.collectAsState(initial = emptyList())
                
                LaunchedEffect(activeProfile) {
                    activeProfile?.let { planViewModel.setProfileId(it.id) }
                }

                WorkoutPlanListScreen(
                    plans = plans,
                    onBackClick = { navController.popBackStack() },
                    onAddPlanClick = { navController.navigate(NavRoute.PlanEditor.createRoute(-1)) },
                    onStartPlanClick = { plan ->
                        workoutViewModel.startWorkoutMode(plan)
                        navController.navigate(NavRoute.Workout.route)
                    },
                    onEditPlanClick = { plan ->
                        navController.navigate(NavRoute.PlanEditor.createRoute(plan.id))
                    },
                    onDeletePlanClick = { plan -> planViewModel.deletePlan(plan) },
                    onGenerateWorkouts = { userProfileViewModel.generateWorkoutsForActiveProfile() }
                )
            }

            composable(
                route = NavRoute.PlanEditor.route,
                arguments = listOf(navArgument("planId") { type = NavType.IntType; defaultValue = -1 })
            ) { backStackEntry ->
                val planId = backStackEntry.arguments?.getInt("planId") ?: -1
                val planViewModel: WorkoutPlanViewModel = hiltViewModel()
                val planName by planViewModel.editingPlanName.collectAsState()
                val editingExercises by planViewModel.editingExercises.collectAsState()
                val availableExercises by workoutViewModel.exercises.collectAsState()

                LaunchedEffect(planId) {
                    planViewModel.initEditor(planId)
                }

                WorkoutPlanEditorScreen(
                    planName = planName,
                    exercises = editingExercises,
                    availableExercises = availableExercises,
                    isEditMode = planId != -1,
                    onBackClick = { navController.popBackStack() },
                    onSaveClick = { 
                        planViewModel.saveCurrentPlan { navController.popBackStack() } 
                    },
                    onNameChange = { planViewModel.updatePlanName(it) },
                    onAddExercise = { exercise, sets, value -> planViewModel.addExercise(exercise.id, sets, value) },
                    onRemoveExercise = { planViewModel.removeExercise(it) },
                    onUpdateExercise = { index, sets, value -> planViewModel.updateExercise(index, sets, value) },
                    onReorderExercises = { from, to -> planViewModel.reorderExercises(from, to) }
                )
            }

            composable(NavRoute.Statistics.route) {
                val statsViewModel: StatisticsViewModel = hiltViewModel()
                val userProfileStats by statsViewModel.userProfileStats.collectAsState()
                val workoutSessionStats by statsViewModel.workoutSessionStats.collectAsState()
                val exerciseStats by statsViewModel.exerciseStats.collectAsState()
                val individualStats by statsViewModel.individualExerciseStats.collectAsState()
                val workoutDays by statsViewModel.workoutDays.collectAsState()
                val streakData by statsViewModel.streakData.collectAsState()

                LaunchedEffect(activeProfile) {
                    activeProfile?.let { statsViewModel.loadStatistics(it.id) }
                }

                StatisticsScreen(
                    activeProfile = activeProfile,
                    userProfileStats = userProfileStats,
                    workoutSessionStats = workoutSessionStats,
                    exerciseStats = exerciseStats,
                    individualExerciseStats = individualStats,
                    workoutDays = workoutDays,
                    streakData = streakData,
                    backupStatus = "Ready", // Placeholder
                    isForceRestoreVisible = false, // Placeholder
                    onViewAchievements = { navController.navigate(NavRoute.Achievements.route) },
                    onCreateBackup = { /* TODO */ },
                    onRestoreBackup = { /* TODO */ },
                    onForceRestore = { /* TODO */ },
                    onCreateSampleBackup = { /* TODO */ }
                )
            }

            composable(NavRoute.Achievements.route) {
                val achViewModel: AchievementsViewModel = hiltViewModel()
                val achievements by achViewModel.achievements.collectAsState()
                val stats by achViewModel.achievementStats.collectAsState()
                val isLoading by achViewModel.isLoading.collectAsState()
                val error by achViewModel.error.collectAsState()

                LaunchedEffect(activeProfile) {
                    activeProfile?.let { achViewModel.loadAllAchievements(it.id) }
                }

                AchievementsScreen(
                    achievements = achievements,
                    stats = stats,
                    isLoading = isLoading,
                    error = error,
                    onBackClick = { navController.popBackStack() },
                    onCategorySelected = { /* TODO */ },
                    onAchievementClick = { /* TODO */ }
                )
            }

            composable(NavRoute.Photos.route) {
                val photosViewModel: PhotosViewModel = hiltViewModel()
                val photos by photosViewModel.photos.collectAsState()
                
                LaunchedEffect(Unit) {
                    photosViewModel.loadPhotos()
                }

                PhotosScreen(
                    photos = photos,
                    onAddPhoto = { photosViewModel.addPhoto(it) }
                )
            }

            composable(NavRoute.Settings.route) {
                SettingsScreen(
                    currentProfile = activeProfile,
                    onProfileChange = { userProfileViewModel.updateProfile(it) },
                    onCalibrateSensors = { navController.navigate(NavRoute.Calibration.route) },
                    onCreateProfile = { navController.navigate(NavRoute.UserProfile.route) },
                    onRefresh = { userProfileViewModel.loadUserProfiles() },
                    onEditProfile = { navController.navigate(NavRoute.UserProfile.route) },
                    onDeleteProfile = { /* TODO */ },
                    onManageProfiles = { navController.navigate(NavRoute.UserProfile.route) },
                    onRestartApp = { /* TODO */ },
                    onResetDatabase = { /* TODO */ },
                    onExportData = { /* TODO */ },
                    onClearData = { /* TODO */ },
                    onLanguageChange = onLanguageChange,
                    onRegenerateWorkouts = { userProfileViewModel.generateWorkoutsForActiveProfile() }
                )
            }

            composable(NavRoute.UserProfile.route) {
                val profiles by userProfileViewModel.userProfiles.collectAsState()
                val isLoading by userProfileViewModel.isLoading.collectAsState()

                UserProfileScreen(
                    profiles = profiles,
                    activeProfile = activeProfile,
                    isLoading = isLoading,
                    onBackClick = { navController.popBackStack() },
                    onProfileClick = { userProfileViewModel.switchToProfile(it.id) },
                    onAddProfileClick = { /* TODO: Show Dialog */ },
                    onEditProfileClick = { /* TODO: Show Dialog */ },
                    onDeleteProfileClick = { userProfileViewModel.deleteProfile(it) }
                )
            }

            composable(NavRoute.Calibration.route) {
                // We'll call the CalibrationScreen directly if we can
                // or just leave it for a moment.
                Text("Calibration Screen - Coming Soon in Pure Compose")
            }
        }
    }
}
