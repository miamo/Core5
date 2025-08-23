package com.miamo.core5.util

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import java.io.File

/**
 * Utility class to help manage memory and reduce ashmem warnings
 */
object MemoryManager {
    
    private const val TAG = "MemoryManager"
    
    /**
     * Get available memory information
     */
    fun getMemoryInfo(context: Context): String {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        val availableMemory = memoryInfo.availMem / (1024 * 1024) // MB
        val totalMemory = memoryInfo.totalMem / (1024 * 1024) // MB
        val usedMemory = totalMemory - availableMemory
        
        return "Memory: $usedMemory MB used, $availableMemory MB available, $totalMemory MB total"
    }
    
    /**
     * Check if device is low on memory
     */
    fun isLowMemory(context: Context): Boolean {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)
        
        return memoryInfo.lowMemory
    }
    
    /**
     * Clear cache directories to free up memory
     */
    fun clearCache(context: Context) {
        try {
            // Clear internal cache
            context.cacheDir.deleteRecursively()
            
            // Clear external cache if available
            context.externalCacheDir?.let { externalCache ->
                if (externalCache.exists()) {
                    externalCache.deleteRecursively()
                }
            }
            
            Log.d(TAG, "Cache cleared successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing cache: ${e.message}")
        }
    }
    
    /**
     * Get cache size
     */
    fun getCacheSize(context: Context): Long {
        var totalSize = 0L
        
        try {
            // Internal cache size
            totalSize += getDirSize(context.cacheDir)
            
            // External cache size
            context.externalCacheDir?.let { externalCache ->
                totalSize += getDirSize(externalCache)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating cache size: ${e.message}")
        }
        
        return totalSize
    }
    
    /**
     * Calculate directory size recursively
     */
    private fun getDirSize(dir: File): Long {
        var size = 0L
        try {
            val files = dir.listFiles()
            files?.forEach { file ->
                size += if (file.isDirectory) {
                    getDirSize(file)
                } else {
                    file.length()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calculating directory size: ${e.message}")
        }
        return size
    }
    
    /**
     * Format bytes to human readable string
     */
    fun formatBytes(bytes: Long): String {
        val units = arrayOf("B", "KB", "MB", "GB")
        var size = bytes.toDouble()
        var unitIndex = 0
        
        while (size >= 1024 && unitIndex < units.size - 1) {
            size /= 1024
            unitIndex++
        }
        
        return "%.1f %s".format(size, units[unitIndex])
    }
    
    /**
     * Log memory information for debugging
     */
    fun logMemoryInfo(context: Context) {
        Log.d(TAG, getMemoryInfo(context))
        Log.d(TAG, "Cache size: ${formatBytes(getCacheSize(context))}")
        Log.d(TAG, "Low memory: ${isLowMemory(context)}")
    }
}











