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
import com.miamo.core5.util.HealthConnectManager
import androidx.health.connect.client.PermissionController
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
import javax.inject.Inject

@AndroidEntryPoint
class SettingsFragment : BaseFragment() {
    
    @Inject
    lateinit var healthConnectManager: HealthConnectManager

    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    private var currentProfile: UserProfile? = null
    
    // Store switch references to avoid repeated findViewById calls
    private var pocketCountingSwitch: SwitchMaterial? = null
    private var voiceCommandsSwitch: SwitchMaterial? = null
    private var progressPhotosSwitch: SwitchMaterial? = null
    private var achievementsSwitch: SwitchMaterial? = null
    private var healthSyncSwitch: SwitchMaterial? = null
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
    
    // Permission launcher for health connect
    private val healthPermissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        viewLifecycleOwner.lifecycleScope.launch {
            if (granted.containsAll(healthConnectManager.permissions)) {
                currentProfile?.let { updateHealthSync(it, true) }
            } else {
                healthSyncSwitch?.isChecked = false
                Snackbar.make(requireView(), "Health permissions not fully granted", Snackbar.LENGTH_LONG).show()
            }
        }
    }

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
            // Get switch references
            pocketCountingSwitch = view.findViewById(R.id.switch_pocket_counting)
            voiceCommandsSwitch = view.findViewById(R.id.switch_voice_commands)
            progressPhotosSwitch = view.findViewById(R.id.switch_progress_photos)
            achievementsSwitch = view.findViewById(R.id.switch_achievements)
            healthSyncSwitch = view.findViewById(R.id.switch_health_sync)
            workoutReminderSwitch = view.findViewById<SwitchMaterial>(R.id.switch_notifications)
            reminderTimeButton = view.findViewById<MaterialButton>(R.id.button_reminder_time)
            
            // Get other UI elements
            profileNameText = view.findViewById(R.id.text_profile_name)
            noProfileCard = view.findViewById(R.id.layout_no_profile)
            settingsContent = view.findViewById(R.id.settings_content)

            
            // Initialize language dropdown
            languageSpinner = view.findViewById(R.id.language_spinner)
            
            // Initialize profile management buttons
            editProfileButton = view.findViewById(R.id.button_edit_profile)
            deleteProfileButton = view.findViewById(R.id.button_delete_profile)
            manageProfilesButton = view.findViewById(R.id.button_manage_profiles)
            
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
                        val sharedPrefs = requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
                        val lastSelectedProfileId = sharedPrefs.getLong("last_selected_profile_id", -1L)
                        
                        if (lastSelectedProfileId != -1L && profiles.any { it.id == lastSelectedProfileId }) {
                            val profileToLoad = profiles.find { it.id == lastSelectedProfileId }
                            profileToLoad?.let { profile -> loadSelectedProfile(profile) }
                        } else {
                            val firstProfile = profiles.first()
                            loadSelectedProfile(firstProfile)
                        }
                    }
                }
            } catch (e: Exception) {
                if (e.message?.contains("cancelled", ignoreCase = true) == false) {
                    Log.w("SettingsFragment", "Error in user profiles observer: ${e.message}", e)
                }
            }
        }
    }
    
    private fun setupSettings() {
        // Theme setting removal handled by layout refresh
        setupLanguageSpinner()
        
        view?.findViewById<MaterialButton>(R.id.button_restart_app)?.setOnClickListener {
            restartApp()
        }
        
        view?.findViewById<MaterialButton>(R.id.button_reset_database)?.setOnClickListener {
            showResetDatabaseDialog()
        }
        
        enableSwitchListeners()
        
        view?.findViewById<MaterialButton>(R.id.button_calibrate)?.setOnClickListener {
            try {
                findNavController().navigate(R.id.action_settings_to_calibration)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Calibration feature coming soon", Snackbar.LENGTH_SHORT).show()
            }
        }
        
        view?.findViewById<MaterialButton>(R.id.button_create_profile)?.setOnClickListener {
            try {
                findNavController().navigate(R.id.action_settings_to_user_profile)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Please create a profile first", Snackbar.LENGTH_SHORT).show()
            }
        }
        
        view?.findViewById<MaterialButton>(R.id.button_refresh)?.setOnClickListener {
            refreshProfileData()
        }
    }
    
    private fun setupProfileManagementButtons() {
        editProfileButton?.setOnClickListener {
            try {
                findNavController().navigate(R.id.action_settings_to_user_profile)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Failed to open profile editor", Snackbar.LENGTH_LONG).show()
            }
        }
        
        manageProfilesButton?.setOnClickListener {
            try {
                findNavController().navigate(R.id.action_settings_to_user_profile)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Failed to open profile management", Snackbar.LENGTH_LONG).show()
            }
        }
        
        deleteProfileButton?.setOnClickListener {
            currentProfile?.let { profile ->
                showDeleteProfileConfirmation(profile)
            } ?: run {
                Snackbar.make(requireView(), "No profile selected to delete", Snackbar.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun setupButtonListeners() {
        setupProfileManagementButtons()
    }
    
    private fun showNoProfileMessage() {
        noProfileCard?.visibility = View.VISIBLE
        settingsContent?.visibility = View.GONE
        editProfileButton?.isEnabled = false
        deleteProfileButton?.isEnabled = false
        manageProfilesButton?.isEnabled = false
    }
    
    private fun showSettingsContent(profile: UserProfile) {
        noProfileCard?.visibility = View.GONE
        settingsContent?.visibility = View.VISIBLE
        profileNameText?.text = getString(R.string.settings_for_profile, profile.name)
        editProfileButton?.isEnabled = true
        deleteProfileButton?.isEnabled = true
        manageProfilesButton?.isEnabled = true
        updateSettingsUI(profile)
    }
    
    private fun updateSettingsUI(profile: UserProfile?) {
        profile?.let {
            disableSwitchListeners()
            pocketCountingSwitch?.isChecked = it.pocketCounting
            voiceCommandsSwitch?.isChecked = it.voiceCommands
            progressPhotosSwitch?.isChecked = it.progressPhotos
            achievementsSwitch?.isChecked = it.achievements
            healthSyncSwitch?.isChecked = it.healthSyncEnabled
            workoutReminderSwitch?.isChecked = it.workoutReminderEnabled
            reminderTimeButton?.text = it.workoutReminderTime
            reminderTimeButton?.visibility = if (it.workoutReminderEnabled) View.VISIBLE else View.GONE
            
            if (it.voiceCommands) {
                initializeVoiceCommandManager()
            }
            enableSwitchListeners()
        }
    }
    
    private fun disableSwitchListeners() {
        pocketCountingSwitch?.setOnCheckedChangeListener(null)
        voiceCommandsSwitch?.setOnCheckedChangeListener(null)
        progressPhotosSwitch?.setOnCheckedChangeListener(null)
        achievementsSwitch?.setOnCheckedChangeListener(null)
        healthSyncSwitch?.setOnCheckedChangeListener(null)
        workoutReminderSwitch?.setOnCheckedChangeListener(null)
    }
    
    private fun enableSwitchListeners() {
        pocketCountingSwitch?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                updateProfileSetting(profile.copy(pocketCounting = isChecked))
            }
        }
        
        voiceCommandsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile ?: return@setOnCheckedChangeListener
            if (isChecked) {
                if (voiceCommandManager?.checkMicrophonePermission() == true) {
                    enableVoiceCommands(profile)
                } else {
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            } else {
                disableVoiceCommands(profile)
            }
        }
        
        progressPhotosSwitch?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                updateProfileSetting(profile.copy(progressPhotos = isChecked))
            }
        }
        
        achievementsSwitch?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                updateProfileSetting(profile.copy(achievements = isChecked))
            }
        }

        healthSyncSwitch?.setOnCheckedChangeListener { _, isChecked ->
            val profile = currentProfile ?: return@setOnCheckedChangeListener
            if (isChecked) {
                if (healthConnectManager.isHealthConnectAvailable()) {
                    viewLifecycleOwner.lifecycleScope.launch {
                        if (healthConnectManager.hasAllPermissions()) {
                            updateHealthSync(profile, true)
                        } else {
                            requestHealthPermissions()
                        }
                    }
                } else {
                    Snackbar.make(requireView(), R.string.health_connect_not_installed, Snackbar.LENGTH_LONG).show()
                    healthSyncSwitch?.isChecked = false
                }
            } else {
                updateHealthSync(profile, false)
            }
        }

        workoutReminderSwitch?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                val updatedProfile = profile.copy(workoutReminderEnabled = isChecked)
                reminderTimeButton?.visibility = if (isChecked) View.VISIBLE else View.GONE
                if (isChecked) {
                    com.miamo.core5.util.ReminderScheduler.scheduleReminder(requireContext(), profile.workoutReminderTime)
                } else {
                    com.miamo.core5.util.ReminderScheduler.cancelReminder(requireContext())
                }
                updateProfileSetting(updatedProfile)
            }
        }
    }

    private fun updateProfileSetting(updatedProfile: UserProfile) {
        currentProfile = updatedProfile
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.updateProfile(updatedProfile)
            } catch (e: Exception) {
                Log.w("SettingsFragment", "Failed to save profile setting: ${e.message}")
                refreshSettingsUI()
            }
        }
    }

    private fun updateHealthSync(profile: UserProfile, enabled: Boolean) {
        val updatedProfile = profile.copy(healthSyncEnabled = enabled)
        currentProfile = updatedProfile
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.updateProfile(updatedProfile)
                val messageId = if (enabled) R.string.health_sync_enabled else R.string.health_sync_disabled
                Snackbar.make(requireView(), messageId, Snackbar.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("SettingsFragment", "Failed to update health sync", e)
                refreshSettingsUI()
            }
        }
    }

    private fun requestHealthPermissions() {
        healthPermissionLauncher.launch(healthConnectManager.permissions)
    }
    
    private fun refreshSettingsUI() {
        updateSettingsUI(currentProfile)
    }
    
    private fun showErrorMessage(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }
    
    private fun refreshProfileData() {
        viewModel.loadUserProfiles()
        Snackbar.make(requireView(), "Loading profiles...", Snackbar.LENGTH_SHORT).show()
    }

    private fun checkDatabaseHealth() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val profileCount = viewModel.userProfiles.value.size
                if (profileCount == 0) {
                    showErrorMessage("No user profiles found. Please create a profile first.")
                }
            } catch (e: Exception) {
                showErrorMessage("Database connection issue: ${e.message}")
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

    private fun loadSelectedProfile(profile: UserProfile) {
        currentProfile = profile
        showSettingsContent(profile)
        val sharedPrefs = requireContext().getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        sharedPrefs.edit().putLong("last_selected_profile_id", profile.id).apply()
    }
    
    private fun setupLanguageSpinner() {
        if (languageSpinner == null) return
        val supportedLanguages = LanguageManager.getSupportedLanguages()
        val languageNames = supportedLanguages.map { it.second }
        val languageCodes = supportedLanguages.map { it.first }
        val adapter = ArrayAdapter(requireContext(), R.layout.item_language_spinner, languageNames)
        adapter.setDropDownViewResource(R.layout.item_language_spinner_dropdown)
        languageSpinner?.adapter = adapter
        val currentLanguageIndex = languageCodes.indexOf(LanguageManager.getCurrentLanguage(requireContext()))
        if (currentLanguageIndex >= 0) languageSpinner?.setSelection(currentLanguageIndex)
        
        languageSpinner?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val selectedLanguageCode = languageCodes[position]
                if (selectedLanguageCode != LanguageManager.getCurrentLanguage(requireContext())) {
                    (requireActivity() as MainActivity).changeLanguage(selectedLanguageCode)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }
    
    private fun showDeleteProfileConfirmation(profile: UserProfile) {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle("Delete Profile")
            .setMessage("Are you sure you want to delete the profile '${profile.name}'?")
            .setPositiveButton("Delete") { _, _ -> deleteProfile(profile) }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun deleteProfile(profile: UserProfile) {
        viewModel.deleteProfile(profile)
        Snackbar.make(requireView(), "Profile deleted", Snackbar.LENGTH_SHORT).show()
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
        if (voiceCommandManager?.checkMicrophonePermission() == true) {
            voiceCommandManager?.setVoiceCommandsEnabled(true)
        }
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
