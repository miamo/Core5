package com.miamo.core5.repository

import com.miamo.core5.model.Exercise
import com.miamo.core5.model.ExerciseDao

class ExerciseRepository(private val exerciseDao: ExerciseDao) {
    suspend fun getAllExercises(): List<Exercise> = exerciseDao.getAll()
    suspend fun getExerciseByName(name: String): Exercise? = exerciseDao.getExerciseByName(name)
    suspend fun insertExercise(exercise: Exercise) = exerciseDao.insert(exercise)
    
    suspend fun ensureDefaultExercises() {
        // Migration & Cleanup: Ensure Dead Bug replaces Handstand and orders are correct
        val handstand = exerciseDao.getExerciseByName("Handstand")
        if (handstand != null) {
            exerciseDao.delete(handstand)
        }
        
        val defaults = listOf(
            Exercise(
                name = "Squats", 
                type = "rep", 
                description = "Squats are a fundamental lower body exercise that targets quadriceps, glutes, and core muscles. They improve leg strength, stability, and mobility. In this exercise, you stand with feet shoulder-width apart and lower your hips in a controlled manner as if sitting back into a chair.", 
                gifResName = "squat_gif", 
                displayOrder = 1,
                tips = listOf("Stand with feet shoulder-width apart", "Lower your hips back and down", "Keep your chest up and core engaged", "Push through your heels to stand"),
                mistakes = listOf("Knees caving inward", "Not going deep enough", "Rounding the back", "Lifting heels off the ground")
            ),
            Exercise(
                name = "Pull-ups", 
                type = "rep", 
                description = "Pull-ups are an excellent back and bicep exercise that builds upper body strength. They primarily train the latissimus dorsi muscles, trapezius, and biceps. In this exercise, you hang from a bar and pull your body up in a controlled manner until your chin is above the bar.", 
                gifResName = "pullup_gif", 
                displayOrder = 2,
                tips = listOf("Hang with arms fully extended", "Pull your chin above the bar", "Lower yourself with control", "Engage your core throughout the exercise"),
                mistakes = listOf("Using momentum to swing up", "Not going through full range of motion", "Rushing the negative portion", "Not engaging the back muscles")
            ),
            Exercise(
                name = "Push-ups", 
                type = "rep", 
                description = "Push-ups are a classic upper body exercise that targets chest, shoulders, and triceps. They strengthen the entire upper body and improve stability. In this exercise, you support yourself on your hands and toes and lower your body in a controlled manner before pushing back up.", 
                gifResName = "pushup_gif", 
                displayOrder = 3,
                tips = listOf("Keep your body in a straight line from head to heels", "Lower your chest to the ground", "Push back up to the starting position", "Breathe steadily throughout the movement"),
                mistakes = listOf("Sagging hips or raised buttocks", "Not going low enough", "Rushing through the movement", "Flaring elbows too wide")
            ),
            Exercise(
                name = "Dead Bug", 
                type = "rep", 
                description = "The Dead Bug is an effective core exercise that targets the deep abdominal muscles and improves spinal stability. In this exercise, you lie on your back, raise your arms and legs, and move them diagonally in a controlled manner. It is ideal for strengthening the core and preventing back pain.", 
                gifResName = "deadbug_gif", 
                displayOrder = 4,
                tips = listOf("Press your lower back firmly into the floor", "Move your arm and opposite leg simultaneously", "Exhale controlled as you extend", "Keep movements slow and deliberate"),
                mistakes = listOf("Arching the back (lower back loses floor contact)", "Moving too fast", "Holding your breath", "Incorrect coordination of arm and leg")
            ),
            Exercise(
                name = "Plank", 
                type = "timed", 
                description = "The plank is an isometric core exercise that builds stability and endurance. It trains the deep abdominal muscles, lower back, and shoulders. In this exercise, you hold your body in a straight line, supported on your forearms and toes, while actively engaging your core muscles.", 
                gifResName = "plank_gif", 
                displayOrder = 5,
                tips = listOf("Hold your body in a straight line", "Engage your core muscles", "Keep your neck neutral", "Breathe steadily"),
                mistakes = listOf("Sagging hips", "Raising the buttocks", "Holding breath", "Looking up or down")
            )
        )

        // Ensure each default exercise exists
        defaults.forEach { default ->
            val existing = exerciseDao.getExerciseByName(default.name)
            if (existing == null) {
                exerciseDao.insert(default)
            } else {
                // Optional: Update existing if needed (e.g. type or displayOrder)
                if (existing.displayOrder != default.displayOrder || existing.type != default.type) {
                    exerciseDao.insert(existing.copy(displayOrder = default.displayOrder, type = default.type))
                }
            }
        }
    }

    suspend fun deleteExercise(exercise: Exercise) = exerciseDao.delete(exercise)
    suspend fun deleteAllExercises() = exerciseDao.deleteAll()
}
