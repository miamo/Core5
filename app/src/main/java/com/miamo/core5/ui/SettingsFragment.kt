package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textview.MaterialTextView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputLayout
import androidx.navigation.fragment.findNavController
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile
import com.miamo.core5.MainActivity
import com.miamo.core5.util.LanguageManager
import com.miamo.core5.service.VoiceCommandManager
import dagger.hilt.android.AndroidEntryPoint
import android.widget.AutoCompleteTextView
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.TextView
import android.content.Context
import android.content.Intent
import android.util.Log
import android.Manifest

@AndroidEntryPoint
class SettingsFragment : BaseFragment() {
    
    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    private var currentProfile: UserProfile? = null
    
    // Store switch references to avoid repeated findViewById calls
    private var pocketCountingSwitch: SwitchMaterial? = null
    private var voiceCommandsSwitch: SwitchMaterial? = null
    private var progressPhotosSwitch: SwitchMaterial? = null
    private var achievementsSwitch: SwitchMaterial? = null
    private var workoutReminderSwitch: SwitchMaterial? = null
    private var reminderTimeButton: MaterialButton? = null
    
    // UI elements for profile management
    private var profileNameText: MaterialTextView? = null
    private var noProfileCard: MaterialCardView? = null
    private var settingsContent: View? = null
    private var editProfileButton: MaterialButton? = null
    private var deleteProfileButton: MaterialButton? = null
    private var manageProfilesButton: MaterialButton? = null


    private var languageSpinner: android.widget.Spinner? = null
    
    // Voice Command Manager
    private var voiceCommandManager: VoiceCommandManager? = null
    
