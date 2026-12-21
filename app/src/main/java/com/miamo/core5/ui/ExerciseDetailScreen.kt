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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.util.ExerciseLocalizer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailScreen(
    exerciseId: Int,
    exercises: List<Exercise>,
    onBackClick: () -> Unit,
    onStartWorkoutClick: (Exercise) -> Unit
) {
    val context = LocalContext.current
    val exercise = exercises.find { it.id == exerciseId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = exercise?.name ?: stringResource(R.string.exercise_details)) },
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
        },
        bottomBar = {
            if (exercise != null) {
                BottomAppBar(
                    containerColor = Color.Transparent,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Button(
                        onClick = { onStartWorkoutClick(exercise) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
                    ) {
                        Text(stringResource(R.string.start_workout), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { paddingValues ->
        if (exercise == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Exercise Media
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DetailExerciseImage(exercise = exercise)
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Exercise Info
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.text_primary)
                )
                Text(
                    text = if (exercise.type == "rep") 
                        stringResource(R.string.exercise_type_rep) 
                    else 
                        stringResource(R.string.exercise_type_timed),
                    style = MaterialTheme.typography.titleMedium,
                    color = colorResource(id = R.color.workout_accent)
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Description
                val localizedDescription = ExerciseLocalizer.getLocalizedDescription(context, exercise.name)
                InfoSection(title = stringResource(R.string.exercise_description), content = localizedDescription)

                // Tips
                val localizedTips = ExerciseLocalizer.getLocalizedTips(context, exercise.name)
                if (localizedTips.isNotEmpty()) {
                    ListSection(title = stringResource(R.string.form_tips), items = localizedTips, icon = "💡")
                }

                // Mistakes
                val localizedMistakes = ExerciseLocalizer.getLocalizedMistakes(context, exercise.name)
                if (localizedMistakes.isNotEmpty()) {
                    ListSection(title = stringResource(R.string.common_mistakes), items = localizedMistakes, icon = "⚠️")
                }

                // Benchmarks
                val ageBenchmarks = ExerciseLocalizer.getAgeBenchmarks(context, exercise.name)
                if (ageBenchmarks.isNotEmpty()) {
                    ListSection(title = stringResource(R.string.age_benchmarks), items = ageBenchmarks, icon = "📊")
                }
                
                Spacer(modifier = Modifier.height(100.dp)) // Extra space for bottom bar
            }
        }
    }
}

@Composable
fun InfoSection(title: String, content: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.text_primary),
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = content,
            style = MaterialTheme.typography.bodyLarge,
            color = colorResource(id = R.color.text_secondary),
            lineHeight = 24.sp
        )
    }
}

@Composable
fun ListSection(title: String, items: List<String>, icon: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = colorResource(id = R.color.text_primary),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        items.forEach { item ->
            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                Text(text = icon, modifier = Modifier.padding(end = 12.dp))
                Text(
                    text = item,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorResource(id = R.color.text_secondary)
                )
            }
        }
    }
}

@Composable
fun DetailExerciseImage(exercise: Exercise) {
    val staticIcon = when (exercise.name.lowercase()) {
        "push-ups", "push ups" -> R.drawable.ic_pushup
        "pull-ups", "pull ups" -> R.drawable.ic_pullup
        "squats" -> R.drawable.ic_squat
        "plank" -> R.drawable.ic_plank
        "dead bug", "dead bugs" -> R.drawable.ic_deadbug
        else -> R.drawable.ic_exercise_placeholder
    }

    val gifResId = when (exercise.name.lowercase()) {
        "push-ups", "push ups" -> R.drawable.pushup_gif
        "pull-ups", "pull ups" -> R.drawable.pullup_gif
        "squats" -> R.drawable.squat_gif
        "plank" -> R.drawable.plank_gif
        "dead bug", "dead bugs" -> R.drawable.deadbug_gif
        else -> 0
    }

    if (gifResId != 0) {
        AsyncImage(
            model = gifResId,
            contentDescription = exercise.name,
            placeholder = painterResource(id = staticIcon),
            error = painterResource(id = staticIcon),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Icon(
            painter = painterResource(id = staticIcon),
            contentDescription = null,
            modifier = Modifier.size(120.dp),
            tint = colorResource(id = R.color.workout_primary)
        )
    }
}
