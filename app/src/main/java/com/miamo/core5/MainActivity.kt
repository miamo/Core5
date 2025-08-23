package com.miamo.core5

import android.Manifest
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.service.BackupService
import com.miamo.core5.util.PermissionManager
import com.miamo.core5.util.LanguageManager
import dagger.hilt.android.AndroidEntryPoint
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.miamo.core5.ui.UserProfileViewModel
import androidx.activity.viewModels

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController

    @Inject
    lateinit var backupService: BackupService
    
    // Shared ViewModel for all fragments
    private val userProfileViewModel: UserProfileViewModel by viewModels()
    
    // Permission launcher for RECORD_AUDIO
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Permission granted, voice commands can now work
        } else {
            // Permission denied, show message to user
            Snackbar.make(
                findViewById(android.R.id.content),
                "Microphone permission is required for voice commands. You can enable it in app settings.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        val languageCode = newBase?.let { LanguageManager.getCurrentLanguage(it) } ?: "en"
        val context = newBase?.let { LanguageManager.setLocale(it, languageCode) } ?: newBase
        super.attachBaseContext(context)
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply language before calling super.onCreate
        val languageCode = LanguageManager.getCurrentLanguage(this)
        LanguageManager.applyLocaleToResources(this, languageCode)
        
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        
        // Set up the bottom navigation with the navigation controller
        try {
            // Set up with navigation controller (menu is now handled in XML)
            bottomNav.setupWithNavController(navController)
            
        } catch (e: Exception) {
            // Fallback: hide the bottom navigation if there's an error
            bottomNav.visibility = View.GONE
        }

        // Check and request RECORD_AUDIO permission for voice commands
        checkAudioPermission()
        
        // Check for and restore backup data on app start (delayed to ensure Hilt is ready)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            checkAndRestoreBackup()
        }, 1000) // Delay by 1 second
    }

    private fun checkAndRestoreBackup() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Safely check if backup service is initialized
                if (!::backupService.isInitialized) {
                    return@launch
                }
                
                // List all available backups for debugging (commented out to avoid unused variable warning)
                // val allBackups = backupService.listAllBackups(this@MainActivity)
                
                // Check if there's backup data available
                val hasBackup = backupService.hasBackupData(this@MainActivity)
                
                if (hasBackup) {
                    val latestBackup = backupService.getLatestBackup(this@MainActivity)
                    
                    if (latestBackup != null) {
                        // Check if we have any current data
                        val hasCurrentData = backupService.hasCurrentData()
                        
                        if (!hasCurrentData) {
                            // Restore backup data
                            val result = backupService.restoreBackup(this@MainActivity, latestBackup)
                            result.fold(
                                onSuccess = {
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Your workout data has been restored from backup!",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                onFailure = { exception ->
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Failed to restore backup: ${exception.message}",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // Log auto restore errors for debugging but don't show to user
                android.util.Log.w("MainActivity", "Auto restore failed: ${e.message}", e)
            }
        }
    }
    
    private fun checkAudioPermission() {
        if (!PermissionManager.hasRecordAudioPermission(this)) {
            // Request permission if not granted
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Getter for fragments to access the shared ViewModel
    fun getSharedUserProfileViewModel(): UserProfileViewModel = userProfileViewModel
    
    fun changeLanguage(languageCode: String) {
        LanguageManager.saveLanguage(this, languageCode)
        
        // Apply language immediately to current context
        LanguageManager.applyLocaleToResources(this, languageCode)
        
        // Recreate activity to apply language change to all fragments
        recreate()
    }
}
