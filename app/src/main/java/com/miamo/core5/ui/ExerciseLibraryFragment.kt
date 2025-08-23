package com.miamo.core5.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.miamo.core5.ui.BaseFragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.miamo.core5.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ExerciseLibraryFragment : BaseFragment() {
    private val viewModel: ExerciseLibraryViewModel by viewModels()
    private lateinit var adapter: ExerciseAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_exercise_library, container, false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_exercises)
        adapter = ExerciseAdapter(emptyList()) { exercise ->
            val action = ExerciseLibraryFragmentDirections.actionExerciseLibraryFragmentToExerciseDetailFragment(exercise.id)
            findNavController().navigate(action)
        }
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                try {
                    viewModel.exercises.collectLatest { exercises ->
                        adapter.submitList(exercises)
                    }
                } catch (e: Exception) {
                    // Handle any database initialization issues
                    adapter.submitList(emptyList())
                }
            }
        }
        try {
            viewModel.loadExercises()
        } catch (e: Exception) {
            // Handle any database initialization issues
            android.util.Log.w("ExerciseLibraryFragment", "Failed to load exercises: ${e.message}", e)
        }
        return view
    }
}
