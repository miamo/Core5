package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.recyclerview.widget.DiffUtil
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textview.MaterialTextView
import com.miamo.core5.R
import android.widget.ImageView
import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.WorkoutLevel
import com.miamo.core5.model.MemoryProfile
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UserProfileFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by viewModels()
    private lateinit var profileAdapter: UserProfileAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_user_profile, container, false)
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        try {
            setupRecyclerView()
            setupObservers()
            setupButtons()
        } catch (e: Exception) {
            android.util.Log.e("UserProfileFragment", "Error in onViewCreated: ${e.message}", e)
            // Show error message to user
            Snackbar.make(view, "Failed to initialize profiles: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }
    
    private fun setupRecyclerView() {
        val recyclerView = view?.findViewById<RecyclerView>(R.id.recycler_profiles)
        profileAdapter = UserProfileAdapter(
            onProfileClick = { profile -> viewModel.switchToProfile(profile.id) },
            onProfileEdit = { profile -> showEditProfileDialog(profile) },
            onProfileDelete = { profile -> showDeleteProfileDialog(profile) }
        )
        
        recyclerView?.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = profileAdapter
        }
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.userProfiles.collect { profiles ->
                    profileAdapter.submitList(profiles)
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileFragment", "Error collecting user profiles: ${e.message}", e)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.activeProfile.collect { activeProfile ->
                    profileAdapter.setActiveProfile(activeProfile?.id)
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileFragment", "Error collecting active profile: ${e.message}", e)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                viewModel.errorMessage.collect { errorMessage ->
                    errorMessage?.let {
                        Snackbar.make(requireView(), it, Snackbar.LENGTH_LONG).show()
                        viewModel.clearError()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("UserProfileFragment", "Error collecting error messages: ${e.message}", e)
            }
        }
    }
    
    private fun setupButtons() {
        view?.findViewById<MaterialButton>(R.id.button_add_profile)?.setOnClickListener {
            showAddProfileDialog()
        }
    }
    
    private fun showAddProfileDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_profile, null)
        val nameEditText = dialogView.findViewById<EditText>(R.id.edit_text_name)
        val ageEditText = dialogView.findViewById<EditText>(R.id.edit_text_age)
        val weightEditText = dialogView.findViewById<EditText>(R.id.edit_text_weight)
        val heightEditText = dialogView.findViewById<EditText>(R.id.edit_text_height)
        val workoutLevelSpinner = dialogView.findViewById<Spinner>(R.id.spinner_workout_level)
        val memoryProfileSpinner = dialogView.findViewById<Spinner>(R.id.spinner_memory_profile)
        
        // Setup spinners
        val workoutLevels = viewModel.getWorkoutLevels()
        val memoryProfiles = viewModel.getMemoryProfiles()
        
        workoutLevelSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            workoutLevels.map { it.name }
        )
        
        memoryProfileSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            memoryProfiles.map { it.displayName }
        )
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add New Profile")
            .setView(dialogView)
            .setPositiveButton("Create") { _, _ ->
                val name = nameEditText.text.toString()
                if (name.isNotBlank()) {
                    val age = ageEditText.text.toString().toIntOrNull() ?: 25
                    val weight = weightEditText.text.toString().toFloatOrNull() ?: 70.0f
                    val height = heightEditText.text.toString().toFloatOrNull() ?: 170.0f
                    val workoutLevel = workoutLevels[workoutLevelSpinner.selectedItemPosition]
                    val memoryProfile = memoryProfiles[memoryProfileSpinner.selectedItemPosition]
                    
                    val newProfile = UserProfile(
                        name = name,
                        age = age,
                        weight = weight,
                        height = height,
                        workoutLevel = workoutLevel,
                        preferredWorkoutDuration = 30,
                        restTimeBetweenExercises = 60,
                        targetWorkoutsPerWeek = 3,
                        favoriteExercises = emptyList(),
                        avoidExercises = emptyList(),
                        memoryProfile = memoryProfile,
                        personalRecords = emptyMap(),
                        weeklyGoal = 3,
                        currentStreak = 0
                    )
                    
                    viewModel.updateProfile(newProfile)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showEditProfileDialog(profile: UserProfile) {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_edit_profile, null)
        val nameEditText = dialogView.findViewById<EditText>(R.id.edit_text_name)
        val ageEditText = dialogView.findViewById<EditText>(R.id.edit_text_age)
        val weightEditText = dialogView.findViewById<EditText>(R.id.edit_text_weight)
        val heightEditText = dialogView.findViewById<EditText>(R.id.edit_text_height)
        val workoutLevelSpinner = dialogView.findViewById<Spinner>(R.id.spinner_workout_level)
        val memoryProfileSpinner = dialogView.findViewById<Spinner>(R.id.spinner_memory_profile)
        
        // Pre-fill current values
        nameEditText.setText(profile.name)
        ageEditText.setText(profile.age.toString())
        weightEditText.setText(profile.weight.toString())
        heightEditText.setText(profile.height.toString())
        
        // Setup spinners
        val workoutLevels = viewModel.getWorkoutLevels()
        val memoryProfiles = viewModel.getMemoryProfiles()
        
        workoutLevelSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            workoutLevels.map { it.name }
        )
        
        memoryProfileSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            memoryProfiles.map { it.displayName }
        )
        
        // Set current selections
        workoutLevelSpinner.setSelection(workoutLevels.indexOf(profile.workoutLevel))
        memoryProfileSpinner.setSelection(memoryProfiles.indexOf(profile.memoryProfile))
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Profile")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = nameEditText.text.toString()
                if (name.isNotBlank()) {
                    val age = ageEditText.text.toString().toIntOrNull() ?: profile.age
                    val weight = weightEditText.text.toString().toFloatOrNull() ?: profile.weight
                    val height = heightEditText.text.toString().toFloatOrNull() ?: profile.height
                    val workoutLevel = workoutLevels[workoutLevelSpinner.selectedItemPosition]
                    val memoryProfile = memoryProfiles[memoryProfileSpinner.selectedItemPosition]
                    
                    val updatedProfile = profile.copy(
                        name = name,
                        age = age,
                        weight = weight,
                        height = height,
                        workoutLevel = workoutLevel,
                        memoryProfile = memoryProfile,
                        lastUpdated = System.currentTimeMillis()
                    )
                    
                    viewModel.updateProfile(updatedProfile)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun showDeleteProfileDialog(profile: UserProfile) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete Profile")
            .setMessage("Are you sure you want to delete ${profile.name}'s profile? This action cannot be undone.")
            .setPositiveButton("Delete") { _, _ ->
                viewModel.deleteProfile(profile)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}

// Adapter for user profiles
class UserProfileAdapter(
    private val onProfileClick: (UserProfile) -> Unit,
    private val onProfileEdit: (UserProfile) -> Unit,
    private val onProfileDelete: (UserProfile) -> Unit
) : androidx.recyclerview.widget.ListAdapter<UserProfile, UserProfileAdapter.ProfileViewHolder>(ProfileDiffCallback()) {
    
    private var activeProfileId: Long? = null
    
    fun setActiveProfile(profileId: Long?) {
        activeProfileId = profileId
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProfileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user_profile, parent, false)
        return ProfileViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ProfileViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ProfileViewHolder(itemView: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        private val nameTextView: MaterialTextView = itemView.findViewById(R.id.text_profile_name)
        private val detailsTextView: MaterialTextView = itemView.findViewById(R.id.text_profile_details)
        private val activeIndicator: MaterialCardView = itemView.findViewById(R.id.card_active_indicator)
        private val editButton: MaterialButton = itemView.findViewById(R.id.button_edit)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.button_delete)
        
        fun bind(profile: UserProfile) {
            nameTextView.text = profile.name
            detailsTextView.text = buildString {
                append("Age: ${profile.age} • ")
                append("Level: ${profile.workoutLevel.name} • ")
                append("Streak: ${profile.currentStreak}")
            }
            
            // Show active indicator
            activeIndicator.visibility = if (profile.id == activeProfileId) View.VISIBLE else View.GONE
            
            // Setup click listeners
            itemView.setOnClickListener { onProfileClick(profile) }
            editButton.setOnClickListener { onProfileEdit(profile) }
            deleteButton.setOnClickListener { onProfileDelete(profile) }
        }
    }
    
    class ProfileDiffCallback : androidx.recyclerview.widget.DiffUtil.ItemCallback<UserProfile>() {
        override fun areItemsTheSame(oldItem: UserProfile, newItem: UserProfile): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: UserProfile, newItem: UserProfile): Boolean {
            return oldItem == newItem
        }
    }
}
