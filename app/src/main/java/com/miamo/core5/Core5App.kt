package com.miamo.core5

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.miamo.core5.model.Exercise
import com.miamo.core5.repository.ExerciseRepository
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator
import com.bumptech.glide.load.engine.cache.LruResourceCache
import javax.inject.Inject

@HiltAndroidApp
class Core5App : Application() {
    
    @Inject
    lateinit var exerciseRepository: ExerciseRepository
    
    override fun onCreate() {
        super.onCreate()
        
        // Configure Glide with modern memory management to reduce ashmem warnings
        Glide.init(this, GlideBuilder().apply {
            val memoryCacheSize = MemorySizeCalculator.Builder(this@Core5App).build().memoryCacheSize.toLong()
            setMemoryCache(LruResourceCache(memoryCacheSize))
        })
        
        seedDatabase()
    }
    
    private fun seedDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            // Check if exercises already exist
            val existingExercises = exerciseRepository.getAllExercises()
            if (existingExercises.isNotEmpty()) {
                // Exercises already exist, don't re-seed
                return@launch
            }
            
            // Only seed if no exercises exist
            val exercises = listOf(
                Exercise(
                    name = "Handstand",
                    type = "timed",
                    description = "The handstand is an advanced exercise that trains shoulder strength and balance. It requires strong core muscles, good balance, and body control. In this exercise, you stand on your hands with extended arms and legs while keeping your body in a straight line. This exercise should be learned progressively.",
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
                ),
                Exercise(
                    name = "Pull-ups",
                    type = "rep",
                    description = "Pull-ups are an excellent back and bicep exercise that builds upper body strength. They primarily train the latissimus muscles, trapezius, and biceps. In this exercise, you hang from a bar and pull your body up in a controlled manner until your chin is above the bar.",
                    gifResName = "pullup_gif",
                    tips = listOf(
                        "Hang with arms fully extended",
                        "Pull your chin above the bar",
                        "Lower yourself with control",
                        "Engage your core throughout the exercise"
                    ),
                    mistakes = listOf(
                        "Using momentum to swing up",
                        "Not going through full range of motion",
                        "Rushing the negative portion",
                        "Not engaging the back muscles"
                    )
                ),
                Exercise(
                    name = "Push-ups",
                    type = "rep",
                    description = "Push-ups are a classic upper body exercise that targets chest, shoulders, and triceps. They strengthen the entire upper body and improve stability. In this exercise, you support yourself on your hands and toes and lower your body in a controlled manner before pushing back up.",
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
                    name = "Squats",
                    type = "rep",
                    description = "Squats are a fundamental lower body exercise that targets quadriceps, glutes, and core muscles. They improve leg strength, stability, and mobility. In this exercise, you stand with feet shoulder-width apart and lower your hips in a controlled manner as if sitting back into a chair.",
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
                    description = "The plank is an isometric core exercise that builds stability and endurance. It trains the deep abdominal muscles, lower back, and shoulders. In this exercise, you hold your body in a straight line, supported on your forearms and toes, while actively engaging your core muscles.",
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
                )
            )
            
            exercises.forEach { exercise ->
                exerciseRepository.insertExercise(exercise)
            }
        }
    }
}
