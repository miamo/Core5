package com.miamo.core5.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.miamo.core5.R
import com.google.android.material.button.MaterialButton

/**
 * Mandatory activity for Health Connect integration.
 * Explains to the user why the app requires health permissions.
 */
class HealthConnectRationaleActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_health_connect_rationale)

        findViewById<MaterialButton>(R.id.button_close).setOnClickListener {
            finish()
        }
    }
}
