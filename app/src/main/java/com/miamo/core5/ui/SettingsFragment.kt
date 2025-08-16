package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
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

@AndroidEntryPoint
class SettingsFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    private var currentProfile: UserProfile? = null
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupObservers()
        setupSettings()
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.activeProfile.collect { profile ->
                    currentProfile = profile
                    updateSettingsUI(profile)
                }
            } catch (e: Exception) {
                // Only log actual errors, not cancellation
                if (e.message?.contains("cancelled", ignoreCase = true) != true) {
                    android.util.Log.e("SettingsFragment", "Error collecting active profile: ${e.message}", e)
                }
            }
        }
    }
    
    private fun setupSettings() {
        // Pocket Counting Switch
        view?.findViewById<SwitchMaterial>(R.id.switch_pocket_counting)?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                val updatedProfile = profile.copy(
                    enableAutoCounting = isChecked,
                    lastUpdated = System.currentTimeMillis()
                )
                viewModel.updateProfile(updatedProfile)
                
                val message = if (isChecked) "Pocket counting enabled" else "Pocket counting disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Voice Commands Switch
        view?.findViewById<SwitchMaterial>(R.id.switch_voice_commands)?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                val updatedProfile = profile.copy(
                    enableVoiceCommands = isChecked,
                    lastUpdated = System.currentTimeMillis()
                )
                viewModel.updateProfile(updatedProfile)
                
                val message = if (isChecked) "Voice commands enabled" else "Voice commands disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Progress Photos Switch
        view?.findViewById<SwitchMaterial>(R.id.switch_progress_photos)?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                val updatedProfile = profile.copy(
                    enableProgressPhotos = isChecked,
                    lastUpdated = System.currentTimeMillis()
                )
                viewModel.updateProfile(updatedProfile)
                
                val message = if (isChecked) "Progress photos enabled" else "Progress photos disabled"
                Snackbar.make(requireView(), message, Snackbar.LENGTH_SHORT).show()
            }
        }
        
        // Achievements Switch
        view?.findViewById<SwitchMaterial>(R.id.switch_achievements)?.setOnCheckedChangeListener { _, isChecked ->
            currentProfile?.let { profile ->
                val updatedProfile = profile.copy(
                    enableAchievements = isChecked,
                    lastUpdated = System.currentTimeMillis()
                )
                viewModel.updateProfile(updatedProfile)
                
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
    }
    
    private fun updateSettingsUI(profile: UserProfile?) {
        profile?.let {
            view?.findViewById<SwitchMaterial>(R.id.switch_pocket_counting)?.isChecked = it.enableAutoCounting
            view?.findViewById<SwitchMaterial>(R.id.switch_voice_commands)?.isChecked = it.enableVoiceCommands
            view?.findViewById<SwitchMaterial>(R.id.switch_progress_photos)?.isChecked = it.enableProgressPhotos
            view?.findViewById<SwitchMaterial>(R.id.switch_achievements)?.isChecked = it.enableAchievements
            
            // Update profile name display
            view?.findViewById<MaterialTextView>(R.id.text_profile_name)?.text = "Settings for ${it.name}"
        }
    }
}
