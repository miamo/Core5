package com.miamo.core5

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.miamo.core5.model.Exercise
import com.miamo.core5.repository.ExerciseRepository
import javax.inject.Inject

@HiltAndroidApp
class Core5App : Application() {
    
    @Inject
    lateinit var exerciseRepository: ExerciseRepository
    
    override fun onCreate() {
        super.onCreate()
        seedDatabase()
    }
    
    private fun seedDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            val existingExercises = exerciseRepository.getAllExercises()
            if (existingExercises.isEmpty()) {
                val exercises = listOf(
                    Exercise(
                        name = "Push-ups",
                        type = "rep",
                        description = "A classic upper body exercise that targets chest, shoulders, and triceps.",
                        gifResName = "pushup_gif",
                        tips = listOf(
                            "Keep your body in a straight line from head to heels",
                            "Lower your chest to the ground",
                            "Push back up to the starting position",
                            "Breathe steadily throughout the movement"
                        ),
                        mistakes = listOf(
                            "Sagging hips or raised buttocks",
                            "Not going low enough",
                            "Rushing through the movement",
                            "Flaring elbows too wide"
                        )
                    ),
                    Exercise(
                        name = "Pull-ups",
                        type = "rep",
                        description = "An excellent back and bicep exercise that builds upper body strength.",
                        gifResName = "pullup_gif",
                        tips = listOf(
                            "Hang with arms fully extended",
                            "Pull your chin above the bar",
                            "Lower yourself with control",
                            "Engage your core throughout"
                        ),
                        mistakes = listOf(
                            "Using momentum to swing up",
                            "Not going through full range of motion",
                            "Rushing the negative portion",
                            "Not engaging the back muscles"
                        )
                    ),
                    Exercise(
                        name = "Squats",
                        type = "rep",
                        description = "A fundamental lower body exercise that targets quads, glutes, and core.",
                        gifResName = "squat_gif",
                        tips = listOf(
                            "Stand with feet shoulder-width apart",
                            "Lower your hips back and down",
                            "Keep your chest up and core engaged",
                            "Push through your heels to stand"
                        ),
                        mistakes = listOf(
                            "Knees caving inward",
                            "Not going deep enough",
                            "Rounding the back",
                            "Lifting heels off the ground"
                        )
                    ),
                    Exercise(
                        name = "Plank",
                        type = "timed",
                        description = "An isometric core exercise that builds stability and endurance.",
                        gifResName = "plank_gif",
                        tips = listOf(
                            "Hold your body in a straight line",
                            "Engage your core muscles",
                            "Keep your neck neutral",
                            "Breathe steadily"
                        ),
                        mistakes = listOf(
                            "Sagging hips",
                            "Raising the buttocks",
                            "Holding breath",
                            "Looking up or down"
                        )
                    ),
                    Exercise(
                        name = "Handstand",
                        type = "timed",
                        description = "An advanced exercise that builds shoulder strength and balance.",
                        gifResName = "handstand_gif",
                        tips = listOf(
                            "Practice against a wall first",
                            "Keep your body straight and tight",
                            "Point your toes",
                            "Focus on a spot on the ground"
                        ),
                        mistakes = listOf(
                            "Bent arms or legs",
                            "Arching the back",
                            "Not engaging core muscles",
                            "Rushing the progression"
                        )
                    )
                )
                
                exercises.forEach { exercise ->
                    exerciseRepository.insertExercise(exercise)
                }
            }
        }
    }
}
