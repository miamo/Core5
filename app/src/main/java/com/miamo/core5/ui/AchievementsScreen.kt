package com.miamo.core5.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.miamo.core5.R
import com.miamo.core5.model.Achievement
import com.miamo.core5.model.AchievementCategory
import com.miamo.core5.model.AchievementLevel
import com.miamo.core5.service.AchievementStats
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    achievements: List<Achievement>,
    stats: AchievementStats,
    isLoading: Boolean,
    error: String?,
    onBackClick: () -> Unit,
    onCategorySelected: (AchievementCategory?) -> Unit,
    onAchievementClick: (Achievement) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<AchievementCategory?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Achievements",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorResource(id = R.color.workout_primary)
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp)
        ) {
            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (error != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    item {
                        AchievementStatsCard(stats = stats)
                    }

                    item {
                        Text(
                            text = "Kategorien",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        CategoryFilters(
                            selectedCategory = selectedCategory,
                            onCategorySelected = {
                                selectedCategory = it
                                onCategorySelected(it)
                            }
                        )
                    }

                    item {
                        Text(
                            text = "Achievements",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            softWrap = false,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    items(achievements) { achievement ->
                        AchievementItem(
                            achievement = achievement,
                            onClick = { onAchievementClick(achievement) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementStatsCard(stats: AchievementStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.surface))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Fortschritt",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Gesamtpunkte:", color = colorResource(id = R.color.secondary_text))
                Text(
                    text = "${stats.totalPoints} Punkte",
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.primary_text)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Abgeschlossen:",
                    color = colorResource(id = R.color.secondary_text),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${stats.completedAchievements}",
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.primary_text)
                )
                Text(
                    text = " / ${stats.totalAchievements}",
                    color = colorResource(id = R.color.secondary_text)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val progress = if (stats.totalAchievements > 0) {
                stats.completedAchievements.toFloat() / stats.totalAchievements
            } else 0f

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = colorResource(id = R.color.progress_indicator),
                trackColor = colorResource(id = R.color.progress_track),
            )
        }
    }
}

@Composable
fun CategoryFilters(
    selectedCategory: AchievementCategory?,
    onCategorySelected: (AchievementCategory?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text("Alle") }
            )
        }
        items(AchievementCategory.values()) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(getCategoryDisplayName(category)) }
            )
        }
    }
}

@Composable
fun AchievementItem(
    achievement: Achievement,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = colorResource(id = R.color.surface))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = achievement.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = achievement.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorResource(id = R.color.secondary_text)
                    )
                }
                
                if (achievement.isCompleted) {
                    IconButton(onClick = { com.miamo.core5.util.ShareUtils.shareAchievement(context, achievement) }) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Teilen",
                            tint = colorResource(id = R.color.workout_primary),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Completed",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Badge(
                    text = getCategoryShortName(achievement.category),
                    containerColor = colorResource(id = getCategoryColor(achievement.category))
                )
                Badge(
                    text = achievement.level.displayName,
                    containerColor = colorResource(id = getLevelColor(achievement.level))
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "+${achievement.points}",
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.primary_text)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            val progress = if (achievement.targetValue > 0) {
                achievement.progress.toFloat() / achievement.targetValue
            } else 0f

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = if (achievement.isCompleted) Color(0xFF4CAF50) else colorResource(id = R.color.progress_indicator),
                trackColor = colorResource(id = R.color.progress_track),
            )

            Text(
                text = "${achievement.progress}/${achievement.targetValue} ${achievement.unit}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

@Composable
fun Badge(text: String, containerColor: Color) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}

private fun getCategoryDisplayName(category: AchievementCategory): String {
    return when (category) {
        AchievementCategory.MILESTONE -> "Meilensteine"
        AchievementCategory.STREAK -> "Streaks"
        AchievementCategory.CHALLENGE -> "Herausforderungen"
        AchievementCategory.LEVEL -> "Level"
        AchievementCategory.SOCIAL -> "Sozial"
    }
}

private fun getCategoryShortName(category: AchievementCategory): String {
    return when (category) {
        AchievementCategory.MILESTONE -> "MS"
        AchievementCategory.STREAK -> "ST"
        AchievementCategory.CHALLENGE -> "CH"
        AchievementCategory.LEVEL -> "LV"
        AchievementCategory.SOCIAL -> "SO"
    }
}

private fun getCategoryColor(category: AchievementCategory): Int {
    return when (category) {
        AchievementCategory.MILESTONE -> R.color.achievement_milestone
        AchievementCategory.STREAK -> R.color.achievement_streak
        AchievementCategory.CHALLENGE -> R.color.achievement_challenge
        AchievementCategory.LEVEL -> R.color.achievement_level
        AchievementCategory.SOCIAL -> R.color.achievement_social
    }
}

private fun getLevelColor(level: AchievementLevel): Int {
    return when (level) {
        AchievementLevel.BRONZE -> R.color.achievement_bronze
        AchievementLevel.SILVER -> R.color.achievement_silver
        AchievementLevel.GOLD -> R.color.achievement_gold
        AchievementLevel.PLATINUM -> R.color.achievement_platinum
        AchievementLevel.DIAMOND -> R.color.achievement_diamond
    }
}
