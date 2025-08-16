package com.miamo.core5.util

import android.content.Context
import android.util.Log
import com.bumptech.glide.Glide
import com.bumptech.glide.GlideBuilder
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator
import com.bumptech.glide.load.engine.cache.LruResourceCache
import com.bumptech.glide.load.engine.bitmap_recycle.LruBitmapPool
import com.bumptech.glide.load.engine.cache.InternalCacheDiskCacheFactory
import com.miamo.core5.model.MemoryProfile
import com.miamo.core5.model.MemorySettings
import com.miamo.core5.model.WorkoutLevel

/**
 * Manages different memory profiles for optimal performance based on user preferences and device capabilities
 */
object MemoryProfileManager {
    
    private const val TAG = "MemoryProfileManager"
    
    // Predefined memory profiles
    private val memoryProfiles = mapOf(
        MemoryProfile.PERFORMANCE to MemorySettings(
            profile = MemoryProfile.PERFORMANCE,
            glideMemoryCacheSize = 3.0f, // Larger cache for performance
            glideBitmapPoolSize = 0.3f, // 30% of memory cache
            maxImageCacheSize = 200 * 1024 * 1024L, // 200MB
            enableProgressiveLoading = false, // Disable for speed
            enableMemoryMonitoring = false, // Disable for performance
            cacheCleanupThreshold = 0.8f // 80% threshold
        ),
        
        MemoryProfile.BALANCED to MemorySettings(
            profile = MemoryProfile.BALANCED,
            glideMemoryCacheSize = 2.0f, // Balanced cache size
            glideBitmapPoolSize = 0.25f, // 25% of memory cache
            maxImageCacheSize = 100 * 1024 * 1024L, // 100MB
            enableProgressiveLoading = true, // Enable for balance
            enableMemoryMonitoring = true, // Enable monitoring
            cacheCleanupThreshold = 0.7f // 70% threshold
        ),
        
        MemoryProfile.MEMORY_SAVER to MemorySettings(
            profile = MemoryProfile.MEMORY_SAVER,
            glideMemoryCacheSize = 1.0f, // Minimal cache
            glideBitmapPoolSize = 0.2f, // 20% of memory cache
            maxImageCacheSize = 50 * 1024 * 1024L, // 50MB
            enableProgressiveLoading = true, // Enable for memory saving
            enableMemoryMonitoring = true, // Enable monitoring
            cacheCleanupThreshold = 0.6f // 60% threshold
        )
    )
    
    /**
     * Get memory settings for a specific profile
     */
    fun getMemorySettings(profile: MemoryProfile): MemorySettings {
        return memoryProfiles[profile] ?: memoryProfiles[MemoryProfile.BALANCED]!!
    }
    
    /**
     * Get recommended memory profile based on device capabilities and workout level
     */
    fun getRecommendedProfile(context: Context, workoutLevel: WorkoutLevel): MemoryProfile {
        val deviceMemory = getDeviceMemoryInfo(context)
        val isLowEndDevice = deviceMemory.totalMemory < 2048 // Less than 2GB
        
        return when {
            isLowEndDevice -> MemoryProfile.MEMORY_SAVER
            workoutLevel == WorkoutLevel.EXPERT -> MemoryProfile.PERFORMANCE
            workoutLevel == WorkoutLevel.BEGINNER -> MemoryProfile.MEMORY_SAVER
            else -> MemoryProfile.BALANCED
        }
    }
    
    /**
     * Apply memory profile to Glide configuration
     */
    fun applyMemoryProfile(context: Context, profile: MemoryProfile) {
        val settings = getMemorySettings(profile)
        
        try {
            Glide.init(context, GlideBuilder().apply {
                // Calculate memory cache size based on profile
                val memoryCacheSize = MemorySizeCalculator.Builder(context)
                    .setMemoryCacheScreens(settings.glideMemoryCacheSize)
                    .build()
                    .memoryCacheSize
                    .toLong()
                
                // Set memory cache with profile-specific size
                setMemoryCache(LruResourceCache(memoryCacheSize))
                
                // Set bitmap pool with profile-specific size
                val bitmapPoolSize = (memoryCacheSize * settings.glideBitmapPoolSize).toLong()
                setBitmapPool(LruBitmapPool(bitmapPoolSize))
                
                // Set disk cache with profile-specific size
                setDiskCache(InternalCacheDiskCacheFactory(
                    context, 
                    "glide_cache_${profile.name.lowercase()}", 
                    settings.maxImageCacheSize
                ))
                
                // Set log level based on profile
                val logLevel = if (settings.enableMemoryMonitoring) {
                    android.util.Log.DEBUG
                } else {
                    android.util.Log.WARN
                }
                setLogLevel(logLevel)
            })
            
            Log.i(TAG, "Applied memory profile: ${profile.displayName}")
            Log.d(TAG, "Memory cache: ${settings.glideMemoryCacheSize} screens, " +
                    "Bitmap pool: ${settings.glideBitmapPoolSize * 100}%, " +
                    "Max cache: ${MemoryManager.formatBytes(settings.maxImageCacheSize)}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error applying memory profile: ${e.message}")
        }
    }
    
    /**
     * Get device memory information
     */
    private fun getDeviceMemoryInfo(context: Context): DeviceMemoryInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        val memoryInfo = android.app.ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        return DeviceMemoryInfo(
            totalMemory = memoryInfo.totalMem / (1024 * 1024), // MB
            availableMemory = memoryInfo.availMem / (1024 * 1024), // MB
            lowMemory = memoryInfo.lowMemory
        )
    }
    
    /**
     * Check if current memory usage exceeds profile threshold
     */
    fun shouldCleanupCache(context: Context, profile: MemoryProfile): Boolean {
        val settings = getMemorySettings(profile)
        if (!settings.enableMemoryMonitoring) return false
        
        val deviceMemory = getDeviceMemoryInfo(context)
        val memoryUsageRatio = (deviceMemory.totalMemory - deviceMemory.availableMemory).toFloat() / deviceMemory.totalMemory
        
        return memoryUsageRatio > settings.cacheCleanupThreshold
    }
    
    /**
     * Get memory profile recommendations for different workout scenarios
     */
    fun getWorkoutSpecificRecommendations(workoutLevel: WorkoutLevel, workoutDuration: Int): String {
        return when {
            workoutLevel == WorkoutLevel.BEGINNER && workoutDuration <= 15 -> 
                "Use MEMORY_SAVER profile for short beginner workouts"
            workoutLevel == WorkoutLevel.EXPERT && workoutDuration >= 60 -> 
                "Use PERFORMANCE profile for long expert workouts"
            workoutLevel == WorkoutLevel.INTERMEDIATE && workoutDuration in 20..40 -> 
                "Use BALANCED profile for medium intermediate workouts"
            else -> "Use BALANCED profile for optimal performance"
        }
    }
    
    /**
     * Device memory information
     */
    data class DeviceMemoryInfo(
        val totalMemory: Long, // MB
        val availableMemory: Long, // MB
        val lowMemory: Boolean
    )
}






