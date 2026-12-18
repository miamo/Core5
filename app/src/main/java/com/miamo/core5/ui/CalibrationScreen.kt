package com.miamo.core5.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.ml.MLExerciseDetector
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationScreen(
    currentExercise: MLExerciseDetector.ExerciseType,
    sensitivity: Float,
    threshold: Float,
    isCalibrating: Boolean,
    statusText: String,
    statusColor: Color,
    onBackClick: () -> Unit,
    onExerciseSelected: (MLExerciseDetector.ExerciseType) -> Unit,
    onSensitivityChange: (Float) -> Unit,
    onThresholdChange: (Float) -> Unit,
    onCalibrateClick: () -> Unit,
    onResetClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.exercise_calibration), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = colorResource(id = R.color.surface_light)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_exercise_to_calibrate),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
            )

            // Exercise Selection Grid-like Layout
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseToggleButton(
                        text = stringResource(R.string.squats_radio),
                        isSelected = currentExercise == MLExerciseDetector.ExerciseType.SQUAT,
                        onClick = { onExerciseSelected(MLExerciseDetector.ExerciseType.SQUAT) },
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseToggleButton(
                        text = stringResource(R.string.push_ups_radio),
                        isSelected = currentExercise == MLExerciseDetector.ExerciseType.PUSHUP,
                        onClick = { onExerciseSelected(MLExerciseDetector.ExerciseType.PUSHUP) },
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseToggleButton(
                        text = stringResource(R.string.pull_ups_radio),
                        isSelected = currentExercise == MLExerciseDetector.ExerciseType.PULLUP,
                        onClick = { onExerciseSelected(MLExerciseDetector.ExerciseType.PULLUP) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExerciseToggleButton(
                        text = "Dead Bug",
                        isSelected = currentExercise == MLExerciseDetector.ExerciseType.DEADBUG,
                        onClick = { onExerciseSelected(MLExerciseDetector.ExerciseType.DEADBUG) },
                        modifier = Modifier.weight(1f)
                    )
                    ExerciseToggleButton(
                        text = "Plank",
                        isSelected = currentExercise == MLExerciseDetector.ExerciseType.PLANK,
                        onClick = { onExerciseSelected(MLExerciseDetector.ExerciseType.PLANK) },
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.weight(1f)) // Placeholder for symmetry
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            CalibrationSlider(
                title = stringResource(R.string.detection_sensitivity),
                description = stringResource(R.string.sensitivity_description),
                value = sensitivity,
                onValueChange = onSensitivityChange,
                valueLabel = stringResource(R.string.sensitivity_format, sensitivity)
            )

            Spacer(modifier = Modifier.height(24.dp))

            CalibrationSlider(
                title = stringResource(R.string.confidence_threshold),
                description = stringResource(R.string.threshold_description),
                value = threshold,
                onValueChange = onThresholdChange,
                valueLabel = stringResource(R.string.threshold_format, threshold)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = statusColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp).heightIn(min = 48.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onCalibrateClick,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCalibrating) colorResource(id = R.color.workout_error) else colorResource(id = R.color.workout_primary)
                    )
                ) {
                    Text(
                        text = if (isCalibrating) stringResource(R.string.stop_calibration) else stringResource(R.string.calibrate),
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onResetClick,
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
                ) {
                    Text(
                        text = stringResource(R.string.reset),
                        color = colorResource(id = R.color.workout_primary),
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            CalibrationTipsCard()
        }
    }
}

@Composable
fun ExerciseToggleButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) colorResource(id = R.color.workout_primary) else Color.Transparent,
            contentColor = if (isSelected) Color.White else colorResource(id = R.color.text_primary)
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) colorResource(id = R.color.workout_primary) else colorResource(id = R.color.surface_medium)
        )
    ) {
        Text(text = text, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
fun CalibrationSlider(
    title: String,
    description: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueLabel: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(text = description, style = MaterialTheme.typography.bodySmall, color = colorResource(id = R.color.text_secondary))
        
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.padding(vertical = 8.dp),
            colors = SliderDefaults.colors(
                thumbColor = colorResource(id = R.color.workout_primary),
                activeTrackColor = colorResource(id = R.color.workout_primary)
            )
        )
        
        Text(
            text = valueLabel,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun CalibrationTipsCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.calibration_tips),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.calibration_tips_content),
                style = MaterialTheme.typography.bodySmall,
                color = colorResource(id = R.color.text_secondary)
            )
        }
    }
}
