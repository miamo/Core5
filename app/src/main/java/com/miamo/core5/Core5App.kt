package com.miamo.core5

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.appcompat.app.AppCompatDelegate
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.crossfade
import com.miamo.core5.repository.ExerciseRepository
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.util.MemoryManager
import com.miamo.core5.util.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class Core5App : Application(), Configuration.Provider, SingletonImageLoader.Factory {

    @Inject
    lateinit var exerciseRepository: ExerciseRepository

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }

    override fun attachBaseContext(base: Context?) {
        if (base != null) {
            val languageCode = LanguageManager.getCurrentLanguage(base)
            val context = LanguageManager.setLocale(base, languageCode)
            super.attachBaseContext(context)
        } else {
            super.attachBaseContext(null)
        }
    }

    override fun onCreate() {
        super.onCreate()

        // Apply language to application context
        val languageCode = LanguageManager.getCurrentLanguage(this)
        LanguageManager.applyLocaleToResources(this, languageCode)

        // Apply saved theme
        applySavedTheme()

        // Log initial memory information
        MemoryManager.logMemoryInfo(this)

        // Schedule midnight widget reset
        ReminderScheduler.scheduleMidnightWidgetReset(this)

        // Clear old cache on app startup to reduce memory pressure
        CoroutineScope(Dispatchers.IO).launch {
            try {
                MemoryManager.clearCache(this@Core5App)
            } catch (e: Exception) {
                Log.w("Core5App", "Failed to clear cache: ${e.message}", e)
            }
        }

        seedDatabase()
    }

    private fun seedDatabase() {
        CoroutineScope(Dispatchers.IO).launch {
            exerciseRepository.ensureDefaultExercises()
        }
    }

    private fun applySavedTheme() {
        try {
            val sharedPrefs = getSharedPreferences("app_settings", MODE_PRIVATE)
            val isDarkTheme = sharedPrefs.getBoolean("dark_theme", false)
            AppCompatDelegate.setDefaultNightMode(
                if (isDarkTheme) {
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    AppCompatDelegate.MODE_NIGHT_NO
                }
            )
        } catch (e: Exception) {
            Log.w("Core5App", "Failed to apply saved theme: ${e.message}", e)
        }
    }
}
