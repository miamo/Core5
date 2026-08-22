package com.miamo.core5

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
            exerciseRepository.ensureDefaultExercises()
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
