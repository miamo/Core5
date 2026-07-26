package com.miamo.core5.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.miamo.core5.R
import com.miamo.core5.model.WorkoutPlan

class WorkoutPlanAdapter(
    private val onStartClick: (WorkoutPlan) -> Unit,
    private val onEditClick: (WorkoutPlan) -> Unit
) : ListAdapter<WorkoutPlan, WorkoutPlanAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.text_plan_name)
        val description: TextView = view.findViewById(R.id.text_plan_description)
        val editButton: MaterialButton = view.findViewById(R.id.button_edit_plan)
        val startButton: MaterialButton = view.findViewById(R.id.button_start_plan)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout_plan, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val plan = getItem(position)
        holder.name.text = plan.name
        holder.description.text = plan.description ?: ""
        
        holder.editButton.setOnClickListener { onEditClick(plan) }
        holder.startButton.setOnClickListener { onStartClick(plan) }
    }

    companion object {
        private val DiffCallback = object : DiffUtil.ItemCallback<WorkoutPlan>() {
            override fun areItemsTheSame(oldItem: WorkoutPlan, newItem: WorkoutPlan): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: WorkoutPlan, newItem: WorkoutPlan): Boolean =
                oldItem == newItem
        }
    }
}
