package com.miamo.core5.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.model.Exercise

class ExerciseAdapter(
    private var items: List<Exercise>,
    private val onItemClick: (Exercise) -> Unit
) : RecyclerView.Adapter<ExerciseAdapter.ExerciseViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExerciseViewHolder {
        try {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_exercise, parent, false)
            return ExerciseViewHolder(view, onItemClick)
        } catch (e: Exception) {
            android.util.Log.e("ExerciseAdapter", "Failed to create view holder: ${e.message}", e)
            throw e
        }
    }

    override fun onBindViewHolder(holder: ExerciseViewHolder, position: Int) {
        try {
            if (position >= 0 && position < items.size) {
                holder.bind(items[position])
            } else {
                android.util.Log.w("ExerciseAdapter", "Invalid position: $position, items size: ${items.size}")
            }
        } catch (e: Exception) {
            android.util.Log.e("ExerciseAdapter", "Failed to bind view holder at position $position: ${e.message}", e)
        }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Exercise>) {
        items = newItems
        notifyDataSetChanged()
    }

    class ExerciseViewHolder(itemView: View, val onItemClick: (Exercise) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val pictogram: ImageView = itemView.findViewById(R.id.image_pictogram)
        private val name: TextView = itemView.findViewById(R.id.exerciseNameText)
        private val type: TextView = itemView.findViewById(R.id.exerciseTypeText)
        private var currentExercise: Exercise? = null

        init {
            itemView.setOnClickListener {
                currentExercise?.let { onItemClick(it) }
            }
        }

        fun bind(exercise: Exercise) {
            currentExercise = exercise
            
            try {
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
                            setStaticIcon(exercise.name)
                        }
                    } catch (e: Exception) {
                        android.util.Log.w("ExerciseAdapter", "Failed to load GIF for ${exercise.name}: ${e.message}")
                        setStaticIcon(exercise.name)
                    }
                } else {
                    setStaticIcon(exercise.name)
                }
                
                name.text = exercise.name
                type.text = if (exercise.type == "rep") "Repetition" else "Timed"
            } catch (e: Exception) {
                android.util.Log.e("ExerciseAdapter", "Failed to bind exercise ${exercise.name}: ${e.message}", e)
                // Set default values to prevent crash
                name.text = exercise.name
                type.text = "Exercise"
                pictogram.setImageResource(R.drawable.ic_exercise_placeholder)
            }
        }
        
        private fun setStaticIcon(exerciseName: String) {
            try {
                val iconRes = getStaticIcon(exerciseName)
                val drawable = AppCompatResources.getDrawable(itemView.context, iconRes)
                if (drawable != null) {
                    pictogram.setImageDrawable(drawable)
                } else {
                    android.util.Log.w("ExerciseAdapter", "Failed to load drawable for $exerciseName, using placeholder")
                    pictogram.setImageResource(R.drawable.ic_exercise_placeholder)
                }
            } catch (e: Exception) {
                android.util.Log.e("ExerciseAdapter", "Failed to set static icon for $exerciseName: ${e.message}", e)
                pictogram.setImageResource(R.drawable.ic_exercise_placeholder)
            }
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
