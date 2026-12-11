package com.miamo.core5.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.miamo.core5.ui.theme.Core5Theme
import com.miamo.core5.util.LanguageManager

/**
 * Mandatory activity for Health Connect integration and in-app Privacy Policy view.
 * Explains to the user why Core5 requests optional Health Connect write permissions.
 */
class HealthConnectRationaleActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: Context) {
        val currentLanguage = LanguageManager.getCurrentLanguage(newBase)
        super.attachBaseContext(LanguageManager.setLocale(newBase, currentLanguage))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isDarkTheme = getSharedPreferences("app_settings", MODE_PRIVATE)
            .getBoolean("dark_theme", false)

        setContent {
            Core5Theme(darkTheme = isDarkTheme) {
                HealthConnectRationaleScreen(
                    onCloseClick = { finish() }
                )
            }
        }
    }
}
