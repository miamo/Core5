package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.miamo.core5.MainActivity
import com.miamo.core5.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class WorkoutPlanEditorFragment : BaseFragment() {
    private val viewModel: WorkoutPlanViewModel by viewModels()
    private val args: WorkoutPlanEditorFragmentArgs by navArgs()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Initialize editor state in ViewModel
        viewModel.initEditor(args.planId)
        
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val planName by viewModel.editingPlanName.collectAsState()
                val exercises by viewModel.editingExercises.collectAsState()
                
                val workoutViewModel = (requireActivity() as MainActivity).getSharedWorkoutViewModel()
                val availableExercises by workoutViewModel.exercises.collectAsState()

                WorkoutPlanEditorScreen(
                    planName = planName,
                    exercises = exercises,
                    availableExercises = availableExercises,
                    isEditMode = args.planId != -1,
                    onBackClick = { findNavController().popBackStack() },
                    onSaveClick = { 
                        if (planName.isBlank()) {
                            Toast.makeText(requireContext(), "Please enter a plan name", Toast.LENGTH_SHORT).show()
                        } else if (exercises.isEmpty()) {
                            Toast.makeText(requireContext(), "Please add at least one exercise", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.saveCurrentPlan {
                                Toast.makeText(requireContext(), R.string.plan_saved, Toast.LENGTH_SHORT).show()
                                findNavController().popBackStack()
                            }
                        }
                    },
                    onNameChange = { viewModel.updatePlanName(it) },
                    onAddExercise = { exercise, sets, value -> 
                        viewModel.addExercise(exercise.id, sets, value) 
                    },
                    onRemoveExercise = { viewModel.removeExercise(it) },
                    onUpdateExercise = { index, sets, value -> 
                        viewModel.updateExercise(index, sets, value) 
                    },
                    onReorderExercises = { from, to -> 
                        viewModel.reorderExercises(from, to) 
                    }
                )
            }
        }
    }
}
