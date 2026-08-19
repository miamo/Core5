package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile
import com.miamo.core5.MainActivity
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.util.HealthConnectManager
import dagger.hilt.android.AndroidEntryPoint
import android.content.Context
import android.content.Intent
import android.util.Log
import android.Manifest
import androidx.health.connect.client.PermissionController
import com.miamo.core5.service.VoiceCommandManager
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : BaseFragment() {
    
    @Inject
    lateinit var healthConnectManager: HealthConnectManager

    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    
    private var voiceCommandManager: VoiceCommandManager? = null

    // Permission launcher for health connect
    private val healthPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewLifecycleOwner.lifecycleScope.launch {
            if (granted.containsAll(healthConnectManager.permissions)) {
                viewModel.userProfiles.value.firstOrNull()?.let { updateHealthSync(it, true) }
            } else {
                Snackbar.make(requireView(), "Health permissions not fully granted", Snackbar.LENGTH_LONG).show()
            }
        }
    }

    // Permission launcher for microphone
    private val audioPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val profile = viewModel.userProfiles.value.firstOrNull() ?: return@registerForActivityResult
        if (isGranted) {
            enableVoiceCommands(profile)
            Snackbar.make(requireView(), "Microphone permission granted. Voice commands enabled!", Snackbar.LENGTH_SHORT).show()
        } else {
            disableVoiceCommands(profile)
            Snackbar.make(requireView(), "Microphone permission required for voice commands.", Snackbar.LENGTH_LONG).show()
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val profiles by viewModel.userProfiles.collectAsState()
                val currentProfile = profiles.firstOrNull() // Simplify to first for now

                SettingsScreen(
                    currentProfile = currentProfile,
                    onProfileChange = { updateProfileSetting(it) },
                    onCalibrateSensors = { findNavController().navigate(R.id.action_settings_to_calibration) },
                    onCreateProfile = { findNavController().navigate(R.id.action_settings_to_user_profile) },
                    onRefresh = { viewModel.loadUserProfiles() },
                    onEditProfile = { findNavController().navigate(R.id.action_settings_to_user_profile) },
                    onDeleteProfile = { currentProfile?.let { showDeleteProfileConfirmation(it) } },
                    onManageProfiles = { findNavController().navigate(R.id.action_settings_to_user_profile) },
                    onRestartApp = { restartApp() },
                    onResetDatabase = { showResetDatabaseDialog() },
                    onExportData = { Snackbar.make(this, "Export feature coming soon", Snackbar.LENGTH_SHORT).show() },
                    onClearData = { Snackbar.make(this, "Clear data feature coming soon", Snackbar.LENGTH_SHORT).show() },
                    onLanguageChange = { (requireActivity() as MainActivity).changeLanguage(it) },
                    onRegenerateWorkouts = { viewModel.generateWorkoutsForActiveProfile() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadUserProfiles()
    }
    
    override fun onPause() {
        super.onPause()
        cleanupVoiceCommandManager()
    }

    private fun updateProfileSetting(updatedProfile: UserProfile) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.updateProfile(updatedProfile)
                // Handle special side effects
                if (updatedProfile.voiceCommands) {
                    if (voiceCommandManager?.checkMicrophonePermission() == true) {
                        initializeVoiceCommandManager()
                    } else {
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                } else {
                    cleanupVoiceCommandManager()
                }
            } catch (e: Exception) {
                Log.w("SettingsFragment", "Failed to save profile setting: ${e.message}")
            }
        }
    }

    private fun updateHealthSync(profile: UserProfile, enabled: Boolean) {
        if (enabled) {
            if (healthConnectManager.isHealthConnectAvailable()) {
                viewLifecycleOwner.lifecycleScope.launch {
                    if (healthConnectManager.hasAllPermissions()) {
                        viewModel.updateProfile(profile.copy(healthSyncEnabled = true))
                    } else {
                        healthPermissionLauncher.launch(healthConnectManager.permissions)
                    }
                }
            } else {
                Snackbar.make(requireView(), R.string.health_connect_not_installed, Snackbar.LENGTH_LONG).show()
            }
        } else {
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.updateProfile(profile.copy(healthSyncEnabled = false))
            }
        }
    }

    private fun showResetDatabaseDialog() {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.reset_database_title))
            .setMessage(getString(R.string.reset_database_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ -> resetDatabase() }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }
    
    private fun resetDatabase() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                com.miamo.core5.model.Core5Database.closeDatabase()
                requireContext().deleteDatabase("core5_database")
                Snackbar.make(requireView(), getString(R.string.database_reset_success), Snackbar.LENGTH_LONG).show()
                kotlinx.coroutines.delay(2000)
                restartApp()
            } catch (e: Exception) {
                Snackbar.make(requireView(), getString(R.string.database_reset_error, e.message), Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun showDeleteProfileConfirmation(profile: UserProfile) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Delete Profile")
            .setMessage("Are you sure you want to delete the profile '${profile.name}'?")
            .setPositiveButton("Delete") { _, _ -> viewModel.deleteProfile(profile) }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun restartApp() {
        val intent = requireActivity().intent
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        requireActivity().finish()
        startActivity(intent)
    }
    
    private fun initializeVoiceCommandManager() {
        if (voiceCommandManager == null) {
            voiceCommandManager = VoiceCommandManager(requireContext())
            voiceCommandManager?.initialize()
        }
        voiceCommandManager?.setVoiceCommandsEnabled(true)
    }
    
    private fun cleanupVoiceCommandManager() {
        voiceCommandManager?.setVoiceCommandsEnabled(false)
        voiceCommandManager?.cleanup()
        voiceCommandManager = null
    }
    
    private fun enableVoiceCommands(profile: UserProfile) {
        updateProfileSetting(profile.copy(voiceCommands = true))
        initializeVoiceCommandManager()
    }
    
    private fun disableVoiceCommands(profile: UserProfile) {
        updateProfileSetting(profile.copy(voiceCommands = false))
        cleanupVoiceCommandManager()
    }
}
