package com.miamo.core5.ui

import android.Manifest
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.service.VoiceCommandManager
import com.miamo.core5.util.PermissionManager
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TestFragment : Fragment() {
    
    private lateinit var voiceCommandManager: VoiceCommandManager
    private lateinit var statusTextView: TextView
    private lateinit var logTextView: TextView
    
    // Permission launcher for RECORD_AUDIO
    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            updateStatus("Microphone permission granted! Voice commands can now work.")
            initializeVoiceCommands()
        } else {
            updateStatus("Microphone permission denied. Voice commands will not work.")
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val layout = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
        }
        
        // Title
        val titleTextView = TextView(requireContext()).apply {
            text = "Voice Command Test"
            textSize = 24f
            setPadding(0, 0, 0, 32)
        }
        layout.addView(titleTextView)
        
        // Status text
        statusTextView = TextView(requireContext()).apply {
            text = "Checking permissions..."
            textSize = 16f
            setPadding(0, 0, 0, 16)
        }
        layout.addView(statusTextView)
        
        // Permission button
        val permissionButton = MaterialButton(requireContext()).apply {
            text = "Request Microphone Permission"
            setOnClickListener {
                requestAudioPermission()
            }
        }
        layout.addView(permissionButton)
        
        // Voice command buttons
        val startButton = MaterialButton(requireContext()).apply {
            text = "Start Voice Commands"
            setOnClickListener {
                startVoiceCommands()
            }
        }
        layout.addView(startButton)
        
        val stopButton = MaterialButton(requireContext()).apply {
            text = "Stop Voice Commands"
            setOnClickListener {
                stopVoiceCommands()
            }
        }
        layout.addView(stopButton)
        
        // Log text
        logTextView = TextView(requireContext()).apply {
            text = "Voice Command Log:\n"
            textSize = 12f
            setPadding(0, 16, 0, 0)
        }
        layout.addView(logTextView)
        
        // Check permissions on start
        checkPermissions()
        
        return layout
    }
    
    private fun checkPermissions() {
        if (PermissionManager.hasRecordAudioPermission(requireContext())) {
            updateStatus("Microphone permission already granted!")
            initializeVoiceCommands()
        } else {
            updateStatus("Microphone permission required for voice commands")
        }
    }
    
    private fun requestAudioPermission() {
        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
    
    private fun initializeVoiceCommands() {
        voiceCommandManager = VoiceCommandManager(
            context = requireContext(),
            onCommand = { command ->
                val message = "Voice command received: ${command.name}"
                Log.d("TestFragment", message)
                addToLog(message)
            },
            onError = { error ->
                val message = "Voice command error: $error"
                Log.e("TestFragment", message)
                addToLog(message)
            }
        )
        updateStatus("Voice commands initialized successfully!")
    }
    
    private fun startVoiceCommands() {
        if (::voiceCommandManager.isInitialized) {
            if (voiceCommandManager.hasRequiredPermissions()) {
                voiceCommandManager.startListening()
                updateStatus("Voice commands started - speak now!")
                addToLog("Started listening for voice commands")
            } else {
                updateStatus("Missing microphone permission!")
                addToLog("ERROR: Missing microphone permission")
            }
        } else {
            updateStatus("Voice commands not initialized!")
            addToLog("ERROR: Voice commands not initialized")
        }
    }
    
    private fun stopVoiceCommands() {
        if (::voiceCommandManager.isInitialized) {
            voiceCommandManager.stopListening()
            updateStatus("Voice commands stopped")
            addToLog("Stopped listening for voice commands")
        }
    }
    
    private fun updateStatus(status: String) {
        statusTextView.text = status
        Log.d("TestFragment", status)
    }
    
    private fun addToLog(message: String) {
        logTextView.append("$message\n")
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        if (::voiceCommandManager.isInitialized) {
            voiceCommandManager.release()
        }
    }
}
