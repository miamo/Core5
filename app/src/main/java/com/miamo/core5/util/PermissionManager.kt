package com.miamo.core5.util

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

class PermissionManager {
    
    companion object {
        fun hasRecordAudioPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        }
        
        fun hasCameraPermission(context: Context): Boolean {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        }
        
        fun hasStoragePermission(context: Context): Boolean {
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }
}

// Note: Use these extension functions in your Activity or Fragment classes
// They require the class to extend ComponentActivity or Fragment respectively

// Example usage in Activity:
// private val permissionLauncher = registerForActivityResult(
//     ActivityResultContracts.RequestPermission()
// ) { isGranted -> 
//     // Handle permission result
// }

// Example usage in Fragment:
// private val permissionLauncher = registerForActivityResult(
//     ActivityResultContracts.RequestPermission()
// ) { isGranted -> 
//     // Handle permission result
// }
