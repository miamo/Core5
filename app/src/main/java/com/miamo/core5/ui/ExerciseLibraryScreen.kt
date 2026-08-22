package com.miamo.core5.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.model.Exercise

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    exercises: List<Exercise>,
    onExerciseClick: (Exercise) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.nav_library),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.workout_primary)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorResource(id = R.color.surface_light)
                )
            )
        },
        containerColor = colorResource(id = R.color.surface_light)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(exercises) { exercise ->
                ExerciseItem(
                    exercise = exercise,
                    onClick = { onExerciseClick(exercise) }
                )
            }
        }
    }
}

@Composable
fun ExerciseItem(
    exercise: Exercise,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorResource(id = R.color.surface_light)),
                contentAlignment = Alignment.Center
            ) {
                ExerciseImage(exercise = exercise)
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorResource(id = R.color.text_primary)
                )
                Text(
                    text = if (exercise.type == "rep") 
                        stringResource(R.string.exercise_type_rep) 
                    else 
                        stringResource(R.string.exercise_type_timed),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorResource(id = R.color.text_secondary)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colorResource(id = R.color.workout_primary),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun ExerciseImage(exercise: Exercise) {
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
        "squats" -> R.drawable.squat_gif
        "plank" -> R.drawable.plank_gif
        else -> 0
    }

    if (gifResId != 0 && (exercise.name.lowercase().contains("push") || 
                          exercise.name.lowercase().contains("squat") || 
                          exercise.name.lowercase().contains("plank"))) {
        AndroidView(
            factory = { context ->
                ImageView(context).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
            },
            update = { imageView ->
                Glide.with(imageView.context)
                    .asGif()
                    .load(gifResId)
                    .placeholder(staticIcon)
                    .error(staticIcon)
                    .into(imageView)
            },
            modifier = Modifier.fillMaxSize().padding(8.dp)
        )
    } else {
        Image(
            painter = painterResource(id = staticIcon),
            contentDescription = null,
            modifier = Modifier.size(32.dp)
        )
    }
}
