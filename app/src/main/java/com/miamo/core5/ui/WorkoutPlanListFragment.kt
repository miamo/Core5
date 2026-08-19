package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miamo.core5.R
import com.miamo.core5.model.WorkoutPlan
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class WorkoutPlanListFragment : BaseFragment() {
    private val viewModel: WorkoutPlanViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by activityViewModels()
    private val workoutViewModel: WorkoutViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val plans by viewModel.workoutPlans.collectAsState(initial = emptyList())

                WorkoutPlanListScreen(
                    plans = plans,
                    onBackClick = { findNavController().popBackStack() },
                    onAddPlanClick = { findNavController().navigate(R.id.action_planList_to_planEditor) },
                    onStartPlanClick = { plan -> startPlan(plan) },
                    onEditPlanClick = { plan -> editPlan(plan) },
                    onDeletePlanClick = { plan -> showDeleteDialog(plan) },
                    onGenerateWorkouts = { 
                        userProfileViewModel.generateWorkoutsForActiveProfile() 
                        viewModel.refresh()
                    }
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                userProfileViewModel.activeProfile.collectLatest { profile ->
                    profile?.let { viewModel.setProfileId(it.id) }
                }
            }
        }
    }

    private fun showDeleteDialog(plan: WorkoutPlan) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_plan)
            .setMessage(R.string.delete_plan_confirm)
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deletePlan(plan)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun startPlan(plan: WorkoutPlan) {
        workoutViewModel.startWorkoutMode(plan)
        findNavController().navigate(R.id.action_planList_to_workout)
    }

    private fun editPlan(plan: WorkoutPlan) {
        val action = WorkoutPlanListFragmentDirections.actionPlanListToPlanEditor(plan.id)
        findNavController().navigate(action)
    }
}
