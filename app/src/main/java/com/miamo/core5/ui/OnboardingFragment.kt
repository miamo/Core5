package com.miamo.core5.ui

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.edit
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.miamo.core5.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class OnboardingFragment : Fragment() {
    
    private val viewModel: UserProfileViewModel by activityViewModels()
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                OnboardingScreen(
                    onFinished = { name, age, weight, height, level ->
                        completeOnboarding(name, age, weight, height, level)
                    }
                )
            }
        }
    }

    private fun completeOnboarding(name: String, age: Int, weight: Float, height: Float, level: com.miamo.core5.model.WorkoutLevel) {
        // 1. Create the profile
        viewModel.createProfile(name, age, weight, height, level)
        
        // 2. Mark onboarding as finished
        val prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit { putBoolean("onboarding_finished", true) }
        
        // 3. Navigate to main library
        findNavController().navigate(R.id.action_onboarding_to_library)
    }
}
