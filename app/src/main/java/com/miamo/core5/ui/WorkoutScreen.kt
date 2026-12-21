package com.miamo.core5.ui

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutPlan
import java.util.*

import android.os.Build
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import android.Manifest
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.miamo.core5.ml.MLExerciseDetector
import com.miamo.core5.service.VoiceCommandManager
import com.miamo.core5.util.ExerciseLocalizer
import com.miamo.core5.util.PermissionManager

@Composable
fun WorkoutScreen(
    exercises: List<Exercise>,
    selectedExercise: Exercise?,
    currentRepCount: Int,
    timerSeconds: Int,
    isTimerRunning: Boolean,
    isWorkoutMode: Boolean,
    workoutProgress: Float,
    currentRound: Int,
    currentSet: Int,
    totalSets: Int,
    targetValue: Int,
    currentPlan: WorkoutPlan?,
    currentExerciseIndex: Int,
    isCountdownActive: Boolean,
    countdownSeconds: Int,
    isRegenerationActive: Boolean,
    regenerationSeconds: Int,
    isAutomaticCountingEnabled: Boolean,
    isVoiceCommandsEnabled: Boolean,
    onExerciseSelected: (Exercise) -> Unit,
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onIncrementClick: () -> Unit,
    onDecrementClick: () -> Unit,
    onLogClick: () -> Unit,
    onToggleWorkoutMode: () -> Unit,
    onMyPlansClick: () -> Unit,
    onNextExerciseClick: () -> Unit,
    onSkipRegeneration: () -> Unit,
    onAdjustRegeneration: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current
    var showPreview by remember { mutableStateOf(false) }

    val shouldKeepScreenOn = isTimerRunning || isWorkoutMode || isCountdownActive || isRegenerationActive
    DisposableEffect(view, shouldKeepScreenOn) {
        view.keepScreenOn = shouldKeepScreenOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    val currentOnStartClick by rememberUpdatedState(onStartClick)
    val currentOnPauseClick by rememberUpdatedState(onPauseClick)
    val currentOnIncrementClick by rememberUpdatedState(onIncrementClick)
    val currentOnNextExerciseClick by rememberUpdatedState(onNextExerciseClick)

    // Sound and Voice Logic
    var isVoiceListening by remember { mutableStateOf(false) }
    val voiceManager = remember(isVoiceCommandsEnabled) { 
        if (isVoiceCommandsEnabled) {
            VoiceCommandManager(context).apply {
                initialize()
                onVoiceCommand = { _, action ->
                    when (action) {
                        "start_workout", "start_timer" -> currentOnStartClick()
                        "pause_workout", "pause_timer" -> currentOnPauseClick()
                        "count_rep" -> currentOnIncrementClick()
                        "next_exercise" -> currentOnNextExerciseClick()
                    }
                }
            }
        } else {
            isVoiceListening = false
            null
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager?.let {
                it.startListening()
                isVoiceListening = it.isListening()
            }
        } else {
            isVoiceListening = false
        }
    }

    DisposableEffect(voiceManager) {
        onDispose {
            voiceManager?.cleanup()
            isVoiceListening = false
        }
    }

    // Automatic Counting
    val autoCounter = remember(isAutomaticCountingEnabled) {
        if (isAutomaticCountingEnabled) {
            AutomaticExerciseCounter(context, { currentOnIncrementClick() }, { })
        } else null
    }

    LaunchedEffect(isAutomaticCountingEnabled, selectedExercise, autoCounter) {
        val exerciseType = when (selectedExercise?.name?.lowercase()) {
            "squats" -> MLExerciseDetector.ExerciseType.SQUAT
            "push-ups", "push ups" -> MLExerciseDetector.ExerciseType.PUSHUP
            "pull-ups", "pull ups" -> MLExerciseDetector.ExerciseType.PULLUP
            else -> null
        }
        if (isAutomaticCountingEnabled && exerciseType != null && autoCounter != null) {
            val prefs = context.getSharedPreferences("calibration_prefs", android.content.Context.MODE_PRIVATE)
            val sensitivity = prefs.getFloat("${exerciseType.name}_sensitivity", 0.5f)
            val threshold = prefs.getFloat("${exerciseType.name}_threshold", 0.7f)
            autoCounter.updateSettings(sensitivity, threshold, exerciseType)
            autoCounter.start()
        } else {
            autoCounter?.stop()
        }
    }

    DisposableEffect(autoCounter) {
        onDispose { autoCounter?.stop() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colorResource(id = R.color.surface_light)),
            contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp, start = 24.dp, end = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item {
                WorkoutHeader()
            }

            item {
                ExerciseSelectionCard(
                    exercises = exercises,
                    selectedExercise = selectedExercise,
                    onExerciseSelected = onExerciseSelected,
                    isEnabled = !isWorkoutMode,
                    onPreviewClick = { showPreview = true }
                )
            }

            item {
                TimerCounterCard(
                    selectedExercise = selectedExercise,
                    currentRepCount = currentRepCount,
                    timerSeconds = timerSeconds,
                    targetValue = targetValue,
                    isAutomaticCountingEnabled = isAutomaticCountingEnabled,
                    onIncrementClick = onIncrementClick,
                    onDecrementClick = onDecrementClick,
                    onCounterTouch = {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        onIncrementClick()
                    }
                )
            }

            if (isWorkoutMode) {
                item {
                    WorkoutProgressCard(
                        workoutProgress = workoutProgress,
                        currentRound = currentRound,
                        currentSet = currentSet,
                        totalSets = totalSets,
                        currentPlan = currentPlan,
                        currentExerciseIndex = currentExerciseIndex,
                        totalExercises = exercises.size
                    )
                }
            }

            if (selectedExercise?.type == "rep") {
                item {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", timerSeconds / 60, timerSeconds % 60),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.workout_secondary),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                ControlButtonsCard(
                    isTimerRunning = isTimerRunning,
                    isWorkoutMode = isWorkoutMode,
                    selectedExercise = selectedExercise,
                    isVoiceCommandsEnabled = isVoiceCommandsEnabled,
                    isVoiceListening = isVoiceListening,
                    onStartClick = onStartClick,
                    onPauseClick = onPauseClick,
                    onResetClick = onResetClick,
                    onToggleVoiceCommands = {
                        voiceManager?.let { manager ->
                            if (manager.isListening()) {
                                manager.stopListening()
                                isVoiceListening = manager.isListening()
                            } else if (PermissionManager.hasRecordAudioPermission(context)) {
                                manager.startListening()
                                isVoiceListening = manager.isListening()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    onNextExerciseClick = onNextExerciseClick
                )
            }

            item {
                WorkoutModeControlsCard(
                    isWorkoutMode = isWorkoutMode,
                    onToggleWorkoutMode = onToggleWorkoutMode,
                    onMyPlansClick = onMyPlansClick
                )
            }

            item {
                Button(
                    onClick = onLogClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary)),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                ) {
                    Text(stringResource(R.string.log_workout), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Overlays
        if (isCountdownActive) {
            CountdownOverlay(
                seconds = countdownSeconds,
                exerciseName = selectedExercise?.name ?: ""
            )
        }

        if (isRegenerationActive) {
            RegenerationOverlay(
                seconds = regenerationSeconds,
                onSkipClick = onSkipRegeneration,
                onAdjustSeconds = onAdjustRegeneration
            )
        }

        if (showPreview && selectedExercise != null) {
            ExercisePreviewDialog(
                exercise = selectedExercise,
                onDismiss = { showPreview = false }
            )
        }
    }
}

@Composable
fun WorkoutHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.nav_workout),
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.workout_primary)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSelectionCard(
    exercises: List<Exercise>,
    selectedExercise: Exercise?,
    onExerciseSelected: (Exercise) -> Unit,
    isEnabled: Boolean,
    onPreviewClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_exercise),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                textAlign = TextAlign.Start
            )

            ExposedDropdownMenuBox(
                expanded = expanded && isEnabled,
                onExpandedChange = { if (isEnabled) expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedExercise?.name ?: stringResource(R.string.content_choose_exercise),
                    onValueChange = {},
                    readOnly = true,
                    enabled = isEnabled,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colorResource(id = R.color.workout_primary),
                        unfocusedBorderColor = colorResource(id = R.color.workout_primary),
                        disabledBorderColor = colorResource(id = R.color.surface_medium),
                        focusedLabelColor = colorResource(id = R.color.workout_primary)
                    )
                )

                ExposedDropdownMenu(
                    expanded = expanded && isEnabled,
                    onDismissRequest = { expanded = false }
                ) {
                    exercises.forEach { exercise ->
                        DropdownMenuItem(
                            text = { Text(exercise.name) },
                            onClick = {
                                onExerciseSelected(exercise)
                                expanded = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorResource(id = R.color.surface_light))
                    .clickable(onClick = onPreviewClick)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val pictogramRes = when (selectedExercise?.name?.lowercase()) {
                        "pull-ups" -> R.drawable.ic_pullup
                        "push-ups" -> R.drawable.ic_pushup
                        "squats" -> R.drawable.ic_squat
                        "dead bug", "dead bugs" -> R.drawable.ic_deadbug
                        "plank" -> R.drawable.ic_plank
                        else -> R.drawable.ic_exercise_placeholder
                    }
                    Icon(
                        painter = painterResource(id = pictogramRes),
                        contentDescription = null,
                        modifier = Modifier.size(60.dp),
                        tint = colorResource(id = R.color.workout_primary)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = selectedExercise?.name ?: stringResource(R.string.exercise_name),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_primary)
                    )
                }
            }
        }
    }
}

