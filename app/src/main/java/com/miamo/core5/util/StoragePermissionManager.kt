package com.miamo.core5.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat

class StoragePermissionManager {
    
    companion object {
        /**
         * Check if the app has storage permissions for the current Android version
         */
        fun hasStoragePermission(context: Context): Boolean {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    // Android 13+: Check for READ_MEDIA_IMAGES or READ_MEDIA_VIDEO
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    // Android 11+: Check for MANAGE_EXTERNAL_STORAGE
                    Environment.isExternalStorageManager()
                }
                else -> {
                    // Android 10 and below: Check for READ_EXTERNAL_STORAGE and WRITE_EXTERNAL_STORAGE
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        
        /**
         * Check if storage permissions are needed for the current Android version
         */
        fun needsStoragePermission(): Boolean {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.Q // Below Android 10
        }
        
        /**
         * Check if the app can access external storage
         */
        fun canAccessExternalStorage(context: Context): Boolean {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    // Android 11+: Check for MANAGE_EXTERNAL_STORAGE
                    Environment.isExternalStorageManager()
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    // Android 10+: App-specific directories are accessible without permissions
                    true
                }
                else -> {
                    // Below Android 10: Need storage permissions
                    hasStoragePermission(context)
                }
            }
        }
        
        /**
         * Get the appropriate storage permission for the current Android version
         */
        fun getRequiredStoragePermission(): String {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                    Manifest.permission.READ_MEDIA_IMAGES
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    Manifest.permission.MANAGE_EXTERNAL_STORAGE
                }
                else -> {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
            }
        }
        
        /**
         * Check if the app can write to external storage
         */
        fun canWriteToExternalStorage(context: Context): Boolean {
            return when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                    Environment.isExternalStorageManager()
                }
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                    // Android 10+: Can write to app-specific directories
                    true
                }
                else -> {
                    // Below Android 10: Need WRITE_EXTERNAL_STORAGE permission
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
    }
}

