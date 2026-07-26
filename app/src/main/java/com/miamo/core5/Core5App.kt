package com.miamo.core5

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.miamo.core5.model.Exercise
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.util.MemoryManager
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.util.ReminderScheduler
import com.bumptech.glide.Glide
import android.content.Context
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator
import com.bumptech.glide.load.engine.cache.LruResourceCache
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.google.android.gms.common.GoogleApiAvailability
import javax.inject.Inject
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration

@HiltAndroidApp
class Core5App : Application(), Configuration.Provider {
    
    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
    
    companion object {
    }
    
    override fun attachBaseContext(base: Context?) {
        if (base != null) {
            val languageCode = LanguageManager.getCurrentLanguage(base)
            val context = LanguageManager.setLocale(base, languageCode)
            super.attachBaseContext(context)
        } else {
            super.attachBaseContext(base)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        
        // Apply language to application context
        val languageCode = LanguageManager.getCurrentLanguage(this)
        LanguageManager.applyLocaleToResources(this, languageCode)
        
        // Apply saved theme before setting content view
        applySavedTheme()
        
        // Check Google Play Services availability early
        checkGooglePlayServices()
        
        // Log initial memory information
        MemoryManager.logMemoryInfo(this)
        
        // Schedule midnight widget reset
        ReminderScheduler.scheduleMidnightWidgetReset(this)
        
        // Configure Glide with modern memory management to reduce Ashmem warnings
        @Suppress("VisibleForTesting")
        Glide.init(this, GlideBuilder().apply {
            // Use modern memory cache with proper sizing
            val memoryCacheSize = MemorySizeCalculator.Builder(this@Core5App)
                .setMemoryCacheScreens(2.0f) // Reduce from default 4.0f
                .build()
                .memoryCacheSize
                .toLong()
            
            // Set memory cache with reduced size to minimize Ashmem usage
            setMemoryCache(LruResourceCache(memoryCacheSize / 2))
            
            // Set bitmap pool with reduced size
            val bitmapPoolSize = memoryCacheSize / 4
            setBitmapPool(LruBitmapPool(bitmapPoolSize))
            
            // Use internal disk cache for better performance
            setDiskCache(InternalCacheDiskCacheFactory(this@Core5App, "glide_cache", 100 * 1024 * 1024))
            
            // Set log level to reduce unnecessary logging
            setLogLevel(Log.WARN)
        })
        
        // Clear old cache on app startup to reduce memory pressure
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MemoryManager.clearCache(this@Core5App)
            } catch (e: Exception) {
                // Log cache clearing errors for debugging
                Log.w("Core5App", "Failed to clear cache: ${e.message}", e)
            }
        }
        
        seedDatabase()
    }
    
    private fun checkGooglePlayServices() {
        try {
            val googleApiAvailability = GoogleApiAvailability.getInstance()
            // Check Google Play Services availability (result not used)
            googleApiAvailability.isGooglePlayServicesAvailable(this)
            
            // Google Play Services status is checked but not logged
        } catch (e: Exception) {
            // Log Google Play Services check failures for debugging
            Log.w("Core5App", "Google Play Services check failed: ${e.message}", e)
        }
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
                    displayOrder = 1,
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
                    description = "Pull-ups are an excellent back and bicep exercise that builds upper body strength. They primarily train the latissimus dorsi muscles, trapezius, and biceps. In this exercise, you hang from a bar and pull your body up in a controlled manner until your chin is above the bar.",
                    gifResName = "pullup_gif",
                    displayOrder = 2,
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
                    displayOrder = 3,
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
                    displayOrder = 4,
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
                    displayOrder = 5,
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
        
        // Also ensure there's at least one user profile
        seedDefaultProfile()
    }
    
    private fun applySavedTheme() {
        try {
            val sharedPrefs = getSharedPreferences("app_settings", android.content.Context.MODE_PRIVATE)
            val isDarkTheme = sharedPrefs.getBoolean("dark_theme", false)
            
            if (isDarkTheme) {
                setTheme(R.style.Theme_Core5)
                
            } else {
                setTheme(R.style.Theme_Core5)
                
            }
        } catch (e: Exception) {
            // Log theme application errors and fallback to default theme
            Log.w("Core5App", "Failed to apply saved theme: ${e.message}", e)
            setTheme(R.style.Theme_Core5)
        }
    }
    
    private fun seedDefaultProfile() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Check if any user profiles exist
                // Note: We'll need to inject UserProfileRepository here, but for now we'll let the ViewModel handle this
                // TODO: Implement profile seeding when UserProfileRepository is properly injected
            } catch (e: Exception) {
                // Log profile seeding errors for debugging
                Log.w("Core5App", "Failed to seed default profile: ${e.message}", e)
            }
        }
    }
}