@Composable
fun TimerCounterCard(
    selectedExercise: Exercise?,
    currentRepCount: Int,
    timerSeconds: Int,
    targetValue: Int,
    isAutomaticCountingEnabled: Boolean,
    onIncrementClick: () -> Unit,
    onDecrementClick: () -> Unit,
    onCounterTouch: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .shadow(
                            elevation = if (isPressed) 4.dp else 12.dp,
                            shape = CircleShape,
                            clip = false
                        )
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(4.dp, colorResource(id = R.color.workout_primary), CircleShape)
                        .pointerInput(selectedExercise) {
                            if (selectedExercise?.type == "rep") {
                                detectTapGestures(
                                    onPress = {
                                        isPressed = true
                                        try {
                                            awaitRelease()
                                        } finally {
                                            isPressed = false
                                            onCounterTouch()
                                        }
                                    }
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val displayText = if (selectedExercise?.type == "timed") {
                    String.format(Locale.US, "%02d:%02d", timerSeconds / 60, timerSeconds % 60)
                } else {
                    currentRepCount.toString()
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = displayText,
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.workout_primary),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.alpha(if (isPressed) 0.7f else 1.0f)
                    )
                    
                    if (targetValue > 0) {
                        val targetText = if (selectedExercise?.type == "timed") {
                            stringResource(
                                R.string.workout_target_time,
                                String.format(Locale.US, "%02d:%02d", targetValue / 60, targetValue % 60)
                            )
                        } else {
                            stringResource(R.string.workout_target_reps, targetValue)
                        }
                        Text(
                            text = targetText,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = colorResource(id = R.color.text_secondary),
                            textAlign = TextAlign.Center
                        )
                    }
                }
                }
            }

            if (selectedExercise?.type == "rep") {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDecrementClick,
                        modifier = Modifier
                            .size(48.dp)
                            .background(colorResource(id = R.color.workout_primary), CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Minus", tint = Color.White)
                    }
                    IconButton(
                        onClick = onIncrementClick,
                        modifier = Modifier
                            .size(48.dp)
                            .background(colorResource(id = R.color.workout_primary), CircleShape)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Plus", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
                
                val exerciseName = selectedExercise.name.lowercase()
                val supportsAutomatic = exerciseName in listOf("squats", "push-ups", "pull-ups")
                
                if (supportsAutomatic && isAutomaticCountingEnabled) {
                    TouchIndicator(text = stringResource(R.string.pocket_counting_active))
                } else if (exerciseName in listOf("push-ups", "squats", "pull-ups")) {
                    val resId = when (exerciseName) {
                        "push-ups" -> R.string.tap_circle_count_push_ups
                        "squats" -> R.string.tap_circle_count_squats
                        "pull-ups" -> R.string.tap_circle_count_pull_ups
                        else -> R.string.tap_circle_count_push_ups
                    }
                    TouchIndicator(text = stringResource(resId))
                }
            }
        }
    }
}

