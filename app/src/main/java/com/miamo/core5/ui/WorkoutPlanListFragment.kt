package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.FloatingActionButton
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

    private lateinit var adapter: WorkoutPlanAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_workout_plan_list, container, false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_workout_plans)
        val fab = view.findViewById<FloatingActionButton>(R.id.fab_add_plan)
        val backButton = view.findViewById<View>(R.id.button_back)

        adapter = WorkoutPlanAdapter(
            onStartClick = { plan -> startPlan(plan) },
            onEditClick = { plan -> editPlan(plan) }
        )
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // Add swipe to delete
        setupSwipeToDelete(recyclerView)
        
        fab.setOnClickListener {
            findNavController().navigate(R.id.action_planList_to_planEditor)
        }
        
        backButton.setOnClickListener {
            findNavController().popBackStack()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                userProfileViewModel.activeProfile.collectLatest { profile ->
                    profile?.let { viewModel.setProfileId(it.id) }
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.workoutPlans.collectLatest { plans ->
                    adapter.submitList(plans)
                }
            }
        }

        return view
    }

    private fun setupSwipeToDelete(recyclerView: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder): Boolean = false
            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                val plan = adapter.currentList[position]
                
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete_plan)
                    .setMessage(R.string.delete_plan_confirm)
                    .setPositiveButton(R.string.delete) { _, _ ->
                        viewModel.deletePlan(plan)
                    }
                    .setNegativeButton(R.string.cancel) { _, _ ->
                        adapter.notifyItemChanged(position)
                    }
                    .show()
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recyclerView)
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
