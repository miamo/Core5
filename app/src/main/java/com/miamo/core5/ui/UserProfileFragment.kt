package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textview.MaterialTextView
import com.miamo.core5.R
import com.miamo.core5.model.UserProfile
import com.miamo.core5.model.WorkoutLevel

import com.miamo.core5.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class UserProfileFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
    }
    private lateinit var profileAdapter: UserProfileAdapter
    
    // UI Components
    private lateinit var recyclerView: RecyclerView
    private lateinit var loadingCard: MaterialCardView
    private lateinit var emptyStateCard: MaterialCardView
    private lateinit var addProfileButton: MaterialCardView
    private lateinit var backButton: TextView
    private lateinit var activeProfileCard: MaterialCardView
    private lateinit var activeProfileName: TextView
    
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
            initializeViews(view)
            setupRecyclerView()
            setupClickListeners()
            setupObservers()
            
            // Check if we should edit a specific profile
            arguments?.getLong("profileId", -1L)?.let { profileId ->
                if (profileId != -1L) {
                    view.post {
                        viewModel.userProfiles.value.find { it.id == profileId }?.let { profile ->
                            showEditProfileDialog(profile)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("UserProfileFragment", "Failed to initialize: ${e.message}", e)
            Snackbar.make(view, "Failed to initialize: ${e.message}", Snackbar.LENGTH_LONG).show()
        }
    }
    
    override fun onResume() {
        super.onResume()
        try {
            android.util.Log.d("UserProfileFragment", "onResume: Loading profiles...")
            viewModel.loadUserProfiles()
            
            if (::profileAdapter.isInitialized) {
                val currentList = profileAdapter.currentList
                android.util.Log.d("UserProfileFragment", "onResume: Adapter has ${currentList.size} items")
            }
        } catch (e: Exception) {
            android.util.Log.w("UserProfileFragment", "Failed to load profiles in onResume: ${e.message}", e)
        }
    }
    
    private fun initializeViews(view: View) {
        recyclerView = view.findViewById(R.id.recyclerProfiles)
        loadingCard = view.findViewById(R.id.loadingCard)
        emptyStateCard = view.findViewById(R.id.emptyStateCard)
        addProfileButton = view.findViewById(R.id.addProfileButton)
        backButton = view.findViewById(R.id.backButton)
        activeProfileCard = view.findViewById(R.id.activeProfileCard)
        activeProfileName = view.findViewById(R.id.activeProfileName)
    }
    
    private fun setupRecyclerView() {
        profileAdapter = UserProfileAdapter(
            onProfileClick = { profile -> viewModel.switchToProfile(profile.id) },
            onProfileEdit = { profile -> showEditProfileDialog(profile) },
            onProfileDelete = { profile -> showDeleteProfileDialog(profile) }
        )
        
        recyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = profileAdapter
            visibility = View.VISIBLE
        }
        
        android.util.Log.d("UserProfileFragment", "RecyclerView setup completed")
    }
    
    private fun setupClickListeners() {
        addProfileButton.setOnClickListener {
            showAddProfileDialog()
        }
        
        backButton.setOnClickListener {
            navigateBack()
        }
    }
    
    private fun navigateBack() {
        try {
            if (parentFragmentManager.backStackEntryCount > 0) {
                parentFragmentManager.popBackStack()
            } else {
                // Close this fragment and return to previous screen
                parentFragmentManager.beginTransaction()
                    .remove(this)
                    .commit()
            }
        } catch (e: Exception) {
            android.util.Log.w("UserProfileFragment", "Failed to navigate back: ${e.message}", e)
            // Fallback: try to remove fragment
            try {
                parentFragmentManager.beginTransaction()
                    .remove(this)
                    .commit()
            } catch (removeException: Exception) {
                android.util.Log.e("UserProfileFragment", "Fragment removal failed: ${removeException.message}", removeException)
            }
        }
    }
    
    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                try {
                    viewModel.userProfiles.collect { profiles ->
                        android.util.Log.d("UserProfileFragment", "Received ${profiles.size} profiles")
                        profileAdapter.submitList(profiles)
                        updateUIState(profiles.isEmpty())
                        
                        profiles.forEach { profile ->
                            android.util.Log.d("UserProfileFragment", "Profile: ${profile.name}, ID: ${profile.id}")
                        }
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled", ignoreCase = true) == true || 
                        e.message?.contains("cancellation", ignoreCase = true) == true) {
                        android.util.Log.d("UserProfileFragment", "User profiles observer cancelled - normal lifecycle behavior")
                    } else {
                        android.util.Log.w("UserProfileFragment", "Error in user profiles observer: ${e.message}", e)
                    }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                try {
                    viewModel.activeProfile.collect { activeProfile ->
                        profileAdapter.setActiveProfile(activeProfile?.id)
                        updateActiveProfileCard(activeProfile)
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled", ignoreCase = true) == true || 
                        e.message?.contains("cancellation", ignoreCase = true) == true) {
                        android.util.Log.d("UserProfileFragment", "Active profile observer cancelled - normal lifecycle behavior")
                    } else {
                        android.util.Log.w("UserProfileFragment", "Error in active profile observer: ${e.message}", e)
                    }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                try {
                    viewModel.isLoading.collect { isLoading ->
                        updateLoadingState(isLoading)
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled", ignoreCase = true) == true || 
                        e.message?.contains("cancellation", ignoreCase = true) == true) {
                        android.util.Log.d("UserProfileFragment", "Loading observer cancelled - normal lifecycle behavior")
                    } else {
                        android.util.Log.w("UserProfileFragment", "Error in loading observer: ${e.message}", e)
                    }
                }
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                try {
                    viewModel.errorMessage.collect { errorMessage ->
                        errorMessage?.let {
                            Snackbar.make(requireView(), it, Snackbar.LENGTH_LONG).show()
                            viewModel.clearError()
                        }
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("cancelled", ignoreCase = true) == true || 
                        e.message?.contains("cancellation", ignoreCase = true) == true) {
                        android.util.Log.d("UserProfileFragment", "Error message observer cancelled - normal lifecycle behavior")
                    } else {
                        android.util.Log.w("UserProfileFragment", "Error in error message observer: ${e.message}", e)
                    }
                }
            }
        }
    }
    
    private fun updateUIState(isEmpty: Boolean) {
        emptyStateCard.visibility = if (isEmpty) View.VISIBLE else View.GONE
        recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
        
        android.util.Log.d("UserProfileFragment", "UI State: isEmpty=$isEmpty")
    }
    
    private fun updateLoadingState(isLoading: Boolean) {
        loadingCard.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
    
    private fun updateActiveProfileCard(activeProfile: UserProfile?) {
        if (activeProfile != null) {
            activeProfileCard.visibility = View.VISIBLE
            activeProfileName.text = activeProfile.name
            android.util.Log.d("UserProfileFragment", "Updated active profile card: ${activeProfile.name}")
        } else {
            activeProfileCard.visibility = View.GONE
            android.util.Log.d("UserProfileFragment", "Hidden active profile card - no active profile")
        }
    }
    
    private fun showAddProfileDialog() {
        val dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_add_profile, null)
        val nameEditText = dialogView.findViewById<EditText>(R.id.edit_text_name)
        val ageEditText = dialogView.findViewById<EditText>(R.id.edit_text_age)
        val weightEditText = dialogView.findViewById<EditText>(R.id.edit_text_weight)
        val heightEditText = dialogView.findViewById<EditText>(R.id.edit_text_height)
        val workoutLevelSpinner = dialogView.findViewById<Spinner>(R.id.spinner_workout_level)
        
        setupSpinners(workoutLevelSpinner)
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Add New Profile")
            .setView(dialogView)
            .setPositiveButton("Create") { _, _ ->
                val name = nameEditText.text.toString()
                if (name.isNotBlank()) {
                    val age = ageEditText.text.toString().toIntOrNull() ?: 25
                    val weight = weightEditText.text.toString().toFloatOrNull() ?: 70.0f
                    val height = heightEditText.text.toString().toFloatOrNull() ?: 170.0f
                    val workoutLevel = viewModel.getWorkoutLevels()[workoutLevelSpinner.selectedItemPosition]
                    
                    viewModel.createProfile(name, age, weight, height, workoutLevel)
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
        
        prefillProfileData(profile, nameEditText, ageEditText, weightEditText, heightEditText)
        setupSpinners(workoutLevelSpinner)
        setCurrentSelections(profile, workoutLevelSpinner)
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Edit Profile")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val name = nameEditText.text.toString()
                if (name.isNotBlank()) {
                    val age = ageEditText.text.toString().toIntOrNull() ?: profile.age
                    val weight = weightEditText.text.toString().toFloatOrNull() ?: profile.weight
                    val height = heightEditText.text.toString().toFloatOrNull() ?: profile.height
                    val workoutLevel = viewModel.getWorkoutLevels()[workoutLevelSpinner.selectedItemPosition]
                    
                    val updatedProfile = profile.copy(
                        name = name,
                        age = age,
                        weight = weight,
                        height = height,
                        workoutLevel = workoutLevel,
                        lastUpdated = System.currentTimeMillis()
                    )
                    
                    viewModel.updateProfile(updatedProfile)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
    
    private fun setupSpinners(workoutLevelSpinner: Spinner) {
        val workoutLevels = viewModel.getWorkoutLevels()
        
        val workoutLevelAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_dropdown_item,
            workoutLevels.map { it.name }
        )
        workoutLevelAdapter.setDropDownViewResource(R.layout.item_dropdown_item)
        workoutLevelSpinner.adapter = workoutLevelAdapter
    }
    
    private fun prefillProfileData(
        profile: UserProfile,
        nameEditText: EditText,
        ageEditText: EditText,
        weightEditText: EditText,
        heightEditText: EditText
    ) {
        nameEditText.setText(profile.name)
        ageEditText.setText(profile.age.toString())
        weightEditText.setText(profile.weight.toString())
        heightEditText.setText(profile.height.toString())
    }
    
    private fun setCurrentSelections(
        profile: UserProfile,
        workoutLevelSpinner: Spinner
    ) {
        val workoutLevels = viewModel.getWorkoutLevels()
        
        workoutLevelSpinner.setSelection(workoutLevels.indexOf(profile.workoutLevel))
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

// Modern Profile Adapter
class UserProfileAdapter(
    private val onProfileClick: (UserProfile) -> Unit,
    private val onProfileEdit: (UserProfile) -> Unit,
    private val onProfileDelete: (UserProfile) -> Unit
) : androidx.recyclerview.widget.ListAdapter<UserProfile, UserProfileAdapter.ProfileViewHolder>(ProfileDiffCallback()) {
    
    private var activeProfileId: Long? = null
    
    fun setActiveProfile(profileId: Long?) {
        activeProfileId = profileId
        android.util.Log.d("UserProfileAdapter", "Setting active profile ID: $profileId")
        notifyDataSetChanged()
    }
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProfileViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user_profile, parent, false)
        android.util.Log.d("UserProfileAdapter", "Created ViewHolder for profile item")
        return ProfileViewHolder(view)
    }
    
    override fun onBindViewHolder(holder: ProfileViewHolder, position: Int) {
        val profile = getItem(position)
        android.util.Log.d("UserProfileAdapter", "Binding ViewHolder at position $position for profile: ${profile.name}")
        holder.bind(profile)
    }
    
    inner class ProfileViewHolder(itemView: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
        private val nameTextView: MaterialTextView = itemView.findViewById(R.id.profileNameText)
        private val detailsTextView: MaterialTextView = itemView.findViewById(R.id.profileInfoText)
        private val activeIndicator: View = itemView.findViewById(R.id.activeIndicator)
        private val editButton: MaterialButton = itemView.findViewById(R.id.editButton)
        private val deleteButton: MaterialButton = itemView.findViewById(R.id.deleteButton)
        
        fun bind(profile: UserProfile) {
            android.util.Log.d("UserProfileAdapter", "Binding profile: ${profile.name}, ID: ${profile.id}")
            
            nameTextView.text = profile.name
            detailsTextView.text = buildString {
                append("Age: ${profile.age} • ")
                append("Level: ${profile.workoutLevel.displayName} • ")

                append("Streak: ${profile.currentStreak}")
            }
            
            // Show active indicator
            activeIndicator.visibility = if (profile.id == activeProfileId) View.VISIBLE else View.GONE
            
            // Setup click listeners
            itemView.setOnClickListener { onProfileClick(profile) }
            editButton.setOnClickListener { onProfileEdit(profile) }
            deleteButton.setOnClickListener { onProfileDelete(profile) }
            
            android.util.Log.d("UserProfileAdapter", "Profile ${profile.name} bound successfully")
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
