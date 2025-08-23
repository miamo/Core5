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
import com.miamo.core5.model.ProgressPhoto
import java.text.SimpleDateFormat
import java.util.*

class PhotoAdapter(
    var items: List<ProgressPhoto>,
    private val onItemClick: (ProgressPhoto) -> Unit
) : RecyclerView.Adapter<PhotoAdapter.PhotoViewHolder>() {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        try {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_photo, parent, false)
            return PhotoViewHolder(view, onItemClick)
        } catch (e: Exception) {
            android.util.Log.e("PhotoAdapter", "Failed to create view holder: ${e.message}", e)
            throw e
        }
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        try {
            if (position >= 0 && position < items.size) {
                holder.bind(items[position])
            } else {
                android.util.Log.w("PhotoAdapter", "Invalid position: $position, items size: ${items.size}")
            }
        } catch (e: Exception) {
            android.util.Log.e("PhotoAdapter", "Failed to bind view holder at position $position: ${e.message}", e)
        }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<ProgressPhoto>) {
        items = newItems
        notifyDataSetChanged()
    }

    class PhotoViewHolder(itemView: View, val onItemClick: (ProgressPhoto) -> Unit) : RecyclerView.ViewHolder(itemView) {
        private val image: ImageView = itemView.findViewById(R.id.image_photo)
        private val date: TextView = itemView.findViewById(R.id.photoDateText)
        private var currentPhoto: ProgressPhoto? = null

        init {
            itemView.setOnClickListener {
                currentPhoto?.let { onItemClick(it) }
            }
        }

        fun bind(photo: ProgressPhoto) {
            currentPhoto = photo
            try {
                if (photo.filePath.isNotEmpty()) {
                    Glide.with(itemView)
                        .load(photo.filePath)
                        .centerCrop()
                        .placeholder(R.drawable.ic_exercise_placeholder)
                        .error(R.drawable.ic_exercise_placeholder)
                        .into(image)
                } else {
                    val drawable = AppCompatResources.getDrawable(itemView.context, R.drawable.ic_exercise_placeholder)
                    if (drawable != null) {
                        image.setImageDrawable(drawable)
                    } else {
                        image.setImageResource(R.drawable.ic_exercise_placeholder)
                    }
                }
                
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                date.text = sdf.format(Date(photo.date))
            } catch (e: Exception) {
                android.util.Log.e("PhotoAdapter", "Failed to bind photo: ${e.message}", e)
                // Set default values to prevent crash
                image.setImageResource(R.drawable.ic_exercise_placeholder)
                date.text = "Unknown date"
            }
        }
    }
}
