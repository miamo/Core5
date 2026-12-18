package com.miamo.core5

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.model.Core5Database
import com.miamo.core5.service.BackupService
import com.miamo.core5.ui.MainAppScaffold
import com.miamo.core5.ui.theme.Core5Theme
import com.miamo.core5.util.HealthConnectManager
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.util.PermissionManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var backupService: BackupService

    @Inject
    lateinit var healthConnectManager: HealthConnectManager

    private var healthPermissionCallback: ((Boolean) -> Unit)? = null
    private var audioPermissionCallback: ((Boolean) -> Unit)? = null
    private var notificationPermissionCallback: ((Boolean) -> Unit)? = null
    private lateinit var healthPermissionLauncher: ActivityResultLauncher<Set<String>>

    // Just-in-Time permission launchers (only triggered when user enables the corresponding feature)
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        Log.d("MainActivity", "Notification permission: $isGranted")
        if (!isGranted) {
            showSnackbar(getString(R.string.snackbar_notification_permission_needed))
        }
        notificationPermissionCallback?.invoke(isGranted)
        notificationPermissionCallback = null
    }

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            showSnackbar(getString(R.string.microphone_permission_required))
        }
        audioPermissionCallback?.invoke(isGranted)
        audioPermissionCallback = null
    }

    // Storage Access Framework (SAF) backup export launcher — requires zero storage permissions
    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            lifecycleScope.launch {
                val result = backupService.exportBackupToUri(this@MainActivity, uri)
                result.fold(
                    onSuccess = { showSnackbar(getString(R.string.snackbar_backup_export_success)) },
                    onFailure = { err -> showSnackbar(getString(R.string.snackbar_backup_export_failed, err.message ?: "")) }
                )
            }
        }
    }

    override fun attachBaseContext(newBase: Context?) {
        if (newBase != null) {
            val languageCode = LanguageManager.getCurrentLanguage(newBase)
            val localizedContext = LanguageManager.setLocale(newBase, languageCode)
            val isDark = newBase.getSharedPreferences("app_settings", MODE_PRIVATE)
                .getBoolean("dark_theme", false)
            val config = Configuration(localizedContext.resources.configuration)
            config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
            super.attachBaseContext(localizedContext.createConfigurationContext(config))
        } else {
            super.attachBaseContext(null)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Apply language before calling super.onCreate
        val languageCode = LanguageManager.getCurrentLanguage(this)
        LanguageManager.applyLocaleToResources(this, languageCode)

        super.onCreate(savedInstanceState)

        healthPermissionLauncher = registerForActivityResult(
            healthConnectManager.createRequestPermissionContract()
        ) { granted ->
            val allGranted = granted.containsAll(healthConnectManager.permissions)
            if (!allGranted) {
                showSnackbar(getString(R.string.snackbar_health_permissions_incomplete))
            }
            healthPermissionCallback?.invoke(allGranted)
            healthPermissionCallback = null
        }

        val isDarkTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getBoolean("dark_theme", false)

        enableEdgeToEdge(
            statusBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            },
            navigationBarStyle = if (isDarkTheme) {
                SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            } else {
                SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
            }
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        setContent {
            Core5Theme(darkTheme = isDarkTheme) {
                MainAppScaffold(
                    isDarkTheme = isDarkTheme,
                    currentLanguage = languageCode,
                    onDarkThemeChange = { changeDarkTheme(it) },
                    onLanguageChange = { changeLanguage(it) },
                    onRequestHealthPermissions = { onResult -> requestHealthPermissions(onResult) },
                    onRequestAudioPermission = { onResult -> requestAudioPermission(onResult) },
                    onRequestNotificationPermission = { onResult -> requestNotificationPermission(onResult) },
                    onRestartApp = { restartApp() },
                    onResetDatabase = { resetDatabase() },
                    onExportData = { exportData() },
                    onClearData = { clearAllData() }
                )
            }
        }

        // Initialize notification channel (does not trigger any permission dialog)
        com.miamo.core5.util.NotificationHelper(this).createNotificationChannel()

        // Check for and restore backup data from Scoped Storage / MediaStore
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            checkAndRestoreBackup()
        }, 2000)
    }

    private fun requestNotificationPermission(onResult: (Boolean) -> Unit) {
        if (PermissionManager.hasNotificationPermission(this)) {
            onResult(true)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionCallback = onResult
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onResult(true)
        }
    }

    private fun requestAudioPermission(onResult: (Boolean) -> Unit) {
        if (PermissionManager.hasRecordAudioPermission(this)) {
            onResult(true)
            return
        }
        audioPermissionCallback = onResult
        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    private fun requestHealthPermissions(onResult: (Boolean) -> Unit) {
        if (!healthConnectManager.isHealthConnectAvailable()) {
            showSnackbar(getString(R.string.snackbar_health_connect_unavailable))
            try {
                startActivity(healthConnectManager.getInstallIntent())
            } catch (e: Exception) {
                Log.w("MainActivity", "Could not open Play Store for Health Connect: ${e.message}")
            }
            onResult(false)
            return
        }

        lifecycleScope.launch {
            if (healthConnectManager.hasAllPermissions()) {
                onResult(true)
            } else {
                healthPermissionCallback = onResult
                try {
                    healthPermissionLauncher.launch(healthConnectManager.permissions)
                } catch (e: Exception) {
                    Log.e("MainActivity", "Failed to launch Health Connect permissions: ${e.message}")
                    healthPermissionCallback = null
                    onResult(false)
                }
            }
        }
    }

    private fun checkAndRestoreBackup() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                if (!::backupService.isInitialized) return@launch

                val hasBackup = backupService.hasBackupData(this@MainActivity)
                if (hasBackup && !backupService.hasCurrentData()) {
                    val latestBackup = backupService.getLatestBackup(this@MainActivity)
                    if (latestBackup != null) {
                        withContext(Dispatchers.Main) {
                            showSnackbar(getString(R.string.snackbar_restoring_history))
                        }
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

    private fun changeDarkTheme(enabled: Boolean) {
        getSharedPreferences("app_settings", MODE_PRIVATE).edit {
            putBoolean("dark_theme", enabled)
        }
        AppCompatDelegate.setDefaultNightMode(
            if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        recreate()
    }

    private fun restartApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        if (intent != null) {
            startActivity(intent)
        } else {
            recreate()
        }
    }

    private fun exportData() {
        exportBackupLauncher.launch(backupService.getSuggestedExportFilename())
    }

    private fun resetDatabase() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Core5Database.clearDatabase(this@MainActivity)
            }
            showSnackbar(getString(R.string.database_reset_success))
            restartApp()
        }
    }

    private fun clearAllData() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Core5Database.clearDatabase(this@MainActivity)
                getSharedPreferences("calibration_prefs", MODE_PRIVATE).edit { clear() }
            }
            showSnackbar(getString(R.string.snackbar_clear_data_success))
            restartApp()
        }
    }
}