    // Permission launcher for microphone
    private val audioPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            Log.d("SettingsFragment", "Microphone permission granted via launcher.")
            // Permission granted, now proceed to enable voice commands fully
            currentProfile?.let { profile ->
                enableVoiceCommands(profile) // This will update profile & VCM
            }
            view?.let { Snackbar.make(it, "Microphone permission granted. Voice commands enabled!", Snackbar.LENGTH_SHORT).show() }
        } else {
            Log.w("SettingsFragment", "Microphone permission denied via launcher.")
            view?.let { Snackbar.make(it, "Microphone permission required for voice commands.", Snackbar.LENGTH_LONG).show() }
            
            // Explicitly disable the feature in the profile and VCM if permission is denied
            currentProfile?.let { profile ->
                if (profile.voiceCommands) { // If it was previously true
                    disableVoiceCommands(profile) // This updates profile & VCM
                }
            }
            // Ensure the switch reflects the denied state
            voiceCommandsSwitch?.isChecked = false
        }
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            initializeViews(view)
            setupObservers()
            setupSettings()
            Log.d("SettingsFragment", "About to call setupButtonListeners()")
            setupButtonListeners()
            Log.d("SettingsFragment", "setupButtonListeners() completed")
            
            // Check database health after a short delay
            view.postDelayed({
                checkDatabaseHealth()
            }, 1000)
            
        } catch (e: Exception) {
            showErrorMessage("Failed to initialize settings: ${e.message}")
        }
    }
    
    override fun onResume() {
        super.onResume()
        
        try {
            // Refresh profiles when returning to this fragment
            viewModel.loadUserProfiles()
        } catch (e: Exception) {
            // Silent fail for profile refresh
        }
    }
    
    override fun onPause() {
        super.onPause()
        // Clean up any pending operations when fragment is paused
        try {
            // Stop any ongoing operations
            cleanupVoiceCommandManager()
        } catch (e: Exception) {
            Log.w("SettingsFragment", "Error during pause cleanup: ${e.message}")
        }
    }
    
    private fun initializeViews(view: View) {
        try {
            // Get switch references - updated to match new layout
            pocketCountingSwitch = view.findViewById(R.id.switch_pocket_counting)
                ?: throw IllegalStateException("switch_pocket_counting not found in layout")
            voiceCommandsSwitch = view.findViewById(R.id.switch_voice_commands)
                ?: throw IllegalStateException("switch_voice_commands not found in layout")
            progressPhotosSwitch = view.findViewById(R.id.switch_progress_photos)
                ?: throw IllegalStateException("switch_progress_photos not found in layout")
            achievementsSwitch = view.findViewById(R.id.switch_achievements)
                ?: throw IllegalStateException("switch_achievements not found in layout")
            workoutReminderSwitch = view.findViewById<SwitchMaterial>(R.id.switch_notifications)
            reminderTimeButton = view.findViewById<MaterialButton>(R.id.button_reminder_time)
            
            // Get other UI elements
            profileNameText = view.findViewById(R.id.text_profile_name)
                ?: throw IllegalStateException("text_profile_name not found in layout")
            noProfileCard = view.findViewById(R.id.layout_no_profile)
                ?: throw IllegalStateException("layout_no_profile not found in layout")
            settingsContent = view.findViewById(R.id.settings_content)
                ?: throw IllegalStateException("settings_content not found in layout")

            
            // Initialize language dropdown
            try {
                languageSpinner = view.findViewById(R.id.language_spinner)
                    ?: throw IllegalStateException("language_spinner not found in layout")

            } catch (e: Exception) {
                // Log language spinner initialization errors
                Log.w("SettingsFragment", "Failed to initialize language spinner: ${e.message}", e)
            }
            
            // Initialize profile management buttons
            editProfileButton = view.findViewById(R.id.button_edit_profile)
            deleteProfileButton = view.findViewById(R.id.button_delete_profile)
            manageProfilesButton = view.findViewById(R.id.button_manage_profiles)
            
            // Debug logging
            Log.d("SettingsFragment", "Button initialization - Edit: ${editProfileButton != null}, Delete: ${deleteProfileButton != null}, Manage: ${manageProfilesButton != null}")
            
            // Initially hide settings content until profile is loaded
            settingsContent?.visibility = View.GONE
            noProfileCard?.visibility = View.VISIBLE
            
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Failed to initialize views: ${e.message}", e)
            throw IllegalStateException("Failed to initialize settings views: ${e.message}", e)
        }
    }
    
    private fun setupObservers() {
        // Observe user profiles changes
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                
                viewModel.userProfiles.collect { profiles ->
                    
                    if (profiles.isEmpty()) {
                        
                        showNoProfileMessage()
                    } else {
                        // Check if there's a previously selected profile
                        val sharedPrefs = requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
                        val lastSelectedProfileId = sharedPrefs.getLong("last_selected_profile_id", -1L)
                        
                        if (lastSelectedProfileId != -1L && profiles.any { it.id == lastSelectedProfileId }) {
                            // Load the previously selected profile automatically
                            val profileToLoad = profiles.find { it.id == lastSelectedProfileId }
                            profileToLoad?.let { profile ->
                                
                                loadSelectedProfile(profile)
                            }
                        } else {
                            // Auto-load the first profile instead of forcing a selection
                            val firstProfile = profiles.first()
                            loadSelectedProfile(firstProfile)
                        }
                    }
                }
            } catch (e: Exception) {
                if (e.message?.contains("cancelled", ignoreCase = true) == false) {
                    // Log non-cancellation errors for debugging
                    Log.w("SettingsFragment", "Error in user profiles observer: ${e.message}", e)
                }
            }
        }
        
        // Also observe when returning from other fragments
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    // Refresh profiles when fragment becomes visible
                    viewModel.loadUserProfiles()
                }
            } catch (e: Exception) {
                // Only log non-cancellation errors
                if (e.message?.contains("Job was cancelled") != true) {
                    Log.w("SettingsFragment", "Failed to refresh profiles: ${e.message}", e)
                }
            }
        }
    }
    
    private fun setupSettings() {
        // Ensure profiles are loaded
        viewModel.loadUserProfiles()
        
        // Load and setup theme setting
        loadThemeSetting()
        
        // Setup language spinner
        setupLanguageSpinner()
        
        // Setup restart app button
        view?.findViewById<MaterialButton>(R.id.button_restart_app)?.setOnClickListener {
            restartApp()
        }
        
        // Setup reset database button for migration issues
        view?.findViewById<MaterialButton>(R.id.button_reset_database)?.setOnClickListener {
            showResetDatabaseDialog()
        }
        
        // Debug: Check switch status
        Log.d("SettingsFragment", "Pocket counting switch initialized: ${pocketCountingSwitch?.isClickable}, ${pocketCountingSwitch?.isFocusable}, ${pocketCountingSwitch?.isEnabled}")
        
        // Force refresh settings UI
        refreshSettingsUI()
        

        
        // Pocket Counting Switch
        pocketCountingSwitch?.let { switch ->
            // Ensure switch is clickable and focusable
            switch.isClickable = true
            switch.isFocusable = true
            switch.isEnabled = true
            
            switch.setOnCheckedChangeListener { _, isChecked ->
                Log.d("SettingsFragment", "Pocket counting switch changed to: $isChecked")
                
                val profile = currentProfile
                if (profile != null) {
                    // Update profile with new setting
                    val updatedProfile = profile.copy(pocketCounting = isChecked)
                    currentProfile = updatedProfile
                    
                    // Save to database
                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            viewModel.updateProfile(updatedProfile)
                            val pocketMessage = if (isChecked) "Pocket counting enabled for ${profile.name}" else "Pocket counting disabled for ${profile.name}"
                            Snackbar.make(requireView(), pocketMessage, Snackbar.LENGTH_SHORT).show()
                            Log.d("SettingsFragment", "Pocket counting setting saved successfully")
                        } catch (e: Exception) {
                            Log.e("SettingsFragment", "Failed to save pocket counting setting: ${e.message}", e)
                            Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                            // Revert the switch if save failed
                            switch.isChecked = !isChecked
                        }
                    }
                } else {
                    Log.w("SettingsFragment", "No profile selected for pocket counting switch")
                    Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                    switch.isChecked = !isChecked
                }
            }
            
            // Add click listener as backup
            switch.setOnClickListener {
                Log.d("SettingsFragment", "Pocket counting switch clicked")
                // The OnCheckedChangeListener should handle the state change
            }
        }
        
        // Voice Commands Switch
        voiceCommandsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                if (isChecked) {
                    // Check microphone permission before enabling
                    if (voiceCommandManager?.checkMicrophonePermission() == true) {
                        enableVoiceCommands(profile)
                    } else {
                        // Request permission
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        // Don't update the switch yet, wait for permission result
                        return@setOnCheckedChangeListener
                    }
                } else {
                    disableVoiceCommands(profile)
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                voiceCommandsSwitch?.isChecked = !isChecked
            }
        }
        
        // Progress Photos Switch
        progressPhotosSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                // Update profile with new setting while preserving all other settings
                val updatedProfile = profile.copy(
                    pocketCounting = profile.pocketCounting,
                    voiceCommands = profile.voiceCommands,
                    progressPhotos = isChecked,
                    achievements = profile.achievements
                )
                currentProfile = updatedProfile
                
                // Save to database
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.updateProfile(updatedProfile)
                        val photoMessage = if (isChecked) "Progress photos enabled for ${profile.name}" else "Progress photos disabled for ${profile.name}"
                        Snackbar.make(requireView(), photoMessage, Snackbar.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.w("SettingsFragment", "Failed to save progress photos setting: ${e.message}", e)
                        Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                        // Revert the switch if save failed
                        progressPhotosSwitch?.isChecked = !isChecked
                    }
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                progressPhotosSwitch?.isChecked = !isChecked
            }
        }
        
        // Achievements Switch
        achievementsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                // Update profile with new setting while preserving all other settings
                val updatedProfile = profile.copy(
                    pocketCounting = profile.pocketCounting,
                    voiceCommands = profile.voiceCommands,
                    progressPhotos = profile.progressPhotos,
                    achievements = isChecked
                )
                currentProfile = updatedProfile
                
                // Save to database
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.updateProfile(updatedProfile)
                        val achievementMessage = if (isChecked) "Achievements enabled for ${profile.name}" else "Achievements disabled for ${profile.name}"
                        Snackbar.make(requireView(), achievementMessage, Snackbar.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.w("SettingsFragment", "Failed to save achievements setting: ${e.message}", e)
                        Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                        // Revert the switch if save failed
                        achievementsSwitch?.isChecked = !isChecked
                    }
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                achievementsSwitch?.isChecked = !isChecked
            }
        }
        
        // Calibrate Button
        view?.findViewById<MaterialButton>(R.id.button_calibrate)?.setOnClickListener {
            // Navigate to calibration fragment
            try {
                findNavController().navigate(R.id.action_settings_to_calibration)
            } catch (e: Exception) {
                // If navigation fails, show a message
                Snackbar.make(requireView(), "Calibration feature coming soon", Snackbar.LENGTH_SHORT).show()
                
            }
        }
        
        // Create Profile Button
        view?.findViewById<MaterialButton>(R.id.button_create_profile)?.setOnClickListener {
            try {
                // Navigate to user profile fragment to create a profile
                findNavController().navigate(R.id.action_settings_to_user_profile)
            } catch (e: Exception) {
                // Log navigation errors and show user-friendly message
                Log.w("SettingsFragment", "Failed to navigate to user profile: ${e.message}", e)
                Snackbar.make(requireView(), "Please create a profile first", Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Add a button to refresh profiles
        view?.findViewById<MaterialButton>(R.id.button_refresh)?.setOnClickListener {
            
            viewModel.userProfiles.value.let { profiles ->
                if (profiles.isNotEmpty()) {
                    if (currentProfile == null) {
                        loadSelectedProfile(profiles.first())
                    } else {
                        refreshSettingsUI()
                        Snackbar.make(requireView(), "Profile settings refreshed", Snackbar.LENGTH_SHORT).show()
                    }
                } else {
                    Snackbar.make(requireView(), "No profiles available", Snackbar.LENGTH_SHORT).show()
                }
            }
        }
        


        
        // Note: Additional summary buttons can be added to the layout file if needed
        // For now, we'll use the existing functionality
    }
    
    private fun setupProfileManagementButtons() {
        // Edit Profile Button
        Log.d("SettingsFragment", "Setting up edit profile button click listener")
        Log.d("SettingsFragment", "Edit button enabled state: ${editProfileButton?.isEnabled}")
        editProfileButton?.setOnClickListener {
            Log.d("SettingsFragment", "EDIT PROFILE BUTTON CLICKED!")
            try {
                // For testing: Just navigate to user profile management
                Log.d("SettingsFragment", "Attempting to navigate to user profile")
                findNavController().navigate(R.id.action_settings_to_user_profile)
                Log.d("SettingsFragment", "Successfully navigated to user profile")
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Failed to navigate to user profile", e)
                Snackbar.make(requireView(), "Failed to open profile editor: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }
        Log.d("SettingsFragment", "Edit profile button click listener set up: ${editProfileButton?.hasOnClickListeners()}")
        
        // Manage Profiles Button
        Log.d("SettingsFragment", "Setting up manage profiles button click listener")
        Log.d("SettingsFragment", "Manage button enabled state: ${manageProfilesButton?.isEnabled}")
        manageProfilesButton?.setOnClickListener {
            Log.d("SettingsFragment", "MANAGE PROFILES BUTTON CLICKED!")
            try {
                Log.d("SettingsFragment", "Attempting to navigate to user profile management")
                findNavController().navigate(R.id.action_settings_to_user_profile)
                Log.d("SettingsFragment", "Successfully navigated to user profile management")
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Failed to navigate to user profile management", e)
                Snackbar.make(requireView(), "Failed to open profile management: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }
        Log.d("SettingsFragment", "Manage profiles button click listener set up: ${manageProfilesButton?.hasOnClickListeners()}")
        
        // Delete Profile Button
        deleteProfileButton?.setOnClickListener {
            currentProfile?.let { profile ->
                showDeleteProfileConfirmation(profile)
            } ?: run {
                Snackbar.make(requireView(), "No profile selected to delete", Snackbar.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupButtonListeners() {
        // Call the profile management button setup
        setupProfileManagementButtons()
        

    }
    
    private fun showNoProfileMessage() {
        noProfileCard?.visibility = View.VISIBLE
        settingsContent?.visibility = View.GONE
        
        // Disable profile management buttons when no profile is selected
        editProfileButton?.isEnabled = false
        deleteProfileButton?.isEnabled = false
        manageProfilesButton?.isEnabled = false
        
        // The message text is already set in the layout XML
        // We just need to ensure the refresh button is set up
        
        // Add a refresh button to manually trigger profile loading
        view?.findViewById<MaterialButton>(R.id.button_refresh)?.setOnClickListener {
            refreshProfileData()
        }
    }
    
    private fun showProfileSelectionMessage() {
        noProfileCard?.visibility = View.VISIBLE
        settingsContent?.visibility = View.GONE
        
        // Disable profile management buttons when no profile is selected
        editProfileButton?.isEnabled = false
        deleteProfileButton?.isEnabled = false
        manageProfilesButton?.isEnabled = false
        
        // Note: The message text is already set in the layout XML
        // We don't need to change it here since the layout handles the text
        
        // Add a refresh button to manually trigger profile loading
        view?.findViewById<MaterialButton>(R.id.button_refresh)?.setOnClickListener {
            refreshProfileData()
        }
        
        // Show profile dropdown if profiles exist
        viewModel.userProfiles.value.let { profiles ->
            if (profiles.isNotEmpty()) {
                // Also show a simple profile selection list as fallback
                showSimpleProfileSelection(profiles)
                
                // Show a hint that profiles are available
                Snackbar.make(requireView(), "${profiles.size} profile(s) available. Select one to continue.", Snackbar.LENGTH_LONG).show()
            }
        }
    }
    
    private fun showSettingsContent(profile: UserProfile) {
        noProfileCard?.visibility = View.GONE
        settingsContent?.visibility = View.VISIBLE
        
        // Update profile name display
        profileNameText?.text = getString(R.string.settings_for_profile, profile.name)
        
        // Enable profile management buttons
        editProfileButton?.isEnabled = true
        deleteProfileButton?.isEnabled = true
        manageProfilesButton?.isEnabled = true
        
        // Ensure buttons are visible and clickable
        editProfileButton?.visibility = View.VISIBLE
        deleteProfileButton?.visibility = View.VISIBLE
        manageProfilesButton?.visibility = View.VISIBLE
        
        // Debug logging for button states
        Log.d("SettingsFragment", "Buttons enabled - Edit: ${editProfileButton?.isEnabled}, Delete: ${deleteProfileButton?.isEnabled}, Manage: ${manageProfilesButton?.isEnabled}")
        Log.d("SettingsFragment", "Buttons visible - Edit: ${editProfileButton?.visibility}, Delete: ${deleteProfileButton?.visibility}, Manage: ${manageProfilesButton?.visibility}")
        
        // Ensure button listeners are properly set up when profile is loaded
        setupProfileManagementButtons()
        
        // Update switch states
        updateSettingsUI(profile)
    }
    
    private fun updateSettingsUI(profile: UserProfile?) {
        profile?.let {
            // Temporarily disable listeners to prevent feedback loops
            disableSwitchListeners()
            
            // Update switch states with actual profile values
            pocketCountingSwitch?.let { switch ->
                switch.isChecked = it.pocketCounting
                switch.isClickable = true
                switch.isFocusable = true
                switch.isEnabled = true
            }
            
            voiceCommandsSwitch?.isChecked = it.voiceCommands
            progressPhotosSwitch?.isChecked = it.progressPhotos
            achievementsSwitch?.isChecked = it.achievements
            workoutReminderSwitch?.isChecked = it.workoutReminderEnabled
            reminderTimeButton?.text = it.workoutReminderTime
            reminderTimeButton?.visibility = if (it.workoutReminderEnabled) View.VISIBLE else View.GONE
            
            // Initialize Voice Command Manager if enabled
            if (it.voiceCommands) {
                initializeVoiceCommandManager()
            }
            
            // Re-enable listeners after a short delay to ensure UI is stable
            pocketCountingSwitch?.post {
                enableSwitchListeners()
            }
        }
    }
    

    
    private fun disableSwitchListeners() {
        pocketCountingSwitch?.setOnCheckedChangeListener(null)
        voiceCommandsSwitch?.setOnCheckedChangeListener(null)
        progressPhotosSwitch?.setOnCheckedChangeListener(null)
        achievementsSwitch?.setOnCheckedChangeListener(null)
        workoutReminderSwitch?.setOnCheckedChangeListener(null)
    }
    
    private fun enableSwitchListeners() {
        // Pocket Counting Switch
        pocketCountingSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                // Update profile with new setting while preserving all other settings
                val updatedProfile = profile.copy(
                    pocketCounting = isChecked,
                    voiceCommands = profile.voiceCommands,
                    progressPhotos = profile.progressPhotos,
                    achievements = profile.achievements
                )
                currentProfile = updatedProfile
                
                // Save to database
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.updateProfile(updatedProfile)
                        val pocketMessage = if (isChecked) "Pocket counting enabled for ${profile.name}" else "Pocket counting disabled for ${profile.name}"
                        Snackbar.make(requireView(), pocketMessage, Snackbar.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.w("SettingsFragment", "Failed to save pocket counting setting: ${e.message}", e)
                        Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                        // Revert the switch if save failed
                        pocketCountingSwitch?.isChecked = !isChecked
                    }
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                pocketCountingSwitch?.isChecked = !isChecked
            }
        }
        
        // Voice Commands Switch
        voiceCommandsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                if (isChecked) {
                    // Check microphone permission before enabling
                    if (voiceCommandManager?.checkMicrophonePermission() == true) {
                        enableVoiceCommands(profile)
                    } else {
                        // Request permission
                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        // Don't update the switch yet, wait for permission result
                        return@setOnCheckedChangeListener
                    }
                } else {
                    disableVoiceCommands(profile)
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                voiceCommandsSwitch?.isChecked = !isChecked
            }
        }
        
        // Progress Photos Switch
        progressPhotosSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                // Update profile with new setting
                val updatedProfile = profile.copy(progressPhotos = isChecked)
                currentProfile = updatedProfile
                
                // Save to database
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.updateProfile(updatedProfile)
                        val photoMessage = if (isChecked) "Progress photos enabled for ${profile.name}" else "Progress photos disabled for ${profile.name}"
                        Snackbar.make(requireView(), photoMessage, Snackbar.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.w("SettingsFragment", "Failed to save progress photos setting: ${e.message}", e)
                        Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                        // Revert the switch if save failed
                        progressPhotosSwitch?.isChecked = !isChecked
                    }
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                progressPhotosSwitch?.isChecked = !isChecked
            }
        }
        
        // Achievements Switch
        achievementsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                // Update profile with new setting
                val updatedProfile = profile.copy(achievements = isChecked)
                currentProfile = updatedProfile
                
                // Save to database
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        viewModel.updateProfile(updatedProfile)
                        val achievementMessage = if (isChecked) "Achievements enabled for ${profile.name}" else "Achievements disabled for ${profile.name}"
                        Snackbar.make(requireView(), achievementMessage, Snackbar.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Log.w("SettingsFragment", "Failed to save achievements setting: ${e.message}", e)
                        Snackbar.make(requireView(), "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show()
                        // Revert the switch if save failed
                        achievementsSwitch?.isChecked = !isChecked
                    }
                }
            } else {
                Snackbar.make(requireView(), "No profile selected. Please create or select a profile first.", Snackbar.LENGTH_SHORT).show()
                achievementsSwitch?.isChecked = !isChecked
            }
        }

        // Workout Reminder Switch
        workoutReminderSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile
            if (profile != null) {
                val updatedProfile = profile.copy(workoutReminderEnabled = isChecked)
                currentProfile = updatedProfile
                
                reminderTimeButton?.visibility = if (isChecked) View.VISIBLE else View.GONE
                
                if (isChecked) {
                    com.miamo.core5.util.ReminderScheduler.scheduleReminder(requireContext(), profile.workoutReminderTime)
                } else {
                    com.miamo.core5.util.ReminderScheduler.cancelReminder(requireContext())
                }
                
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.updateProfile(updatedProfile)
                }
            }
        }

        // Reminder Time Button
        reminderTimeButton?.setOnClickListener {
            val profile = currentProfile ?: return@setOnClickListener
            val timeParts = profile.workoutReminderTime.split(":")
            val hour = timeParts[0].toInt()
            val minute = timeParts[1].toInt()

            android.app.TimePickerDialog(requireContext(), { _, selectedHour, selectedMinute ->
                val newTime = String.format(java.util.Locale.getDefault(), "%02d:%02d", selectedHour, selectedMinute)
                reminderTimeButton?.text = newTime
                
                val updatedProfile = profile.copy(workoutReminderTime = newTime)
                currentProfile = updatedProfile
                
                com.miamo.core5.util.ReminderScheduler.scheduleReminder(requireContext(), newTime)
                
                viewLifecycleOwner.lifecycleScope.launch {
                    viewModel.updateProfile(updatedProfile)
                }
            }, hour, minute, true).show()
        }
    }
    
    private fun refreshSettingsUI() {
        try {
            currentProfile?.let { profile ->
                Log.d("SettingsFragment", "Refreshing UI for profile: ${profile.name}")
                
                updateSettingsUI(profile)
                
                // Update button states
                editProfileButton?.isEnabled = true
                deleteProfileButton?.isEnabled = true
                manageProfilesButton?.isEnabled = true
                
                Log.d("SettingsFragment", "Settings UI refreshed successfully")
            } ?: run {
                // No profile selected, disable switches
                Log.w("SettingsFragment", "No profile selected, disabling switches")
                disableSwitchListeners()
                
                pocketCountingSwitch?.isChecked = false
                voiceCommandsSwitch?.isChecked = false
                progressPhotosSwitch?.isChecked = false
                achievementsSwitch?.isChecked = false
                workoutReminderSwitch?.isChecked = false
                reminderTimeButton?.visibility = View.GONE
                
                // Disable buttons
                editProfileButton?.isEnabled = false
                deleteProfileButton?.isEnabled = false
                manageProfilesButton?.isEnabled = false
                
                Log.d("SettingsFragment", "No profile selected, switches disabled")
            }
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Error refreshing settings UI: ${e.message}", e)
        }
    }
    
    private fun showErrorMessage(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }
    
    private fun refreshProfileData() {
        try {
            
            // Force a refresh by triggering the ViewModel to reload data
            viewModel.loadUserProfiles()
            // Don't automatically load active profile - let user choose
            // viewModel.loadActiveProfile()
            
            // Show a message to the user
            Snackbar.make(requireView(), "Loading profiles...", Snackbar.LENGTH_SHORT).show()
        } catch (e: Exception) {
            
            showErrorMessage("Error loading profiles: ${e.message}")
        }
    }

    private fun checkDatabaseHealth() {
        try {
            
            
            // Check if we have any profiles
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val profileCount = viewModel.userProfiles.first().size
                    
                    
                    if (profileCount == 0) {
                        
                        showErrorMessage("No user profiles found. Please create a profile first.")
                    }
                } catch (e: Exception) {
                    
                    showErrorMessage("Database connection issue: ${e.message}")
                }
            }
        } catch (e: Exception) {
            
        }
    }


    

    


    private fun showResetDatabaseDialog() {
        val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
        builder.setTitle(getString(R.string.reset_database_title))
            .setMessage(getString(R.string.reset_database_message))
            .setPositiveButton(getString(R.string.yes)) { _, _ ->
                resetDatabase()
            }
            .setNegativeButton(getString(R.string.no), null)
            .show()
    }
    
    private fun resetDatabase() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Close current database
                com.miamo.core5.model.Core5Database.closeDatabase()
                
                // Delete database file
                requireContext().deleteDatabase("core5_database")
                
                // Show success message
                Snackbar.make(requireView(), getString(R.string.database_reset_success), Snackbar.LENGTH_LONG).show()
                
                // Restart app after delay
                kotlinx.coroutines.delay(2000)
                restartApp()
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Failed to reset database: ${e.message}", e)
                Snackbar.make(requireView(), getString(R.string.database_reset_error, e.message), Snackbar.LENGTH_LONG).show()
            }
        }
    }
    
    private fun showProfileSelectionDialog(settingName: String, isChecked: Boolean, onProfileSelected: (profileId: Long) -> Unit) {
        val profiles = viewModel.userProfiles.value
        if (profiles.isEmpty()) {
            Snackbar.make(requireView(), "No profiles found. Please create a profile first.", Snackbar.LENGTH_LONG).show()
            return
        }

        val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Select Profile for $settingName")
        
        // Count how many profiles would be affected
        val profilesToAffect = profiles.filter {
            when (settingName) {
                "Pocket Counting" -> false
                "Voice Commands" -> false
                "Progress Photos" -> false
                "Achievements" -> false
                else -> false
            }
        }
        
        val message = "Which profile would you like to apply this setting to?\n\n" +
                     "Setting: ${if (isChecked) "Enable" else "Disable"} $settingName\n" +
                     "Profiles that would change: ${profilesToAffect.size}/${profiles.size}"
        
        // Add warning if multiple profiles would be affected
        if (profilesToAffect.size > 1) {
            val warningMessage = message + "\n\n⚠️ Warning: This setting change would affect ${profilesToAffect.size} profiles. Consider using 'Apply to All Profiles' for consistency."
            builder.setMessage(warningMessage)
        } else {
            builder.setMessage(message)
        }

        // Create a custom layout for better profile selection
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_profile_selection, null)
        val recyclerView = dialogView.findViewById<androidx.recyclerview.widget.RecyclerView>(R.id.recycler_profiles)
        
        // Create adapter for profile selection with setting state
        val profileAdapter = ProfileSelectionAdapter(profiles, settingName, isChecked) { selectedProfile ->
            // Check if the setting is already in the desired state
            val currentSettingState = when (settingName) {
                "Pocket Counting" -> false
                "Voice Commands" -> false
                "Progress Photos" -> false
                "Achievements" -> false
                else -> false
            }
            
            if (currentSettingState == isChecked) {
                // Setting is already in the desired state
                val statusMessage = "$settingName is already ${if (isChecked) "enabled" else "disabled"} for ${selectedProfile.name}"
                Snackbar.make(requireView(), statusMessage, Snackbar.LENGTH_SHORT).show()
            } else {
                // Show confirmation dialog before applying the setting
                showConfirmationDialog(settingName, isChecked, selectedProfile) {
                    onProfileSelected(selectedProfile.id)
                }
            }
        }
        
        recyclerView.layoutManager = androidx.recyclerview.widget.LinearLayoutManager(context)
        recyclerView.adapter = profileAdapter
        
        builder.setView(dialogView)
        
        // Add "Apply to All Profiles" option
        builder.setPositiveButton("Apply to All Profiles") { _, _ ->
            // Show confirmation for applying to all profiles
            showApplyToAllConfirmation(settingName, isChecked, profiles)
        }
        
        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }

        builder.show()
    }

    private fun showConfirmationDialog(settingName: String, isChecked: Boolean, selectedProfile: UserProfile, onConfirm: () -> Unit) {
        val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Confirm Setting Application")
        
        // Show what the current setting is and what it would change to
        val currentSettingState = when (settingName) {
            "Pocket Counting" -> false
            "Voice Commands" -> false
            "Progress Photos" -> false
            "Achievements" -> false
            else -> false
        }
        
        val message = "Are you sure you want to change $settingName for the profile '${selectedProfile.name}'?\n\n" +
                     "Current: ${if (currentSettingState) "Enabled" else "Disabled"}\n" +
                     "New: ${if (isChecked) "Enabled" else "Disabled"}"
        
        builder.setMessage(message)
        builder.setPositiveButton("Yes") { _, _ ->
            onConfirm()
        }
        builder.setNegativeButton("No") { dialog, _ ->
            dialog.dismiss()
        }
        builder.show()
    }

    private fun getProfileNameById(profileId: Long): String {
        val profiles = viewModel.userProfiles.value
        val profile = profiles.find { it.id == profileId }
        return profile?.name ?: "Unknown Profile"
    }





    private fun showApplyToAllConfirmation(settingName: String, isChecked: Boolean, profiles: List<UserProfile>) {
        val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
        builder.setTitle("Confirm Apply to All Profiles")
        val profilesToAffect = profiles.filter {
            when (settingName) {
                "Pocket Counting" -> false
                "Voice Commands" -> false
                "Progress Photos" -> false
                "Achievements" -> false
                else -> false
            }
        }.joinToString(", ") { it.name }

        builder.setMessage("Are you sure you want to ${if (isChecked) "enable" else "disable"} $settingName for ALL profiles?\n\nProfiles affected: $profilesToAffect")
        builder.setPositiveButton("Yes") { _, _ ->
            profiles.forEach { _ ->
                when (settingName) {
                    "Pocket Counting" -> { /* Setting updated */ }
                    "Voice Commands" -> { /* Setting updated */ }
                    "Progress Photos" -> { /* Setting updated */ }
                    "Achievements" -> { /* Setting updated */ }
                }
            }
            val message = "${if (isChecked) "Enabled" else "Disabled"} $settingName for all profiles"
            Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
        }
        builder.setNegativeButton("No") { dialog, _ ->
            dialog.dismiss()
        }
        builder.show()
    }






    




    private fun loadThemeSetting() {
        try {
            // Theme setting functionality removed - no longer needed
        } catch (e: Exception) {
            
        }
    }
    
    private fun applyTheme(isDarkTheme: Boolean) {
        try {
            // Get the current activity
            val activity = requireActivity()
            
            // Apply the theme
            if (isDarkTheme) {
                activity.setTheme(R.style.Theme_Core5)
            } else {
                activity.setTheme(R.style.Theme_Core5)
            }
            
            // Recreate the activity to apply theme changes
            activity.recreate()
            
        } catch (e: Exception) {
            
        }
    }
    

    
    private fun loadSelectedProfile(profile: UserProfile) {
        try {
            currentProfile = profile
            Log.d("SettingsFragment", "Profile geladen: ${profile.name}")
            
            // Update UI with profile data and settings
            showSettingsContent(profile)
            
            // Save selected profile ID
            val sharedPrefs = requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            sharedPrefs.edit().putLong("last_selected_profile_id", profile.id).apply()
            
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Fehler beim Laden des Profils: ${e.message}", e)
            Snackbar.make(requireView(), "Failed to load profile settings", Snackbar.LENGTH_SHORT).show()
        }
    }
    
    private fun setupLanguageSpinner() {
        try {
            if (languageSpinner == null) {
                return
            }
            
            // Get supported languages from LanguageManager
            val supportedLanguages = LanguageManager.getSupportedLanguages()
            val languageNames = supportedLanguages.map { it.second }
            val languageCodes = supportedLanguages.map { it.first }
            
            // Create adapter with custom layout for better visibility
            val adapter = ArrayAdapter(requireContext(), R.layout.item_language_spinner, languageNames)
            adapter.setDropDownViewResource(R.layout.item_language_spinner_dropdown)
            
            // Ensure text color is visible and force refresh
            adapter.setNotifyOnChange(true)
            adapter.notifyDataSetChanged()
            languageSpinner?.adapter = adapter
            
            // Load saved language preference
            val currentLanguageCode = LanguageManager.getCurrentLanguage(requireContext())
            val currentLanguageIndex = languageCodes.indexOf(currentLanguageCode)
            val currentLanguage = if (currentLanguageIndex >= 0) currentLanguageIndex else 0
            languageSpinner?.setSelection(currentLanguage)
            
            // Set item selection listener
            languageSpinner?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    val selectedLanguage = languageNames[position]
                    val selectedLanguageCode = languageCodes[position]
                    
                    // Only apply if different from current language
                    if (selectedLanguageCode != LanguageManager.getCurrentLanguage(requireContext())) {
                        Snackbar.make(requireView(), "Language changed to $selectedLanguage", Snackbar.LENGTH_SHORT).show()
                        
                        // Apply language change through MainActivity
                        (requireActivity() as MainActivity).changeLanguage(selectedLanguageCode)
                    }
                }
                
                override fun onNothingSelected(parent: AdapterView<*>?) {
                    // Do nothing
                }
            }

        } catch (e: Exception) {
            // Silent fail for language spinner setup
        }
    }
    

    
    private fun showSimpleProfileSelection(profiles: List<UserProfile>) {
        try {
            // Create a simple dialog to show available profiles
            val profileNames = profiles.map { it.name }
            val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            builder.setTitle("Select a Profile")
            builder.setItems(profileNames.toTypedArray()) { _, which ->
                val selectedProfile = profiles[which]
                
                loadSelectedProfile(selectedProfile)
            }
            builder.setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            
            // Show the dialog
            builder.show()
            
            
        } catch (e: Exception) {
            
        }
    }
    
    private fun showDeleteProfileConfirmation(profile: UserProfile) {
        try {
            val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            builder.setTitle("Delete Profile")
            builder.setMessage("Are you sure you want to delete the profile '${profile.name}'? This action cannot be undone.")
            builder.setPositiveButton("Delete") { _, _ ->
                deleteProfile(profile)
            }
            builder.setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            builder.show()
        } catch (e: Exception) {
            
        }
    }
    
    private fun deleteProfile(profile: UserProfile) {
        try {
            // Remove the profile from the database
            viewModel.deleteProfile(profile)
            
            // Clear the saved profile selection if it was this profile
            val sharedPrefs = requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
            val lastSelectedProfileId = sharedPrefs.getLong("last_selected_profile_id", -1L)
            if (lastSelectedProfileId == profile.id) {
                sharedPrefs.edit().remove("last_selected_profile_id").apply()
                
            }
            
            // Show confirmation
            Snackbar.make(requireView(), "Profile '${profile.name}' deleted", Snackbar.LENGTH_SHORT).show()
            
            // Refresh the UI
            viewModel.loadUserProfiles()
            
        } catch (e: Exception) {
            
            Snackbar.make(requireView(), "Error deleting profile: ${e.message}", Snackbar.LENGTH_SHORT).show()
        }
    }
    
    private fun restartApp() {
        try {
            // Show confirmation dialog
            val builder = androidx.appcompat.app.AlertDialog.Builder(requireContext())
            builder.setTitle(getString(R.string.restart_app_title))
            builder.setMessage(getString(R.string.restart_app_message))
            builder.setPositiveButton(getString(R.string.restart)) { _, _ ->
                // Restart the app by recreating the main activity
                val intent = requireActivity().intent
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
                requireActivity().finish()
                startActivity(intent)
            }
            builder.setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            builder.show()
        } catch (e: Exception) {
            Snackbar.make(requireView(), "Error restarting app: ${e.message}", Snackbar.LENGTH_SHORT).show()
        }
    }
    
    // Voice Command Manager Functions
    private fun initializeVoiceCommandManager() {
        try {
            if (voiceCommandManager == null) {
                voiceCommandManager = VoiceCommandManager(requireContext())
                voiceCommandManager?.initialize()
                
                // Set up voice command callback
                voiceCommandManager?.onVoiceCommand = { command, action ->
                    Log.d("SettingsFragment", "Voice command received: $command -> $action")
                    Snackbar.make(requireView(), "Voice command: $command", Snackbar.LENGTH_SHORT).show()
                }
                
                Log.d("SettingsFragment", "Voice Command Manager initialisiert")
            }
            
            // Check microphone permission first
            if (voiceCommandManager?.checkMicrophonePermission() == true) {
                // Setze den Status basierend auf dem aktuellen Profil
                voiceCommandManager?.setVoiceCommandsEnabled(true)
                Log.d("SettingsFragment", "Voice Commands aktiviert - Mikrofon-Berechtigung vorhanden")
            } else {
                // Request permission if not granted using the fragment's permission launcher
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                Log.d("SettingsFragment", "Mikrofon-Berechtigung angefordert")
            }
            
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Fehler beim Initialisieren des Voice Command Managers: ${e.message}", e)
            Snackbar.make(requireView(), "Voice commands konnten nicht aktiviert werden", Snackbar.LENGTH_SHORT).show()
        }
    }
    
    private fun cleanupVoiceCommandManager() {
        try {
            voiceCommandManager?.setVoiceCommandsEnabled(false)
            voiceCommandManager?.cleanup()
            voiceCommandManager = null
            Log.d("SettingsFragment", "Voice Command Manager aufgeräumt")
        } catch (e: Exception) {
            Log.e("SettingsFragment", "Fehler beim Aufräumen des Voice Command Managers: ${e.message}", e)
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        cleanupVoiceCommandManager()
    }

    private fun enableVoiceCommands(profile: UserProfile) {
        val updatedProfile = profile.copy(voiceCommands = true)
        currentProfile = updatedProfile // Update local copy
        
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.updateProfile(updatedProfile) // Save to DB
                view?.let { Snackbar.make(it, "Voice commands enabled for ${profile.name}", Snackbar.LENGTH_SHORT).show() }
                
                // Now that profile is updated and permission is granted, initialize/enable VCM
                initializeVoiceCommandManager() // This will now correctly set VCM state

            } catch (e: Exception) {
                Log.w("SettingsFragment", "Failed to save voice commands setting: ${e.message}", e)
                view?.let { Snackbar.make(it, "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show() }
                voiceCommandsSwitch?.isChecked = false // Revert switch
                currentProfile = profile.copy(voiceCommands = false) // Revert local profile state
            }
        }
    }
    
    private fun disableVoiceCommands(profile: UserProfile) {
        val updatedProfile = profile.copy(voiceCommands = false)
        currentProfile = updatedProfile // Update local copy
        
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.updateProfile(updatedProfile) // Save to DB
                view?.let { Snackbar.make(it, "Voice commands disabled for ${profile.name}", Snackbar.LENGTH_SHORT).show() }
                
                // Cleanup Voice Command Manager
                cleanupVoiceCommandManager()

            } catch (e: Exception) {
                Log.w("SettingsFragment", "Failed to save voice commands setting: ${e.message}", e)
                view?.let { Snackbar.make(it, "Failed to save setting. Please try again.", Snackbar.LENGTH_SHORT).show() }
                voiceCommandsSwitch?.isChecked = true // Revert switch
                currentProfile = profile.copy(voiceCommands = true) // Revert local profile state
            }
        }
    }


}

