package com.miamo.core5

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.util.Log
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
import com.miamo.core5.util.StoragePermissionManager
import com.miamo.core5.util.LanguageManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import com.miamo.core5.ui.UserProfileViewModel
import com.miamo.core5.ui.WorkoutViewModel
import androidx.activity.viewModels
import androidx.activity.OnBackPressedCallback

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController

    @Inject
    lateinit var backupService: BackupService
    
    // Shared ViewModel for all fragments
    private val userProfileViewModel: UserProfileViewModel by viewModels()
    private val workoutViewModel: WorkoutViewModel by viewModels()
    
    // Notification permission launcher
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        if (isGranted) {
            Log.d("MainActivity", "Notification permission granted")
        } else {
            Log.w("MainActivity", "Notification permission denied")
        }
    }
    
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
    
    // Permission launcher for storage access
    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Storage permission granted, backups can work properly
            Log.d("MainActivity", "Storage permission granted")
        } else {
            // Storage permission denied, show message to user
            Snackbar.make(
                findViewById(android.R.id.content),
                "Storage permission is recommended for reliable backups. You can enable it in app settings.",
                Snackbar.LENGTH_LONG
            ).show()
        }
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

        // Set up proper back button handling
        setupBackButtonHandling()

        // Initialize notification channel
        com.miamo.core5.util.NotificationHelper(this).createNotificationChannel()

        // Request notification permission on Android 13+
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Check and request RECORD_AUDIO permission for voice commands
        checkAudioPermission()
        
        // Check and request storage permission for reliable backups
        checkStoragePermission()
        
        // Check for and restore backup data on app start (delayed to ensure Hilt is ready)
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            checkAndRestoreBackup()
        }, 1000) // Delay by 1 second
    }
    
    private fun setupBackButtonHandling() {
        // Handle back button presses more gracefully
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                try {
                    // Check if we can navigate back in the navigation graph
                    if (navController.currentBackStackEntry?.destination?.id != navController.graph.startDestinationId) {
                        // Navigate back within the navigation graph
                        navController.navigateUp()
                    } else {
                        // We're at the start destination, handle app exit
                        finish()
                    }
                } catch (e: Exception) {
                    // Fallback: just finish the activity
                    Log.w("MainActivity", "Error handling back button: ${e.message}")
                    finish()
                }
            }
        })
    }

    private fun checkAndRestoreBackup() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Safely check if backup service is initialized
                if (!::backupService.isInitialized) {
                    android.util.Log.w("MainActivity", "Backup service not initialized, skipping auto-restore")
                    return@launch
                }
                
                // Wait a bit longer for the app to fully initialize
                kotlinx.coroutines.delay(kotlin.time.Duration.parse("3s")) // Increased delay for better initialization
                
                android.util.Log.d("MainActivity", "Starting backup check and restore process...")
                
                // Check if there's backup data available
                val hasBackup = backupService.hasBackupData(this@MainActivity)
                android.util.Log.d("MainActivity", "Has backup data: $hasBackup")
                
                if (hasBackup) {
                    val latestBackup = backupService.getLatestBackup(this@MainActivity)
                    android.util.Log.d("MainActivity", "Latest backup path: $latestBackup")
                    
                    if (latestBackup != null) {
                        // Check if we have any current data
                        val hasCurrentData = backupService.hasCurrentData()
                        android.util.Log.d("MainActivity", "Has current data: $hasCurrentData")
                        
                        // Always try to restore if no current data, or if this is a fresh install
                        if (!hasCurrentData) {
                            android.util.Log.d("MainActivity", "No current data found, attempting to restore backup")
                            
                            runOnUiThread {
                                Snackbar.make(
                                    findViewById(android.R.id.content),
                                    "Found backup data. Restoring your workout history...",
                                    Snackbar.LENGTH_LONG
                                ).show()
                            }
                            
                            // Restore backup data
                            val result = backupService.restoreBackup(this@MainActivity, latestBackup)
                            result.fold(
                                onSuccess = {
                                    android.util.Log.d("MainActivity", "Backup restored successfully")
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Your workout data has been restored from backup!",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                onFailure = { exception ->
                                    android.util.Log.e("MainActivity", "Failed to restore backup", exception)
                                    runOnUiThread {
                                        Snackbar.make(
                                            findViewById(android.R.id.content),
                                            "Failed to restore backup: ${exception.message}. You can try manual restore in Statistics.",
                                            Snackbar.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            )
                        } else {
                            android.util.Log.d("MainActivity", "Current data exists, skipping auto-restore")
                            runOnUiThread {
                                Snackbar.make(
                                    findViewById(android.R.id.content),
                                    "Backup data found but current data exists. Use Statistics tab for manual restore if needed.",
                                    Snackbar.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } else {
                        android.util.Log.d("MainActivity", "No backup file found despite hasBackupData returning true")
                        runOnUiThread {
                            Snackbar.make(
                                findViewById(android.R.id.content),
                                "Backup detection issue. Check Statistics tab for manual restore.",
                                Snackbar.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    android.util.Log.d("MainActivity", "No backup data available")
                    // Don't show message to user for no backup - this is normal for new users
                }
            } catch (e: Exception) {
                // Log auto restore errors for debugging but don't show to user
                android.util.Log.w("MainActivity", "Auto restore failed: ${e.message}", e)
                runOnUiThread {
                    Snackbar.make(
                        findViewById(android.R.id.content),
                        "Backup check failed. Check Statistics tab for manual restore.",
                        Snackbar.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    
    private fun checkAudioPermission() {
        if (!PermissionManager.hasRecordAudioPermission(this)) {
            // Request permission if not granted
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    
    private fun checkStoragePermission() {
        if (!StoragePermissionManager.hasStoragePermission(this)) {
            // Request appropriate storage permission based on Android version
            val permission = StoragePermissionManager.getRequiredStoragePermission()
            storagePermissionLauncher.launch(permission)
        }
    }

    // Getter for fragments to access the shared ViewModel
    fun getSharedUserProfileViewModel(): UserProfileViewModel = userProfileViewModel
    fun getSharedWorkoutViewModel(): WorkoutViewModel = workoutViewModel
    
    fun changeLanguage(languageCode: String) {
        LanguageManager.saveLanguage(this, languageCode)
        
        // Apply language immediately to current context
        LanguageManager.applyLocaleToResources(this, languageCode)
        
        // Recreate activity to apply language change to all fragments
        recreate()
    }
}
