package com.miamo.core5.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.miamo.core5.R
import com.miamo.core5.model.Exercise
import com.miamo.core5.model.WorkoutPlanExercise

class WorkoutPlanExerciseAdapter(
    private var items: MutableList<WorkoutPlanExercise>,
    private val exercises: List<Exercise>,
    private val onRemove: (Int) -> Unit,
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<WorkoutPlanExerciseAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.text_exercise_name)
        val details: TextView = view.findViewById(R.id.text_exercise_details)
        val removeButton: ImageButton = view.findViewById(R.id.button_remove_exercise)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_workout_plan_exercise, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        val exercise = exercises.find { it.id == item.exerciseId }
        
        holder.name.text = exercise?.name ?: holder.itemView.context.getString(R.string.exercise)
        val unitLabel = if (exercise?.type == "rep") {
            holder.itemView.context.getString(R.string.reps_label)
        } else {
            holder.itemView.context.getString(R.string.secs_label)
        }
        
        holder.details.text = holder.itemView.context.getString(
            R.string.plan_exercise_details_format, 
            item.sets, 
            item.targetValue, 
            unitLabel
        )
        
        holder.removeButton.setOnClickListener { onRemove(position) }
        holder.itemView.setOnClickListener { onClick(position) }
    }

    override fun getItemCount(): Int = items.size

    fun updateItems(newItems: List<WorkoutPlanExercise>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }

    fun onItemMove(fromPosition: Int, toPosition: Int) {
        val movedItem = items.removeAt(fromPosition)
        items.add(toPosition, movedItem)
        notifyItemMoved(fromPosition, toPosition)
    }
}