// Adapter for profile selection in settings dialog
class ProfileSelectionAdapter(
    private val profiles: List<UserProfile>,
    private val settingName: String,
    private val isChecked: Boolean,
    private val onProfileSelected: (UserProfile) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<ProfileSelectionAdapter.ProfileViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProfileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_1, parent, false)
        return ProfileViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProfileViewHolder, position: Int) {
        holder.bind(profiles[position])
    }

    override fun getItemCount(): Int = profiles.size

    inner class ProfileViewHolder(itemView: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        private val textView: TextView = itemView.findViewById(android.R.id.text1)

        fun bind(profile: UserProfile) {
            val currentSettingState = when (settingName) {
                "Pocket Counting" -> profile.pocketCounting
                "Voice Commands" -> profile.voiceCommands
                "Progress Photos" -> profile.progressPhotos
                "Achievements" -> profile.achievements
                else -> false // Default to false if settingName is unexpected
            }
            
            val activeIndicator = if (profile.isActive == true) " [ACTIVE]" else ""
            val settingState = if (currentSettingState == isChecked) "✓ Already ${if (isChecked) "enabled" else "disabled"}" else "Current: ${if (currentSettingState) "enabled" else "disabled"}"
            
            textView.text = itemView.context.getString(R.string.profile_info_format, profile.name, profile.workoutLevel.name, activeIndicator, settingState)
            
            // Highlight active profiles
            if (profile.isActive == true) {
                textView.setTextColor(itemView.context.getColor(android.R.color.holo_blue_dark))
                textView.textSize = 16f
            } else {
                textView.setTextColor(itemView.context.getColor(android.R.color.black))
                textView.textSize = 14f
            }
            
            textView.setOnClickListener {
                onProfileSelected(profile)
            }
        }
    }
}
