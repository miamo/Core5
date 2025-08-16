package com.miamo.core5

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.service.BackupService
import com.miamo.core5.util.PermissionManager
import dagger.hilt.android.AndroidEntryPoint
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
            android.util.Log.d("MainActivity", "RECORD_AUDIO permission granted")
        } else {
            // Permission denied, show message to user
            Snackbar.make(
                findViewById(android.R.id.content),
                "Microphone permission is required for voice commands. You can enable it in app settings.",
                Snackbar.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        
        // Set up the bottom navigation with the navigation controller
        try {
            android.util.Log.d("MainActivity", "Setting up bottom navigation...")
            android.util.Log.d("MainActivity", "Bottom nav found: ${bottomNav != null}")
            
            // Set up with navigation controller (menu is now handled in XML)
            bottomNav.setupWithNavController(navController)
            android.util.Log.d("MainActivity", "Navigation controller setup complete")
            
            // Log the number of menu items for debugging
            val menu = bottomNav.menu
            android.util.Log.d("MainActivity", "Menu items count: ${menu.size()}")
            for (i in 0 until menu.size()) {
                val item = menu.getItem(i)
                android.util.Log.d("MainActivity", "Menu item $i: ${item.title} (ID: ${item.itemId})")
            }
            
        } catch (e: Exception) {
            android.util.Log.e("MainActivity", "Error setting up bottom navigation: ${e.message}", e)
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
                android.util.Log.d("MainActivity", "Checking for backup data...")
                
                // Safely check if backup service is initialized
                if (!::backupService.isInitialized) {
                    android.util.Log.w("MainActivity", "Backup service not initialized yet")
                    return@launch
                }
                
                // List all available backups for debugging
                val allBackups = backupService.listAllBackups(this@MainActivity)
                android.util.Log.d("MainActivity", "All available backups: ${allBackups.size}")
                
                // Check if there's backup data available
                val hasBackup = backupService.hasBackupData(this@MainActivity)
                android.util.Log.d("MainActivity", "Has backup data: $hasBackup")
                
                if (hasBackup) {
                    val latestBackup = backupService.getLatestBackup(this@MainActivity)
                    android.util.Log.d("MainActivity", "Latest backup: $latestBackup")
                    
                    if (latestBackup != null) {
                        // Check if we have any current data
                        val hasCurrentData = backupService.hasCurrentData()
                        android.util.Log.d("MainActivity", "Has current data: $hasCurrentData")
                        
                        if (!hasCurrentData) {
                            android.util.Log.d("MainActivity", "No current data found, attempting to restore backup...")
                            
                            // Restore backup data
                            val result = backupService.restoreBackup(this@MainActivity, latestBackup)
                            result.fold(
                                onSuccess = {
                                    android.util.Log.d("MainActivity", "Backup restored successfully!")
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Your workout data has been restored from backup!",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                onFailure = { exception ->
                                    android.util.Log.e("MainActivity", "Failed to restore backup: ${exception.message}")
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Failed to restore backup: ${exception.message}",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        } else {
                            android.util.Log.d("MainActivity", "Current data exists, skipping restore")
                        }
                    } else {
                        android.util.Log.d("MainActivity", "No backup file found")
                    }
                } else {
                    android.util.Log.d("MainActivity", "No backup data available")
                }
            } catch (e: Exception) {
                // Silent fail for auto restore - don't show error to user
                android.util.Log.e("MainActivity", "Auto restore failed: ${e.message}", e)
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
}