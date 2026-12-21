package com.miamo.core5.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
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
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.achievements_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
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
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorResource(id = R.color.surface_light)
                )
            )
        },
        containerColor = colorResource(id = R.color.surface_light)
    ) { paddingValues ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colorResource(id = R.color.workout_primary))
            }
        } else if (error != null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(text = error, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    AchievementStatsCard(stats = stats)
                }

                item {
                    Column {
                        Text(
                            text = stringResource(R.string.achievements_filter),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        CategoryFilters(
                            selectedCategory = selectedCategory,
                            onCategorySelected = {
                                selectedCategory = it
                                onCategorySelected(it)
                            }
                        )
                    }
                }

                if (achievements.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.achievements_empty_category),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorResource(id = R.color.text_secondary)
                            )
                        }
                    }
                } else {
                    items(achievements, key = { it.id }) { achievement ->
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
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(80.dp)) {
                val progress = if (stats.totalAchievements > 0) {
                    stats.completedAchievements.toFloat() / stats.totalAchievements
                } else 0f
                
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    color = colorResource(id = R.color.workout_primary),
                    strokeWidth = 8.dp,
                    trackColor = colorResource(id = R.color.surface_medium),
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                Text(
                    text = "${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = colorResource(id = R.color.workout_primary)
                )
            }

            Spacer(modifier = Modifier.width(24.dp))

            Column {
                Text(
                    text = "${stats.totalPoints}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = colorResource(id = R.color.text_primary)
                )
                Text(
                    text = stringResource(R.string.achievements_total_points),
                    style = MaterialTheme.typography.labelMedium,
                    color = colorResource(id = R.color.text_secondary)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = stringResource(R.string.achievements_completed_count, stats.completedAchievements, stats.totalAchievements),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(id = R.color.text_secondary)
                )
            }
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
                label = { Text(stringResource(R.string.achievements_filter_all)) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorResource(id = R.color.workout_primary),
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedCategory == null,
                    borderColor = colorResource(id = R.color.surface_medium)
                )
            )
        }
        items(AchievementCategory.entries.toTypedArray()) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(stringResource(getCategoryDisplayNameRes(category))) },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = colorResource(id = R.color.workout_primary),
                    selectedLabelColor = Color.White
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedCategory == category,
                    borderColor = colorResource(id = R.color.surface_medium)
                )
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
    val categoryColor = colorResource(id = getCategoryColor(achievement.category))
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (achievement.isCompleted) 4.dp else 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.isCompleted) MaterialTheme.colorScheme.surface else colorResource(id = R.color.surface_medium).copy(alpha = 0.5f)
        ),
        border = if (!achievement.isCompleted) BorderStroke(1.dp, colorResource(id = R.color.surface_medium)) else null
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Category color stripe
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(IntrinsicSize.Max)
                    .fillMaxHeight()
                    .background(if (achievement.isCompleted) categoryColor else categoryColor.copy(alpha = 0.3f))
            )

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Category Icon
                    Surface(
                        color = categoryColor.copy(alpha = if (achievement.isCompleted) 0.1f else 0.05f),
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = getCategoryIcon(achievement.category),
                            contentDescription = null,
                            tint = categoryColor,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    val localizedNameRes = com.miamo.core5.util.LocalizationHelper.achievementNameRes(achievement.name)
                    val localizedDescRes = com.miamo.core5.util.LocalizationHelper.achievementDescriptionRes(achievement.name)
                    val displayName = if (localizedNameRes != null) stringResource(localizedNameRes) else achievement.name
                    val displayDesc = if (localizedDescRes != null) stringResource(localizedDescRes) else achievement.description

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (achievement.isCompleted) colorResource(id = R.color.text_primary) else colorResource(id = R.color.text_secondary)
                        )
                        Text(
                            text = displayDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorResource(id = R.color.text_tertiary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    
                    if (achievement.isCompleted) {
                        IconButton(onClick = { com.miamo.core5.util.ShareUtils.shareAchievement(context, achievement) }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.share),
                                tint = colorResource(id = R.color.workout_primary),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Badge(
                            text = stringResource(com.miamo.core5.util.LocalizationHelper.achievementLevelRes(achievement.level)),
                            containerColor = colorResource(id = getLevelColor(achievement.level))
                        )
                        Text(
                            text = stringResource(R.string.achievements_points_short, achievement.points),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = categoryColor
                        )
                    }

                    val progressPercent = if (achievement.targetValue > 0) {
                        (achievement.progress.toFloat() / achievement.targetValue * 100).toInt()
                    } else 0
                    
                    Text(
                        text = if (achievement.isCompleted) stringResource(R.string.achievements_completed_label) else stringResource(R.string.achievements_progress_percent, progressPercent),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (achievement.isCompleted) Color(0xFF4CAF50) else colorResource(id = R.color.text_tertiary)
                    )
                }

                if (!achievement.isCompleted) {
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val progress = if (achievement.targetValue > 0) {
                        achievement.progress.toFloat() / achievement.targetValue
                    } else 0f

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = categoryColor,
                        trackColor = colorResource(id = R.color.surface_medium),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val unitRes = com.miamo.core5.util.LocalizationHelper.achievementUnitRes(achievement.unit)
                    val displayUnit = if (unitRes != null) stringResource(unitRes) else achievement.unit
                    Text(
                        text = "${achievement.progress} / ${achievement.targetValue} $displayUnit",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorResource(id = R.color.text_tertiary),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
fun Badge(text: String, containerColor: Color) {
    Surface(
        color = containerColor.copy(alpha = 0.15f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, containerColor.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = containerColor
        )
    }
}

private fun getCategoryIcon(category: AchievementCategory): ImageVector {
    return when (category) {
        AchievementCategory.MILESTONE -> Icons.Default.Flag
        AchievementCategory.STREAK -> Icons.Default.Whatshot
        AchievementCategory.CHALLENGE -> Icons.Default.EmojiEvents
        AchievementCategory.LEVEL -> Icons.AutoMirrored.Filled.TrendingUp
        AchievementCategory.SOCIAL -> Icons.Default.Groups
    }
}

private fun getCategoryDisplayNameRes(category: AchievementCategory): Int {
    return when (category) {
        AchievementCategory.MILESTONE -> R.string.achievement_category_milestone
        AchievementCategory.STREAK -> R.string.achievement_category_streak
        AchievementCategory.CHALLENGE -> R.string.achievement_category_challenge
        AchievementCategory.LEVEL -> R.string.achievement_category_level
        AchievementCategory.SOCIAL -> R.string.achievement_category_social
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
