package com.miamo.core5.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile
import com.miamo.core5.repository.StatisticsRepository.*
import com.miamo.core5.util.GamificationUtils
import com.miamo.core5.util.OverloadSuggestion
import com.miamo.core5.util.PersonalRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun StatisticsScreen(
    activeProfile: UserProfile?,
    userProfileStats: UserProfileStatistics?,
    workoutSessionStats: WorkoutSessionStatistics?,
    exerciseStats: ExerciseStatistics?,
    individualExerciseStats: List<IndividualExerciseStats>,
    workoutDays: List<String>,
    streakData: StreakData?,
    personalRecords: List<PersonalRecord> = emptyList(),
    overloadSuggestions: List<OverloadSuggestion> = emptyList(),
    backupStatus: String,
    isForceRestoreVisible: Boolean,
    onViewAchievements: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onForceRestore: () -> Unit,
    onCreateSampleBackup: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            HeaderSection()
        }

        if (activeProfile != null) {
            item {
                LevelProgressCard(totalPoints = activeProfile.totalPoints ?: 0)
            }
            item {
                WorkoutCalendarCard(workoutDays = workoutDays)
            }
            item {
                ActiveProfileIndicator(profile = activeProfile)
            }
        }

        item {
            BackupAndAchievementsCard(
                backupStatus = backupStatus,
                isForceRestoreVisible = isForceRestoreVisible,
                onViewAchievements = onViewAchievements,
                onCreateBackup = onCreateBackup,
                onRestoreBackup = onRestoreBackup,
                onForceRestore = onForceRestore,
                onCreateSampleBackup = onCreateSampleBackup
            )
        }

        if (activeProfile == null) {
            item {
                NoProfileStatsCard()
            }
        } else {
            if (userProfileStats != null) {
                item {
                    ProfileStatsCard(stats = userProfileStats)
                }
            }

            if (personalRecords.isNotEmpty()) {
                item {
                    PersonalRecordsCard(records = personalRecords)
                }
            }

            if (overloadSuggestions.isNotEmpty()) {
                item {
                    ProgressiveOverloadCard(suggestions = overloadSuggestions)
                }
            }

            if (individualExerciseStats.isNotEmpty()) {
                item {
                    ExerciseVolumeChartCard(stats = individualExerciseStats)
                }
            }

            if (workoutSessionStats != null) {
                item {
                    WorkoutSessionStatsCard(stats = workoutSessionStats)
                }
            }

            if (exerciseStats != null) {
                item {
                    ExerciseStatsCard(stats = exerciseStats)
                }
            }

            if (streakData != null) {
                item {
                    StreakStatsCard(stats = streakData)
                }
            }

            items(individualExerciseStats) { exerciseStat ->
                IndividualExerciseCard(stat = exerciseStat)
            }
        }
    }
}

@Composable
fun HeaderSection() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Workout Statistiken",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.workout_primary)
        )
        Text(
            text = "Dein Trainingsfortschritt auf einen Blick",
            style = MaterialTheme.typography.bodyMedium,
            color = colorResource(id = R.color.text_secondary),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
fun ActiveProfileIndicator(profile: UserProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.surface_light)),
        border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = colorResource(id = R.color.workout_primary),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "Aktuelles Profil",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.workout_primary)
                )
                Text(
                    text = profile.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.text_primary)
                )
            }
        }
    }
}

