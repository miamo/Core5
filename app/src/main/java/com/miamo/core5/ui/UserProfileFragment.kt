package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import com.miamo.core5.MainActivity
import com.miamo.core5.model.UserProfile
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class UserProfileFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by lazy { 
        (requireActivity() as MainActivity).getSharedUserProfileViewModel() 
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
                val activeProfile by viewModel.activeProfile.collectAsState()
                val isLoading by viewModel.isLoading.collectAsState()
                
                var showAddDialog by remember { mutableStateOf(false) }
                var profileToEdit by remember { mutableStateOf<UserProfile?>(null) }
                var profileToDelete by remember { mutableStateOf<UserProfile?>(null) }

                UserProfileScreen(
                    profiles = profiles,
                    activeProfile = activeProfile,
                    isLoading = isLoading,
                    onBackClick = { parentFragmentManager.popBackStack() },
                    onProfileClick = { viewModel.switchToProfile(it.id) },
                    onAddProfileClick = { showAddDialog = true },
                    onEditProfileClick = { profileToEdit = it },
                    onDeleteProfileClick = { profileToDelete = it }
                )

                if (showAddDialog) {
                    ProfileDialog(
                        profile = null,
                        workoutLevels = viewModel.getWorkoutLevels(),
                        onDismiss = { showAddDialog = false },
                        onConfirm = { name, age, weight, height, level ->
                            viewModel.createProfile(name, age, weight, height, level)
                            showAddDialog = false
                        }
                    )
                }

                profileToEdit?.let { profile ->
                    ProfileDialog(
                        profile = profile,
                        workoutLevels = viewModel.getWorkoutLevels(),
                        onDismiss = { profileToEdit = null },
                        onConfirm = { name, age, weight, height, level ->
                            viewModel.updateProfile(profile.copy(
                                name = name,
                                age = age,
                                weight = weight,
                                height = height,
                                workoutLevel = level,
                                lastUpdated = System.currentTimeMillis()
                            ))
                            profileToEdit = null
                        }
                    )
                }
                
                profileToDelete?.let { profile ->
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { profileToDelete = null },
                        title = { androidx.compose.material3.Text("Delete Profile") },
                        text = { androidx.compose.material3.Text("Are you sure you want to delete ${profile.name}'s profile? This action cannot be undone.") },
                        confirmButton = {
                            androidx.compose.material3.Button(
                                onClick = {
                                    viewModel.deleteProfile(profile)
                                    profileToDelete = null
                                },
                                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                    containerColor = androidx.compose.ui.res.colorResource(id = com.miamo.core5.R.color.workout_error)
                                )
                            ) {
                                androidx.compose.material3.Text("Delete")
                            }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(onClick = { profileToDelete = null }) {
                                androidx.compose.material3.Text("Cancel")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadUserProfiles()
    }
}
