package com.miamo.core5.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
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
            
            // Try to load GIF first, fallback to static icon
            if (exercise.gifResName.isNotEmpty()) {
                try {
                    val gifResId = itemView.context.resources.getIdentifier(
                        exercise.gifResName, 
                        "drawable", 
                        itemView.context.packageName
                    )
                    if (gifResId != 0) {
                        Glide.with(itemView.context)
                            .asGif()
                            .load(gifResId)
                            .placeholder(getStaticIcon(exercise.name))
                            .error(getStaticIcon(exercise.name))
                            .into(pictogram)
                    } else {
                        pictogram.setImageResource(getStaticIcon(exercise.name))
                    }
                } catch (e: Exception) {
                    pictogram.setImageResource(getStaticIcon(exercise.name))
                }
            } else {
                pictogram.setImageResource(getStaticIcon(exercise.name))
            }
            
            name.text = exercise.name
            type.text = if (exercise.type == "rep") "Repetition" else "Timed"
        }
        
        private fun getStaticIcon(exerciseName: String): Int {
            return when (exerciseName.lowercase()) {
                "push-ups" -> R.drawable.ic_pushup
                "pull-ups" -> R.drawable.ic_pullup
                "squats" -> R.drawable.ic_squat
                "plank" -> R.drawable.ic_plank
                "handstand" -> R.drawable.ic_handstand
                else -> R.drawable.ic_exercise_placeholder
            }
        }
    }
}