@Composable
fun BackupAndAchievementsCard(
    backupStatus: String,
    isForceRestoreVisible: Boolean,
    onViewAchievements: () -> Unit,
    onCreateBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onForceRestore: () -> Unit,
    onCreateSampleBackup: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Button(
                onClick = onViewAchievements,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
            ) {
                Icon(Icons.Default.Star, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Achievements ansehen", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Datensicherung",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.workout_primary),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCreateBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                ) {
                    Text("Backup", fontSize = 12.sp)
                }
                Button(
                    onClick = onCreateSampleBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_secondary))
                ) {
                    Text("Sample", fontSize = 12.sp)
                }
                Button(
                    onClick = onRestoreBackup,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_accent))
                ) {
                    Text("Restore", fontSize = 12.sp)
                }
            }

            Text(
                text = backupStatus,
                style = MaterialTheme.typography.bodySmall,
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                textAlign = TextAlign.Center
            )

            if (isForceRestoreVisible) {
                Button(
                    onClick = onForceRestore,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_warning))
                ) {
                    Text("Force Restore (After Reinstall)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ProfileStatsCard(stats: UserProfileStatistics) {
    StatsCard(
        title = "Profil Statistiken",
        items = listOf(
            "Gesamt Workouts: ${stats.totalWorkouts}",
            "Aktuelle Streak: ${stats.currentStreak}",
            "Längste Streak: ${stats.longestStreak}",
            "Gesamt Trainingszeit: ${formatDuration(stats.totalWorkoutTime, true)}"
        )
    )
}

@Composable
fun WorkoutSessionStatsCard(stats: WorkoutSessionStatistics) {
    StatsCard(
        title = "Workout Sessions",
        items = listOf(
            "Gesamt Sessions: ${stats.totalSessions}",
            "Gesamt Dauer: ${formatDuration(stats.totalDuration, false)}",
            "Durchschn. Dauer: ${formatDuration(stats.averageDuration, false)}",
            "Sessions pro Tag: ${String.format(Locale.getDefault(), "%.1f", stats.sessionsPerDay)}",
            "Aktivster Tag: ${stats.mostActiveDay}"
        )
    )
}

@Composable
fun ExerciseStatsCard(stats: ExerciseStatistics) {
    StatsCard(
        title = "Übungsstatistiken",
        items = listOf(
            "Gesamt Übungen: ${stats.totalExercises}",
            "Gesamt Sätze: ${stats.totalSets}",
            "Gesamt Reps: ${stats.totalReps}",
            "Meist genutzt: ${stats.mostUsedExercise}",
            "Avg Sätze/Session: ${String.format(Locale.getDefault(), "%.1f", stats.averageSetsPerSession)}"
        )
    )
}

@Composable
fun StreakStatsCard(stats: StreakData) {
    StatsCard(
        title = "Streak Informationen",
        items = listOf(
            "Aktuelle Streak: ${stats.currentStreak}",
            "Längste Streak: ${stats.longestStreak}",
            "Wöchentliche Workouts: ${stats.weeklyWorkouts}",
            "On Fire: ${if (stats.isOnFire) "🔥" else "❄️"}"
        )
    )
}

@Composable
fun IndividualExerciseCard(stat: IndividualExerciseStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = colorResource(id = R.color.workout_primary),
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.exerciseName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_primary)
                    )
                    Text(
                        text = if (stat.exerciseType.lowercase() == "timed") "Zeitbasierte Übung" else "Wiederholungsbasierte Übung",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorResource(id = R.color.workout_accent)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    StatRow(label = "Sessions", value = "${stat.totalSessions}", color = colorResource(id = R.color.workout_primary))
                    if (stat.exerciseType.lowercase() == "timed") {
                        StatRow(label = "Gesamtzeit", value = formatDuration(stat.totalDuration, false), color = colorResource(id = R.color.workout_accent))
                    } else {
                        StatRow(label = "Gesamt Reps", value = "${stat.totalReps}", color = colorResource(id = R.color.workout_accent))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    if (stat.exerciseType.lowercase() == "timed") {
                        StatRow(label = "Avg Zeit", value = formatDuration(stat.averageDuration.toLong(), false), color = colorResource(id = R.color.text_secondary))
                    } else {
                        StatRow(label = "Durchschn. Reps", value = String.format(Locale.getDefault(), "%.1f", stat.averageReps), color = colorResource(id = R.color.text_secondary))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (stat.personalBest > 0) {
                    val prUnit = if (stat.exerciseType.lowercase() == "timed") "${stat.personalBest}s" else "${stat.personalBest}"
                    "Fortschritt (Ø vs. PR $prUnit)"
                } else {
                    "Fortschritt"
                },
                style = MaterialTheme.typography.bodySmall,
                color = colorResource(id = R.color.text_secondary)
            )
            LinearProgressIndicator(
                progress = { stat.progressRatio },
                modifier = Modifier.fillMaxWidth().height(8.dp).padding(top = 8.dp),
                color = colorResource(id = R.color.workout_primary),
                trackColor = colorResource(id = R.color.surface_light)
            )

            if (stat.lastWorkoutDate > 0) {
                val date = SimpleDateFormat("dd. MMM yyyy", Locale.getDefault()).format(Date(stat.lastWorkoutDate))
                Text(
                    text = "Letztes Training: $date",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(id = R.color.text_secondary),
                    modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
fun PersonalRecordsCard(records: List<PersonalRecord>) {
    val dateFormat = remember { SimpleDateFormat("dd. MMM yyyy", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = colorResource(id = R.color.workout_secondary),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.stats_personal_records),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.text_primary)
                )
            }
            records.forEachIndexed { index, pr ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pr.exerciseName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = colorResource(id = R.color.text_primary)
                        )
                        Text(
                            text = dateFormat.format(Date(pr.achievedAt)),
                            style = MaterialTheme.typography.bodySmall,
                            color = colorResource(id = R.color.text_secondary)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorResource(id = R.color.surface_light)
                    ) {
                        Text(
                            text = if (pr.isTimed) {
                                stringResource(R.string.stats_pr_duration, pr.bestValue)
                            } else {
                                stringResource(R.string.stats_pr_reps, pr.bestValue)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorResource(id = R.color.workout_primary),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressiveOverloadCard(suggestions: List<OverloadSuggestion>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                    contentDescription = null,
                    tint = colorResource(id = R.color.workout_accent),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.stats_progressive_overload),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.text_primary)
                )
            }
            suggestions.forEachIndexed { index, suggestion ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = suggestion.exerciseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorResource(id = R.color.text_primary)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (suggestion.isTimed) {
                            stringResource(
                                R.string.stats_overload_time_suggestion,
                                suggestion.suggestedTarget,
                                suggestion.increment,
                                suggestion.recentAverage
                            )
                        } else {
                            stringResource(
                                R.string.stats_overload_reps_suggestion,
                                suggestion.suggestedTarget,
                                suggestion.increment,
                                suggestion.recentAverage
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(id = R.color.workout_accent),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun StatRow(label: String, value: String, color: Color) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = color,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
fun ExerciseVolumeChartCard(stats: List<IndividualExerciseStats>) {
    val chartData = stats.take(5).associate { 
        it.exerciseName to (if (it.exerciseType == "timed") (it.totalDuration / 60).toInt() else it.totalReps)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Übungsvolumen",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "Reps / Min (Top 5 Übungen)",
                style = MaterialTheme.typography.bodySmall,
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            BarChart(
                data = chartData,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun StatsCard(title: String, items: List<String>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            items.forEach { item ->
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorResource(id = R.color.text_secondary),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
fun LevelProgressCard(totalPoints: Int) {
    val levelInfo = GamificationUtils.calculateLevelInfo(totalPoints)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.white)),
        border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary).copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Level ${levelInfo.currentLevel}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_primary)
                    )
                    Text(
                        text = levelInfo.rank,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorResource(id = R.color.workout_primary),
                        fontWeight = FontWeight.Medium
                    )
                }
                
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .background(colorResource(id = R.color.surface_light), CircleShape)
                        .border(1.dp, colorResource(id = R.color.workout_primary), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = colorResource(id = R.color.workout_primary),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            LinearProgressIndicator(
                progress = { levelInfo.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(CircleShape),
                color = colorResource(id = R.color.workout_primary),
                trackColor = colorResource(id = R.color.surface_light),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${levelInfo.currentLevelXP} / ${levelInfo.nextLevelXP} XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorResource(id = R.color.text_secondary)
                )
                Text(
                    text = "Gesamt: $totalPoints XP",
                    style = MaterialTheme.typography.labelLarge,
                    color = colorResource(id = R.color.text_secondary)
                )
            }
        }
    }
}

@Composable
fun WorkoutCalendarCard(workoutDays: List<String>) {
    val calendar = Calendar.getInstance()
    val currentMonth = calendar.get(Calendar.MONTH)
    val currentYear = calendar.get(Calendar.YEAR)
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    
    // Set to first day of month to find starting day of week
    calendar.set(Calendar.DAY_OF_MONTH, 1)
    val firstDayOfWeek = (calendar.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Align to Monday (0=Mon, 6=Sun)
    
    val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Trainingskalender",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = monthName,
                style = MaterialTheme.typography.bodyMedium,
                color = colorResource(id = R.color.workout_primary),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // Days of week header
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "D", "M", "D", "F", "S", "S").forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.text_secondary)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar grid
            for (row in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    for (col in 0 until 7) {
                        val dayIndex = row * 7 + col - firstDayOfWeek + 1
                        val isCurrentMonthDay = dayIndex in 1..daysInMonth
                        
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCurrentMonthDay) {
                                val dateStr = String.format(Locale.US, "%04d-%02d-%02d", currentYear, currentMonth + 1, dayIndex)
                                val hasWorkout = workoutDays.contains(dateStr)
                                
                                if (hasWorkout) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(colorResource(id = R.color.workout_primary), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dayIndex.toString(),
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Text(
                                        text = dayIndex.toString(),
                                        color = colorResource(id = R.color.text_primary),
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
                if (row * 7 - firstDayOfWeek + 7 >= daysInMonth) break
            }
        }
    }
}

@Composable
fun NoProfileStatsCard() {
    StatsCard(
        title = "Kein Profil gefunden",
        items = listOf(
            "Bitte erstelle ein Benutzerprofil, um deine Workout-Statistiken zu sehen.",
            "Gehe zum Profil-Tab, um dein erstes Profil zu erstellen."
        )
    )
}

fun formatDuration(timeValue: Long, isMilliseconds: Boolean): String {
    val seconds = if (isMilliseconds) timeValue / 1000 else timeValue
    val minutes = seconds / 60
    val hours = minutes / 60
    
    return when {
        hours > 0 -> "${hours}h ${minutes % 60}m"
        minutes > 0 -> "${minutes}m ${seconds % 60}s"
        else -> "${seconds}s"
    }
}
