package com.miamo.core5.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.miamo.core5.R
import com.miamo.core5.model.Exercise

class ExerciseAdapter(
    private var items: List<Exercise>,
    private val onItemClick: (Exercise) -> Unit
) : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false)
        return ExerciseViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Exercise>) {
        items = newItems
        notifyDataSetChanged()
    }

    class ExerciseViewHolder(itemView: View, val onItemClick: (Exercise) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val pictogram: ImageView = itemView.findViewById(R.id.image_pictogram)
        private val name: TextView = itemView.findViewById(R.id.text_name)
        private val type: TextView = itemView.findViewById(R.id.text_type)
        private var currentExercise: Exercise? = null

        init {
            itemView.setOnClickListener {
                currentExercise?.let { onItemClick(it) }
            }
        }

        fun bind(exercise: Exercise) {
            currentExercise = exercise
            val iconRes = when (exercise.name.lowercase()) {
                "push-ups" -> R.drawable.ic_pushup
                "pull-ups" -> R.drawable.ic_pullup
                "squats" -> R.drawable.ic_squat
                "plank" -> R.drawable.ic_plank
                "handstand" -> R.drawable.ic_handstand
                else -> R.drawable.ic_exercise_placeholder
            }
            pictogram.setImageResource(iconRes)
            name.text = exercise.name
            type.text = if (exercise.type == "rep") "Repetition" else "Timed"
        }
    }
}
