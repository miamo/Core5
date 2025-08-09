package com.miamo.core5

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.service.BackupService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private lateinit var navController: NavController

    @Inject
    lateinit var backupService: BackupService

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val navHostFragment = supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navController = navHostFragment.navController

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.setupWithNavController(navController)

        // Check for and restore backup data on app start
        checkAndRestoreBackup()
    }

    private fun checkAndRestoreBackup() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                android.util.Log.d("MainActivity", "Checking for backup data...")
                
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
}