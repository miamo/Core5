package com.miamo.core5.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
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
import com.miamo.core5.ml.MLExerciseDetector
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.WorkoutLevel

@Composable
fun MainAppScaffold(
    isDarkTheme: Boolean,
    currentLanguage: String,
    onDarkThemeChange: (Boolean) -> Unit,
    onLanguageChange: (String) -> Unit,
    onRequestHealthPermissions: ((Boolean) -> Unit) -> Unit,
    onRequestAudioPermission: ((Boolean) -> Unit) -> Unit,
    onRequestNotificationPermission: ((Boolean) -> Unit) -> Unit,
    onRestartApp: () -> Unit,
    onResetDatabase: () -> Unit,
    onExportData: () -> Unit,
    onClearData: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val userProfileViewModel: UserProfileViewModel = hiltViewModel()
    val workoutViewModel: WorkoutViewModel = hiltViewModel()

    val activeProfile by userProfileViewModel.activeProfile.collectAsState()
    val isInitialLoadComplete by userProfileViewModel.isInitialLoadComplete.collectAsState()

    // Always keep WorkoutViewModel synced with active profile ID and Audio-Coach setting
    LaunchedEffect(activeProfile?.id, activeProfile?.audioCoach) {
        activeProfile?.let { profile ->
            workoutViewModel.setProfileId(profile.id)
            workoutViewModel.setAudioCoachEnabled(profile.audioCoach)
        }
    }

    if (!isInitialLoadComplete) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = colorResource(id = R.color.workout_primary))
        }
        return
    }

    val startRoute = remember {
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
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(NavRoute.Onboarding.route) {
                OnboardingScreen(
                    onFinished = { name, age, weight, height, level ->
                        userProfileViewModel.createProfile(
                            name = name,
                            age = age,
                            weight = weight,
                            height = height,
                            workoutLevel = level,
                            makeActive = true
                        )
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
                    onLogClick = {
                        activeProfile?.let { profile ->
                            workoutViewModel.logCurrentWorkout(profile.id, "Manual log")
                        }
                    },
                    onToggleWorkoutMode = {
                        if (workoutViewModel.isWorkoutMode.value) workoutViewModel.endWorkoutMode()
                        else workoutViewModel.startWorkoutMode()
                    },
                    onMyPlansClick = { navController.navigate(NavRoute.PlanList.route) },
                    onNextExerciseClick = { workoutViewModel.nextExercise() },
                    onSkipRegeneration = { workoutViewModel.skipRegeneration() },
                    onAdjustRegeneration = { workoutViewModel.adjustRegenerationTime(it) }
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
                val personalRecords by statsViewModel.personalRecords.collectAsState()
                val overloadSuggestions by statsViewModel.overloadSuggestions.collectAsState()
                val backupStatus by statsViewModel.backupStatus.collectAsState()
                val isForceRestoreVisible by statsViewModel.isForceRestoreVisible.collectAsState()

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
                    personalRecords = personalRecords,
                    overloadSuggestions = overloadSuggestions,
                    backupStatus = backupStatus,
                    isForceRestoreVisible = isForceRestoreVisible,
                    onViewAchievements = { navController.navigate(NavRoute.Achievements.route) },
                    onCreateBackup = { statsViewModel.createBackup() },
                    onRestoreBackup = {
                        statsViewModel.restoreBackup(activeProfile?.id) {
                            userProfileViewModel.loadUserProfiles()
                            userProfileViewModel.loadActiveProfile()
                        }
                    },
                    onForceRestore = {
                        statsViewModel.forceRestore(activeProfile?.id) {
                            userProfileViewModel.loadUserProfiles()
                            userProfileViewModel.loadActiveProfile()
                        }
                    },
                    onCreateSampleBackup = { statsViewModel.createSampleBackup() }
                )
            }

            composable(NavRoute.Achievements.route) {
                val achViewModel: AchievementsViewModel = hiltViewModel()
                val achievements by achViewModel.achievements.collectAsState()
                val stats by achViewModel.achievementStats.collectAsState()
                val isLoading by achViewModel.isLoading.collectAsState()
                val error by achViewModel.error.collectAsState()
                var selectedAchievement by remember { mutableStateOf<Achievement?>(null) }

                LaunchedEffect(activeProfile) {
                    activeProfile?.let { achViewModel.loadAllAchievements(it.id) }
                }

                AchievementsScreen(
                    achievements = achievements,
                    stats = stats,
                    isLoading = isLoading,
                    error = error,
                    onBackClick = { navController.popBackStack() },
                    onCategorySelected = { category ->
                        val profileId = activeProfile?.id ?: return@AchievementsScreen
                        if (category == null) {
                            achViewModel.loadAllAchievements(profileId)
                        } else {
                            achViewModel.loadAchievementsByCategory(profileId, category)
                        }
                    },
                    onAchievementClick = { achievement ->
                        selectedAchievement = achievement
                    }
                )

                selectedAchievement?.let { ach ->
                    AlertDialog(
                        onDismissRequest = { selectedAchievement = null },
                        title = { Text(ach.name, fontWeight = FontWeight.Bold) },
                        text = {
                            Column {
                                Text(ach.description)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.achievement_dialog_progress, ach.progress, ach.targetValue, ach.unit),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = stringResource(R.string.achievement_dialog_reward, ach.points),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = if (ach.isCompleted) stringResource(R.string.achievement_status_unlocked) else stringResource(R.string.achievement_status_locked),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (ach.isCompleted) {
                                        colorResource(id = R.color.workout_success)
                                    } else {
                                        colorResource(id = R.color.text_secondary)
                                    }
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { selectedAchievement = null }) {
                                Text(stringResource(android.R.string.ok))
                            }
                        }
                    )
                }
            }

            composable(NavRoute.Photos.route) {
                val photosViewModel: PhotosViewModel = hiltViewModel()
                val photos by photosViewModel.photos.collectAsState()

                LaunchedEffect(activeProfile?.id) {
                    photosViewModel.loadPhotos(activeProfile?.id)
                }

                PhotosScreen(
                    photos = photos,
                    profileId = activeProfile?.id ?: 0L,
                    onAddPhoto = { photosViewModel.addPhoto(it) },
                    onUpdatePhoto = { photosViewModel.updatePhoto(it) },
                    onDeletePhoto = { photosViewModel.deletePhoto(it) }
                )
            }

            composable(NavRoute.Settings.route) {
                var showDeleteProfileConfirm by remember { mutableStateOf(false) }
                var showResetDbConfirm by remember { mutableStateOf(false) }
                var showClearDataConfirm by remember { mutableStateOf(false) }

                SettingsScreen(
                    currentProfile = activeProfile,
                    isDarkTheme = isDarkTheme,
                    currentLanguage = currentLanguage,
                    onDarkThemeChange = onDarkThemeChange,
                    onHealthSyncToggle = { enabled ->
                        val profile = activeProfile ?: return@SettingsScreen
                        if (enabled) {
                            onRequestHealthPermissions { granted ->
                                userProfileViewModel.updateProfile(profile.copy(healthSyncEnabled = granted))
                            }
                        } else {
                            userProfileViewModel.updateProfile(profile.copy(healthSyncEnabled = false))
                        }
                    },
                    onVoiceCommandsToggle = { enabled ->
                        val profile = activeProfile ?: return@SettingsScreen
                        if (enabled) {
                            onRequestAudioPermission { granted ->
                                userProfileViewModel.updateProfile(profile.copy(voiceCommands = granted))
                            }
                        } else {
                            userProfileViewModel.updateProfile(profile.copy(voiceCommands = false))
                        }
                    },
                    onWorkoutReminderToggle = { enabled ->
                        val profile = activeProfile ?: return@SettingsScreen
                        if (enabled) {
                            onRequestNotificationPermission { granted ->
                                userProfileViewModel.updateProfile(profile.copy(workoutReminderEnabled = granted))
                            }
                        } else {
                            userProfileViewModel.updateProfile(profile.copy(workoutReminderEnabled = false))
                        }
                    },
                    onProfileChange = { userProfileViewModel.updateProfile(it) },
                    onCalibrateSensors = { navController.navigate(NavRoute.Calibration.route) },
                    onCreateProfile = { navController.navigate(NavRoute.UserProfile.route) },
                    onRefresh = {
                        userProfileViewModel.loadUserProfiles()
                        userProfileViewModel.loadActiveProfile()
                    },
                    onEditProfile = { navController.navigate(NavRoute.UserProfile.route) },
                    onDeleteProfile = { showDeleteProfileConfirm = true },
                    onManageProfiles = { navController.navigate(NavRoute.UserProfile.route) },
                    onRestartApp = onRestartApp,
                    onResetDatabase = { showResetDbConfirm = true },
                    onExportData = onExportData,
                    onClearData = { showClearDataConfirm = true },
                    onLanguageChange = onLanguageChange,
                    onRegenerateWorkouts = { userProfileViewModel.generateWorkoutsForActiveProfile() }
                )

                if (showDeleteProfileConfirm && activeProfile != null) {
                    AlertDialog(
                        onDismissRequest = { showDeleteProfileConfirm = false },
                        title = { Text(stringResource(R.string.dialog_delete_profile_title)) },
                        text = { Text(stringResource(R.string.dialog_delete_profile_message, activeProfile?.name ?: "")) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    activeProfile?.let { userProfileViewModel.deleteProfile(it) }
                                    showDeleteProfileConfirm = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.delete))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDeleteProfileConfirm = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }

                if (showResetDbConfirm) {
                    AlertDialog(
                        onDismissRequest = { showResetDbConfirm = false },
                        title = { Text(stringResource(R.string.dialog_reset_db_title)) },
                        text = { Text(stringResource(R.string.dialog_reset_db_message)) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showResetDbConfirm = false
                                    onResetDatabase()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.reset))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetDbConfirm = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }

                if (showClearDataConfirm) {
                    AlertDialog(
                        onDismissRequest = { showClearDataConfirm = false },
                        title = { Text(stringResource(R.string.dialog_clear_data_title)) },
                        text = { Text(stringResource(R.string.dialog_clear_data_message)) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showClearDataConfirm = false
                                    onClearData()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.dialog_clear_data_confirm))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showClearDataConfirm = false }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }

            composable(NavRoute.UserProfile.route) {
                val profiles by userProfileViewModel.userProfiles.collectAsState()
                val isLoading by userProfileViewModel.isLoading.collectAsState()
                var showAddDialog by remember { mutableStateOf(false) }
                var editingProfile by remember { mutableStateOf<UserProfile?>(null) }
                var deletingProfile by remember { mutableStateOf<UserProfile?>(null) }

                UserProfileScreen(
                    profiles = profiles,
                    activeProfile = activeProfile,
                    isLoading = isLoading,
                    onBackClick = { navController.popBackStack() },
                    onProfileClick = { userProfileViewModel.switchToProfile(it.id) },
                    onAddProfileClick = { showAddDialog = true },
                    onEditProfileClick = { profile -> editingProfile = profile },
                    onDeleteProfileClick = { profile -> deletingProfile = profile }
                )

                if (showAddDialog) {
                    ProfileDialog(
                        profile = null,
                        workoutLevels = WorkoutLevel.entries,
                        onDismiss = { showAddDialog = false },
                        onConfirm = { name, age, weight, height, level ->
                            userProfileViewModel.createProfile(name, age, weight, height, level)
                            showAddDialog = false
                        }
                    )
                }

                editingProfile?.let { profile ->
                    ProfileDialog(
                        profile = profile,
                        workoutLevels = WorkoutLevel.entries,
                        onDismiss = { editingProfile = null },
                        onConfirm = { name, age, weight, height, level ->
                            userProfileViewModel.updateProfile(
                                profile.copy(
                                    name = name.trim().ifBlank { profile.name },
                                    age = age,
                                    weight = weight,
                                    height = height,
                                    workoutLevel = level,
                                    lastUpdated = System.currentTimeMillis()
                                )
                            )
                            editingProfile = null
                        }
                    )
                }

                deletingProfile?.let { profile ->
                    AlertDialog(
                        onDismissRequest = { deletingProfile = null },
                        title = { Text(stringResource(R.string.dialog_delete_profile_title)) },
                        text = { Text(stringResource(R.string.dialog_delete_profile_message, profile.name)) },
                        confirmButton = {
                            Button(
                                onClick = {
                                    userProfileViewModel.deleteProfile(profile)
                                    deletingProfile = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                            ) {
                                Text(stringResource(R.string.delete))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { deletingProfile = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }

            composable(NavRoute.Calibration.route) {
                val context = LocalContext.current
                val prefs = remember { context.getSharedPreferences("calibration_prefs", Context.MODE_PRIVATE) }
                var selectedExercise by remember { mutableStateOf(MLExerciseDetector.ExerciseType.SQUAT) }
                var sensitivity by remember(selectedExercise) {
                    mutableFloatStateOf(prefs.getFloat("${selectedExercise.name}_sensitivity", 0.5f))
                }
                var threshold by remember(selectedExercise) {
                    mutableFloatStateOf(prefs.getFloat("${selectedExercise.name}_threshold", 0.7f))
                }
                var isCalibrating by remember { mutableStateOf(false) }
                var detectedReps by remember { mutableIntStateOf(0) }
                var statusResId by remember { mutableIntStateOf(R.string.calibration_status_ready) }
                var statusArg by remember { mutableStateOf<Any?>(null) }

                val statusText = statusArg?.let { stringResource(statusResId, it) }
                    ?: stringResource(statusResId)

                val calibrationCounter = remember {
                    AutomaticExerciseCounter(
                        context = context,
                        onRepDetected = {
                            detectedReps += 1
                            statusResId = R.string.calibration_status_rep_detected
                            statusArg = detectedReps
                        },
                        onError = { err ->
                            statusResId = R.string.calibration_status_error
                            statusArg = err
                            isCalibrating = false
                        }
                    )
                }

                DisposableEffect(Unit) {
                    onDispose {
                        calibrationCounter.stop()
                    }
                }

                CalibrationScreen(
                    currentExercise = selectedExercise,
                    sensitivity = sensitivity,
                    threshold = threshold,
                    isCalibrating = isCalibrating,
                    statusText = statusText,
                    statusColor = if (isCalibrating) {
                        colorResource(id = R.color.workout_primary)
                    } else {
                        colorResource(id = R.color.text_secondary)
                    },
                    onBackClick = {
                        calibrationCounter.stop()
                        navController.popBackStack()
                    },
                    onExerciseSelected = { exerciseType ->
                        if (isCalibrating) {
                            calibrationCounter.stop()
                            isCalibrating = false
                        }
                        selectedExercise = exerciseType
                        detectedReps = 0
                        statusResId = R.string.calibration_status_exercise_selected
                        statusArg = exerciseType.name
                    },
                    onSensitivityChange = { newValue ->
                        sensitivity = newValue
                        prefs.edit { putFloat("${selectedExercise.name}_sensitivity", newValue) }
                        if (isCalibrating) {
                            calibrationCounter.updateSettings(newValue, threshold, selectedExercise)
                        }
                    },
                    onThresholdChange = { newValue ->
                        threshold = newValue
                        prefs.edit { putFloat("${selectedExercise.name}_threshold", newValue) }
                        if (isCalibrating) {
                            calibrationCounter.updateSettings(sensitivity, newValue, selectedExercise)
                        }
                    },
                    onCalibrateClick = {
                        if (isCalibrating) {
                            calibrationCounter.stop()
                            isCalibrating = false
                            prefs.edit {
                                putFloat("${selectedExercise.name}_sensitivity", sensitivity)
                                putFloat("${selectedExercise.name}_threshold", threshold)
                            }
                            statusResId = R.string.calibration_status_saved
                            statusArg = detectedReps
                        } else {
                            detectedReps = 0
                            calibrationCounter.updateSettings(sensitivity, threshold, selectedExercise)
                            calibrationCounter.start()
                            isCalibrating = true
                            statusResId = R.string.calibration_status_running
                            statusArg = null
                        }
                    },
                    onResetClick = {
                        calibrationCounter.stop()
                        isCalibrating = false
                        detectedReps = 0
                        sensitivity = 0.5f
                        threshold = 0.7f
                        prefs.edit {
                            remove("${selectedExercise.name}_sensitivity")
                            remove("${selectedExercise.name}_threshold")
                        }
                        statusResId = R.string.calibration_status_reset
                        statusArg = null
                    }
                )
            }
        }
    }
}
