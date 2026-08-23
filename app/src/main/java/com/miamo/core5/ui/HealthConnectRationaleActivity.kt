package com.miamo.core5.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme

/**
 * Mandatory activity for Health Connect integration.
 * Explains to the user why the app requires health permissions.
 */
class HealthConnectRationaleActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                HealthConnectRationaleScreen(
                    onCloseClick = { finish() }
                )
            }
        }
    }
}