@Composable
fun TouchIndicator(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colorResource(id = R.color.workout_primary).copy(alpha = 0.1f))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            color = colorResource(id = R.color.workout_primary),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun WorkoutProgressCard(
    workoutProgress: Float,
    currentRound: Int,
    currentSet: Int,
    totalSets: Int,
    currentPlan: WorkoutPlan?,
    currentExerciseIndex: Int,
    totalExercises: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = currentPlan?.name ?: stringResource(R.string.round_progress_format, currentRound, 3),
                style = MaterialTheme.typography.bodyMedium,
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(bottom = 4.dp)
            )

            if (currentPlan != null) {
                Text(
                    text = stringResource(R.string.current_set_label, currentSet, totalSets),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.workout_accent),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Text(
                text = stringResource(R.string.round_exercise_progress, currentRound, currentExerciseIndex + 1, totalExercises),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.workout_primary),
                modifier = Modifier.padding(bottom = 16.dp)
            )

            LinearProgressIndicator(
                progress = { workoutProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = colorResource(id = R.color.workout_primary),
                trackColor = colorResource(id = R.color.surface_medium)
            )
        }
    }
}

@Composable
fun ControlButtonsCard(
    isTimerRunning: Boolean,
    isWorkoutMode: Boolean,
    selectedExercise: Exercise?,
    isVoiceCommandsEnabled: Boolean,
    isVoiceListening: Boolean,
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResetClick: () -> Unit,
    onToggleVoiceCommands: () -> Unit,
    onNextExerciseClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.workout_controls),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier.padding(bottom = 20.dp)
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = onStartClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
                ) {
                    Text(stringResource(R.string.start), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp),
                    shape = RoundedCornerShape(28.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
                ) {
                    Text(if (isTimerRunning) "Pause" else "Resume", color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedButton(
                onClick = onResetClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Text(stringResource(R.string.reset), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
            }

            val isDeadBug = selectedExercise?.name?.lowercase() in listOf("dead bug", "dead bugs")
            if (isDeadBug && isVoiceCommandsEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onToggleVoiceCommands,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                ) {
                    Text(
                        text = if (isVoiceListening) stringResource(R.string.deactivate_voice_commands) else stringResource(R.string.activate_voice_commands),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (isWorkoutMode) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onNextExerciseClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.next_exercise), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun WorkoutModeControlsCard(
    isWorkoutMode: Boolean,
    onToggleWorkoutMode: () -> Unit,
    onMyPlansClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.workout_modes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier.padding(bottom = 20.dp)
            )

            OutlinedButton(
                onClick = onMyPlansClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(28.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = colorResource(id = R.color.workout_primary))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.my_workout_plans), color = colorResource(id = R.color.workout_primary), fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onToggleWorkoutMode,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Text(
                    text = if (isWorkoutMode) stringResource(R.string.end_workout) else stringResource(R.string.start_full_workout),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun CountdownOverlay(seconds: Int, exerciseName: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.get_ready_for_exercise, exerciseName),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )
            Text(
                text = seconds.toString(),
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.workout_primary),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun RegenerationOverlay(
    seconds: Int,
    onSkipClick: () -> Unit,
    onAdjustSeconds: (Int) -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.8f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.regeneration_time_short),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 32.dp)
            )
            Text(
                text = String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60),
                fontSize = 80.sp,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.workout_success),
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.rest_prepare_next_round),
                style = MaterialTheme.typography.titleMedium,
                color = colorResource(id = R.color.text_secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 24.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(
                    onClick = { onAdjustSeconds(-15) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("-15s", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onAdjustSeconds(15) },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Text("+15s", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onSkipClick,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary)),
                modifier = Modifier.height(56.dp).widthIn(min = 150.dp)
            ) {
                Text(stringResource(R.string.skip_rest), fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ExercisePreviewDialog(
    exercise: Exercise,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val localizedDescription = ExerciseLocalizer.getLocalizedDescription(context, exercise.name)
    val localizedTips = ExerciseLocalizer.getLocalizedTips(context, exercise.name)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = exercise.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colorResource(id = R.color.surface_light)),
                    contentAlignment = Alignment.Center
                ) {
                    DetailExerciseImage(exercise = exercise)
                }

                Text(
                    text = localizedDescription,
                    style = MaterialTheme.typography.bodyMedium
                )

                if (localizedTips.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.form_tips),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    localizedTips.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

