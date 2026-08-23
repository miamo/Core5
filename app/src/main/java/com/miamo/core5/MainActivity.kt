package com.miamo.core5

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.service.BackupService
import com.miamo.core5.ui.MainAppScaffold
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.util.PermissionManager
import com.miamo.core5.util.StoragePermissionManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var backupService: BackupService
    
    // Permission launchers
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        Log.d("MainActivity", "Notification permission: $isGranted")
    }
    
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            showSnackbar("Microphone permission is required for voice commands.")
        }
    }
    
    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.d("MainActivity", "Storage permission: $isGranted")
    }

    override fun attachBaseContext(newBase: Context?) {
        if (newBase != null) {
            val languageCode = LanguageManager.getCurrentLanguage(newBase)
            val context = LanguageManager.setLocale(newBase, languageCode)
            super.attachBaseContext(context)
        } else {
            super.attachBaseContext(newBase)
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply language before calling super.onCreate
        val languageCode = LanguageManager.getCurrentLanguage(this)
        LanguageManager.applyLocaleToResources(this, languageCode)
        
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                MainAppScaffold(
                    onLanguageChange = { changeLanguage(it) }
                )
            }
        }

        // Initialize notification channel
        com.miamo.core5.util.NotificationHelper(this).createNotificationChannel()

        // Request permissions
        requestPermissions()
        
        // Check for and restore backup data
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            checkAndRestoreBackup()
        }, 2000)
    }
    
    private fun requestPermissions() {
        // Notifications (Android 13+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Microphone
        if (!PermissionManager.hasRecordAudioPermission(this)) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        
        // Storage
        if (!StoragePermissionManager.hasStoragePermission(this)) {
            storagePermissionLauncher.launch(StoragePermissionManager.getRequiredStoragePermission())
        }
    }

    private fun checkAndRestoreBackup() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (!::backupService.isInitialized) return@launch
                
                val hasBackup = backupService.hasBackupData(this@MainActivity)
                if (hasBackup && !backupService.hasCurrentData()) {
                    val latestBackup = backupService.getLatestBackup(this@MainActivity)
                    if (latestBackup != null) {
                        runOnUiThread { showSnackbar("Restoring workout history...") }
                        backupService.restoreBackup(this@MainActivity, latestBackup)
                    }
                }
            } catch (e: Exception) {
                Log.w("MainActivity", "Auto restore failed: ${e.message}")
            }
        }
    }

    private fun showSnackbar(message: String) {
        Snackbar.make(findViewById(android.R.id.content), message, Snackbar.LENGTH_LONG).show()
    }
    
    fun changeLanguage(languageCode: String) {
        LanguageManager.saveLanguage(this, languageCode)
        LanguageManager.applyLocaleToResources(this, languageCode)
        recreate()
    }
}
