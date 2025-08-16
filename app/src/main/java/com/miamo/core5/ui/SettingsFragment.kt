package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.google.android.material.card.MaterialCardView
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textview.MaterialTextView
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.button.MaterialButton
import androidx.navigation.fragment.findNavController
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile
import com.miamo.core5.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import android.widget.AutoCompleteTextView
import android.widget.ArrayAdapter
import android.widget.AdapterView

@AndroidEntryPoint
class SettingsFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    private var currentProfile: UserProfile? = null
    
    // Store switch references to avoid repeated findViewById calls
    private lateinit var pocketCountingSwitch: SwitchMaterial
    private lateinit var voiceCommandsSwitch: SwitchMaterial
    private lateinit var progressPhotosSwitch: SwitchMaterial
    private lateinit var achievementsSwitch: SwitchMaterial
    
    // UI elements for profile management
    private lateinit var profileNameText: MaterialTextView
    private lateinit var noProfileCard: MaterialCardView
    private lateinit var settingsContent: View
    private lateinit var profileDropdown: AutoCompleteTextView
    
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
            
            // Check database health after a short delay
            view.postDelayed({
                checkDatabaseHealth()
            }, 1000)
            
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Error in onViewCreated: ${e.message}", e)
            showErrorMessage("Failed to initialize settings: ${e.message}")
        }
    }
    
    private fun initializeViews(view: View) {
        // Get switch references - updated to match new layout
        pocketCountingSwitch = view.findViewById(R.id.switch_pocket_counting)
        voiceCommandsSwitch = view.findViewById(R.id.switch_voice_commands)
        progressPhotosSwitch = view.findViewById(R.id.switch_progress_photos)
        achievementsSwitch = view.findViewById(R.id.switch_achievements)
        
        // Get other UI elements
        profileNameText = view.findViewById(R.id.text_profile_name)
        noProfileCard = view.findViewById(R.id.card_no_profile)
        settingsContent = view.findViewById(R.id.settings_content)
        profileDropdown = view.findViewById(R.id.profile_dropdown)
        
        // Initially hide settings content until profile is loaded
        settingsContent.visibility = View.GONE
        noProfileCard.visibility = View.VISIBLE
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                android.util.Log.d("SettingsFragment", "Setting up active profile observer")
                viewModel.activeProfile.collect { profile ->
                    android.util.Log.d("SettingsFragment", "Active profile updated: ${profile?.name ?: "null"}")
                    currentProfile = profile
                    if (profile != null) {
                        showSettingsContent(profile)
                    } else {
                        showNoProfileMessage()
                    }
                }
            } catch (e: Exception) {
                // Only log actual errors, not cancellation
                if (e.message?.contains("cancelled", ignoreCase = true) != true) {
                    android.util.Log.e("SettingsFragment", "Error collecting active profile: ${e.message}", e)
                    showErrorMessage("Error loading profile: ${e.message}")
                }
            }
        }
        
        // Also observe user profiles to check if any exist
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                android.util.Log.d("SettingsFragment", "Setting up user profiles observer")
                viewModel.userProfiles.collect { profiles ->
                    android.util.Log.d("SettingsFragment", "User profiles updated: ${profiles.size} profiles")
                    if (profiles.isEmpty()) {
                        android.util.Log.d("SettingsFragment", "No profiles found, showing no profile message")
                        showNoProfileMessage()
                    }
                }
            } catch (e: Exception) {
                if (e.message?.contains("cancelled", ignoreCase = true) != true) {
                    android.util.Log.e("SettingsFragment", "Error collecting user profiles: ${e.message}", e)
                }
            }
        }
    }
    
    private fun setupSettings() {
        // Ensure profiles are loaded
        viewModel.loadUserProfiles()
        
        // Setup profile dropdown
        setupProfileDropdown()
        
        // Pocket Counting Switch
        pocketCountingSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateAutoCounting(profile.id, isChecked)
                
                val message = if (isChecked) "Pocket counting enabled" else "Pocket counting disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Voice Commands Switch
        voiceCommandsSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateVoiceCommands(profile.id, isChecked)
                
                val message = if (isChecked) "Voice commands enabled" else "Voice commands disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Progress Photos Switch
        progressPhotosSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateProgressPhotos(profile.id, isChecked)
                
                val message = if (isChecked) "Progress photos enabled" else "Progress photos disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Achievements Switch
        achievementsSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateAchievements(profile.id, isChecked)
                
                val message = if (isChecked) "Achievements enabled" else "Achievements disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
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
                android.util.Log.e("SettingsFragment", "Navigation to calibration failed: ${e.message}", e)
            }
        }
        
        // Create Profile Button
        view?.findViewById<MaterialButton>(R.id.button_create_profile)?.setOnClickListener {
            try {
                // Navigate to user profile fragment to create a profile
                findNavController().navigate(R.id.action_settings_to_user_profile)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Please create a profile first", Snackbar.LENGTH_SHORT).show()
                android.util.Log.e("SettingsFragment", "Navigation to user profile failed: ${e.message}", e)
            }
        }
        
        // Test Settings Button
        view?.findViewById<MaterialButton>(R.id.button_test_settings)?.setOnClickListener {
            testSettingsPersistence()
        }
    }
    
    private fun showNoProfileMessage() {
        noProfileCard.visibility = View.VISIBLE
        settingsContent.visibility = View.GONE
        profileNameText.text = "No Profile Found"
        
        // Add a refresh button to manually trigger profile loading
        view?.findViewById<MaterialButton>(R.id.button_refresh)?.setOnClickListener {
            refreshProfileData()
        }
    }
    
    private fun showSettingsContent(profile: UserProfile) {
        noProfileCard.visibility = View.GONE
        settingsContent.visibility = View.VISIBLE
        
        // Update profile name display
        profileNameText.text = "Settings for ${profile.name}"
        
        // Update profile dropdown to show current selection
        updateProfileDropdownSelection(profile)
        
        // Update switch states
        updateSettingsUI(profile)
    }
    
    private fun updateSettingsUI(profile: UserProfile?) {
        profile?.let {
            android.util.Log.d("SettingsFragment", "=== UPDATING SETTINGS UI ===")
            android.util.Log.d("SettingsFragment", "Profile: ${it.name} (ID: ${it.id})")
            android.util.Log.d("SettingsFragment", "Settings:")
            android.util.Log.d("SettingsFragment", "  - enableAchievements: ${it.enableAchievements}")
            android.util.Log.d("SettingsFragment", "  - enableAutoCounting: ${it.enableAutoCounting}")
            android.util.Log.d("SettingsFragment", "  - enableVoiceCommands: ${it.enableVoiceCommands}")
            android.util.Log.d("SettingsFragment", "  - enableProgressPhotos: ${it.enableProgressPhotos}")
            android.util.Log.d("SettingsFragment", "  - isActive: ${it.isActive}")
            
            // Temporarily disable listeners to prevent feedback loops
            disableSwitchListeners()
            
            // Update switch states
            pocketCountingSwitch.isChecked = it.enableAutoCounting
            voiceCommandsSwitch.isChecked = it.enableVoiceCommands
            progressPhotosSwitch.isChecked = it.enableProgressPhotos
            achievementsSwitch.isChecked = it.enableAchievements
            
            // Re-enable listeners after a short delay to ensure UI is stable
            pocketCountingSwitch.post {
                enableSwitchListeners()
            }
        }
    }
    
    private fun disableSwitchListeners() {
        pocketCountingSwitch.setOnCheckedChangeListener(null)
        voiceCommandsSwitch.setOnCheckedChangeListener(null)
        progressPhotosSwitch.setOnCheckedChangeListener(null)
        achievementsSwitch.setOnCheckedChangeListener(null)
    }
    
    private fun enableSwitchListeners() {
        // Pocket Counting Switch
        pocketCountingSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateAutoCounting(profile.id, isChecked)
                
                val message = if (isChecked) "Pocket counting enabled" else "Pocket counting disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
                
                // Refresh the UI to show the updated setting
                refreshSettingsUI()
            }
        }
        
        // Voice Commands Switch
        voiceCommandsSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateVoiceCommands(profile.id, isChecked)
                
                val message = if (isChecked) "Voice commands enabled" else "Voice commands disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
                
                // Refresh the UI to show the updated setting
                refreshSettingsUI()
            }
        }
        
        // Progress Photos Switch
        progressPhotosSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateProgressPhotos(profile.id, isChecked)
                
                val message = if (isChecked) "Progress photos enabled" else "Progress photos disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
                
                // Refresh the UI to show the updated setting
                refreshSettingsUI()
            }
        }
        
        // Achievements Switch
        achievementsSwitch.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                viewModel.updateAchievements(profile.id, isChecked)
                
                val message = if (isChecked) "Achievements enabled" else "Achievements disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
                
                // Refresh the UI to show the updated setting
                refreshSettingsUI()
            }
        }
    }
    
    private fun refreshSettingsUI() {
        // Refresh the settings UI after a short delay to allow the database update to complete
        view?.postDelayed({
            try {
                currentProfile?.let { profile ->
                    // Temporarily disable listeners to prevent feedback loops
                    disableSwitchListeners()
                    
                    // Update switch states from the current profile
                    pocketCountingSwitch.isChecked = profile.enableAutoCounting
                    voiceCommandsSwitch.isChecked = profile.enableVoiceCommands
                    progressPhotosSwitch.isChecked = profile.enableProgressPhotos
                    achievementsSwitch.isChecked = profile.enableAchievements
                    
                    // Re-enable listeners
                    enableSwitchListeners()
                    
                    android.util.Log.d("SettingsFragment", "Settings UI refreshed: achievements=${profile.enableAchievements}")
                }
            } catch (e: Exception) {
                android.util.Log.e("SettingsFragment", "Error refreshing settings UI: ${e.message}", e)
            }
        }, 500) // 500ms delay to allow database update to complete
    }
    
    private fun showErrorMessage(message: String) {
        Snackbar.make(requireView(), message, Snackbar.LENGTH_LONG).show()
    }
    
    private fun refreshProfileData() {
        try {
            android.util.Log.d("SettingsFragment", "Manually refreshing profile data")
            // Force a refresh by triggering the ViewModel to reload data
            viewModel.loadUserProfiles()
            viewModel.loadActiveProfile()
            
            // Show a message to the user
            Snackbar.make(requireView(), "Refreshing profile data...", Snackbar.LENGTH_SHORT).show()
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Error refreshing profile data: ${e.message}", e)
            showErrorMessage("Failed to refresh profile data: ${e.message}")
        }
    }

    private fun checkDatabaseHealth() {
        try {
            android.util.Log.d("SettingsFragment", "Checking database health...")
            
            // Check if we have any profiles
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    val profileCount = viewModel.userProfiles.first().size
                    android.util.Log.d("SettingsFragment", "Database health check: Found $profileCount profiles")
                    
                    if (profileCount == 0) {
                        android.util.Log.w("SettingsFragment", "No profiles found in database, this might indicate a database issue")
                        showErrorMessage("No user profiles found. Please create a profile first.")
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SettingsFragment", "Database health check failed: ${e.message}", e)
                    showErrorMessage("Database connection issue: ${e.message}")
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Error during database health check: ${e.message}", e)
        }
    }

    private fun testSettingsPersistence() {
        currentProfile?.let { profile ->
            android.util.Log.d("SettingsFragment", "=== TESTING SETTINGS PERSISTENCE ===")
            android.util.Log.d("SettingsFragment", "Current profile: ${profile.name} (ID: ${profile.id})")
            android.util.Log.d("SettingsFragment", "Current settings:")
            android.util.Log.d("SettingsFragment", "  - enableAchievements: ${profile.enableAchievements}")
            android.util.Log.d("SettingsFragment", "  - enableAutoCounting: ${profile.enableAutoCounting}")
            android.util.Log.d("SettingsFragment", "  - enableVoiceCommands: ${profile.enableVoiceCommands}")
            android.util.Log.d("SettingsFragment", "  - enableProgressPhotos: ${profile.enableProgressPhotos}")
            
            // Test saving a setting
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    // Toggle achievements setting
                    val newValue = !profile.enableAchievements
                    android.util.Log.d("SettingsFragment", "Testing: Setting enableAchievements to $newValue")
                    
                    viewModel.updateAchievements(profile.id, newValue)
                    
                    // Wait a bit for the update to complete
                    kotlinx.coroutines.delay(1000)
                    
                    // Refresh profile data
                    viewModel.loadActiveProfile()
                    
                    // Check if the setting was saved
                    val updatedProfile = viewModel.activeProfile.value
                    android.util.Log.d("SettingsFragment", "After update: enableAchievements=${updatedProfile?.enableAchievements}")
                    
                    if (updatedProfile?.enableAchievements == newValue) {
                        android.util.Log.d("SettingsFragment", "SUCCESS: Setting was saved correctly!")
                        Snackbar.make(requireView(), "Settings persistence test: SUCCESS", Snackbar.LENGTH_LONG).show()
                    } else {
                        android.util.Log.e("SettingsFragment", "FAILED: Setting was not saved correctly!")
                        Snackbar.make(requireView(), "Settings persistence test: FAILED", Snackbar.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("SettingsFragment", "Error testing settings persistence: ${e.message}", e)
                    Snackbar.make(requireView(), "Settings test error: ${e.message}", Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }
    
    private fun setupProfileDropdown() {
        try {
            android.util.Log.d("SettingsFragment", "Setting up profile dropdown...")
            
            // Observe user profiles to populate the dropdown
            viewLifecycleOwner.lifecycleScope.launch {
                viewModel.userProfiles.collect { profiles ->
                    android.util.Log.d("SettingsFragment", "Profile dropdown: Received ${profiles.size} profiles")
                    profiles.forEach { profile ->
                        android.util.Log.d("SettingsFragment", "Profile: ${profile.name} (ID: ${profile.id})")
                    }
                    
                    if (profiles.isNotEmpty()) {
                        // Create adapter for the dropdown
                        val profileNames = profiles.map { it.name }
                        android.util.Log.d("SettingsFragment", "Profile names: $profileNames")
                        
                        val adapter = ArrayAdapter(
                            requireContext(),
                            android.R.layout.simple_dropdown_item_1line,
                            profileNames
                        )
                        
                        profileDropdown.setAdapter(adapter)
                        android.util.Log.d("SettingsFragment", "Adapter set for profile dropdown")
                        
                        // Set current profile if available
                        currentProfile?.let { profile ->
                            val index = profiles.indexOfFirst { it.id == profile.id }
                            android.util.Log.d("SettingsFragment", "Current profile index: $index")
                            if (index >= 0) {
                                profileDropdown.setText(profile.name, false)
                                android.util.Log.d("SettingsFragment", "Set dropdown text to: ${profile.name}")
                            }
                        }
                        
                        // Handle profile selection
                        profileDropdown.setOnItemClickListener { _, _, position, _ ->
                            android.util.Log.d("SettingsFragment", "Profile selected at position: $position")
                            val selectedProfile = profiles[position]
                            android.util.Log.d("SettingsFragment", "Selected profile: ${selectedProfile.name} (ID: ${selectedProfile.id})")
                            
                            if (selectedProfile.id != currentProfile?.id) {
                                android.util.Log.d("SettingsFragment", "Switching to profile: ${selectedProfile.name}")
                                viewModel.switchToProfile(selectedProfile.id)
                                Snackbar.make(requireView(), "Switched to profile: ${selectedProfile.name}", Snackbar.LENGTH_SHORT).show()
                            } else {
                                android.util.Log.d("SettingsFragment", "Profile already active, no need to switch")
                            }
                        }
                        
                        // Also handle text changes as a fallback
                        profileDropdown.setOnFocusChangeListener { _, hasFocus ->
                            if (hasFocus) {
                                android.util.Log.d("SettingsFragment", "Profile dropdown focused, showing dropdown")
                                profileDropdown.showDropDown()
                            }
                        }
                        
                        // Make dropdown clickable and show dropdown on click
                        profileDropdown.setOnClickListener {
                            android.util.Log.d("SettingsFragment", "Profile dropdown clicked, showing dropdown")
                            profileDropdown.showDropDown()
                        }
                        
                        // Test if dropdown can be shown programmatically
                        profileDropdown.post {
                            try {
                                android.util.Log.d("SettingsFragment", "Testing dropdown show...")
                                profileDropdown.showDropDown()
                                android.util.Log.d("SettingsFragment", "Dropdown show test successful")
                            } catch (e: Exception) {
                                android.util.Log.e("SettingsFragment", "Dropdown show test failed: ${e.message}", e)
                            }
                        }
                        
                        android.util.Log.d("SettingsFragment", "Profile dropdown setup complete")
                    } else {
                        android.util.Log.w("SettingsFragment", "No profiles available for dropdown")
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Error setting up profile dropdown: ${e.message}", e)
        }
    }
    
    private fun updateProfileDropdownSelection(profile: UserProfile) {
        try {
            // Update the dropdown to show the current profile
            profileDropdown.setText(profile.name, false)
        } catch (e: Exception) {
            android.util.Log.e("SettingsFragment", "Error updating profile dropdown selection: ${e.message}", e)
        }
    }
}
