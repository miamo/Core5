package com.miamo.core5.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.WorkoutSummary
import java.util.Locale

@Composable
fun WorkoutSummaryScreen(
    summary: WorkoutSummary,
    onDoneClick: () -> Unit
) {
    val context = LocalContext.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colorResource(id = R.color.surface_light)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = { com.miamo.core5.util.ShareUtils.shareWorkoutSummary(context, summary) }) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = stringResource(R.string.share),
                        tint = colorResource(id = R.color.workout_primary)
                    )
                }
            }

            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(100.dp),
                tint = colorResource(id = R.color.workout_success)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = stringResource(R.string.workout_summary_title),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                textAlign = TextAlign.Center
            )
            
            val localizedPlanNameRes = com.miamo.core5.util.LocalizationHelper.autoPlanNameRes(summary.planName)
            Text(
                text = if (localizedPlanNameRes != null) stringResource(localizedPlanNameRes) else summary.planName,
                style = MaterialTheme.typography.titleLarge,
                color = colorResource(id = R.color.workout_primary),
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Main Stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Timer,
                    label = stringResource(R.string.summary_duration),
                    value = String.format(Locale.US, "%02d:%02d", summary.totalDurationSeconds / 60, summary.totalDurationSeconds % 60)
                )
                SummaryStatCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.EmojiEvents,
                    label = stringResource(R.string.summary_xp),
                    value = "+${summary.totalPoints}"
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.details),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(summary.exerciseSummaries) { exercise ->
                    ExerciseSummaryRow(exercise)
                }
            }

            Button(
                onClick = onDoneClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Text(stringResource(R.string.done), fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun SummaryStatCard(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = colorResource(id = R.color.workout_accent))
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = colorResource(id = R.color.text_secondary))
            Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ExerciseSummaryRow(exercise: com.miamo.core5.model.ExerciseSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = exercise.exerciseName, fontWeight = FontWeight.Bold)
                Text(
                    text = stringResource(R.string.sets_format, exercise.setsCompleted),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(id = R.color.text_secondary)
                )
            }
            
            Text(
                text = if (exercise.exerciseType == "rep") stringResource(R.string.reps_format, exercise.totalReps ?: 0) else String.format(Locale.US, "%02d:%02d", (exercise.totalDuration ?: 0) / 60, (exercise.totalDuration ?: 0) % 60),
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.workout_primary)
            )
        }
    }
}
