package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import android.widget.Toast
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.miamo.core5.MainActivity
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutPlan
import com.miamo.core5.model.WorkoutPlanExercise
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import android.widget.NumberPicker
import android.widget.LinearLayout
import android.view.Gravity

@AndroidEntryPoint
class WorkoutPlanEditorFragment : BaseFragment() {
    private val viewModel: WorkoutPlanViewModel by viewModels()
    private val userProfileViewModel: UserProfileViewModel by activityViewModels()
    private val args: WorkoutPlanEditorFragmentArgs by navArgs()
    
    private lateinit var nameInput: EditText
    private lateinit var adapter: WorkoutPlanExerciseAdapter
    private var currentExercises = mutableListOf<WorkoutPlanExercise>()
    private var availableExercises = listOf<Exercise>()
    private var planId: Int = -1

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_workout_plan_editor, container, false)
        nameInput = view.findViewById(R.id.edit_plan_name)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_plan_exercises)
        val saveBtn = view.findViewById<MaterialButton>(R.id.button_save_plan)
        val addExerciseBtn = view.findViewById<MaterialButton>(R.id.button_add_exercise)
        val backButton = view.findViewById<View>(R.id.button_back)

        planId = args.planId
        
        viewLifecycleOwner.lifecycleScope.launch {
            val workoutViewModel = (requireActivity() as MainActivity).getSharedWorkoutViewModel()
            
            // Observe exercises flow
            workoutViewModel.exercises.collectLatest { exercises ->
                if (exercises.isNotEmpty()) {
                    availableExercises = exercises
                    
                    // Initialize or update adapter
                    if (!::adapter.isInitialized) {
                        adapter = WorkoutPlanExerciseAdapter(
                            currentExercises, 
                            availableExercises,
                            onRemove = { pos -> removeExercise(pos) },
                            onClick = { pos -> showEditExerciseDialog(pos) }
                        )
                        recyclerView.layoutManager = LinearLayoutManager(requireContext())
                        recyclerView.adapter = adapter
                        setupDragAndDrop(recyclerView)
                    }
                    
                    addExerciseBtn.isEnabled = true
                } else {
                    addExerciseBtn.isEnabled = false
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            if (planId != -1) {
                val plan = viewModel.getPlanById(planId)
                plan?.let { 
                    nameInput.setText(it.name)
                    view.findViewById<TextView>(R.id.text_editor_title).text = getString(R.string.edit_workout_plan)
                }
                viewModel.getExercisesForPlan(planId).collectLatest { exercises ->
                    currentExercises.clear()
                    currentExercises.addAll(exercises)
                    if (::adapter.isInitialized) {
                        adapter.notifyDataSetChanged()
                    }
                }
            }
        }
        
        addExerciseBtn.setOnClickListener { 
            if (availableExercises.isNotEmpty()) {
                showAddExercisePicker() 
            } else {
                Snackbar.make(view, "Exercises are still loading...", Snackbar.LENGTH_SHORT).show()
                (requireActivity() as MainActivity).getSharedWorkoutViewModel().loadExercises()
            }
        }
        saveBtn.setOnClickListener { savePlan() }
        backButton.setOnClickListener { findNavController().popBackStack() }
        
        return view
    }

    private fun setupDragAndDrop(recyclerView: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean {
                val from = vh.bindingAdapterPosition
                val to = target.bindingAdapterPosition
                adapter.onItemMove(from, to)
                return true
            }
            override fun onSwiped(vh: RecyclerView.ViewHolder, direction: Int) {}
        }
        ItemTouchHelper(callback).attachToRecyclerView(recyclerView)
    }

    private fun showAddExercisePicker() {
        val exerciseNames = availableExercises.map { it.name }.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_exercise)
            .setItems(exerciseNames) { _, which ->
                val exercise = availableExercises[which]
                showEditExerciseDialog(-1, exercise)
            }
            .show()
    }

    private fun showEditExerciseDialog(position: Int, newExercise: Exercise? = null) {
        val exercise = newExercise ?: availableExercises.find { it.id == currentExercises[position].exerciseId } ?: return
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_edit_plan_exercise, null)
        
        val setPicker = dialogView.findViewById<NumberPicker>(R.id.picker_sets).apply {
            minValue = 1
            maxValue = 10
            value = if (position != -1) currentExercises[position].sets else 3
        }
        
        val valuePicker = dialogView.findViewById<NumberPicker>(R.id.picker_value).apply {
            minValue = 1
            maxValue = 300
            value = if (position != -1) currentExercises[position].targetValue else (if (exercise.type == "rep") 15 else 60)
        }

        dialogView.findViewById<TextView>(R.id.text_unit).text = if (exercise.type == "rep") getString(R.string.reps_label) else getString(R.string.secs_label)

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(exercise.name)
            .setView(dialogView)
            .setPositiveButton(R.string.save) { _, _ ->
                val updated = WorkoutPlanExercise(
                    id = if (position != -1) currentExercises[position].id else 0,
                    planId = if (planId == -1) 0 else planId,
                    exerciseId = exercise.id,
                    sets = setPicker.value,
                    targetValue = valuePicker.value,
                    orderIndex = if (position != -1) position else currentExercises.size
                )
                if (position != -1) {
                    currentExercises[position] = updated
                    adapter.notifyItemChanged(position)
                } else {
                    currentExercises.add(updated)
                    adapter.notifyItemInserted(currentExercises.size - 1)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun removeExercise(position: Int) {
        currentExercises.removeAt(position)
        adapter.notifyDataSetChanged()
    }

    private fun savePlan() {
        val name = nameInput.text.toString()
        if (name.isBlank()) {
            nameInput.error = "Please enter a plan name"
            return
        }
        
        if (currentExercises.isEmpty()) {
            Toast.makeText(requireContext(), "Please add at least one exercise", Toast.LENGTH_SHORT).show()
            return
        }
        
        val profileId = userProfileViewModel.activeProfile.value?.id ?: return
        val plan = WorkoutPlan(id = if (planId == -1) 0 else planId, profileId = profileId, name = name)
        
        viewModel.savePlan(plan, currentExercises)
        Toast.makeText(requireContext(), R.string.plan_saved, Toast.LENGTH_SHORT).show()
        findNavController().popBackStack()
    }
}
