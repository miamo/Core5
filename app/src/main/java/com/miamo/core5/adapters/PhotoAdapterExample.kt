package com.miamo.core5.adapters

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.request.RequestOptions
import com.miamo.core5.R
import com.miamo.core5.model.ProgressPhoto
import com.miamo.core5.utils.DateFormatter
import java.util.Date

/**
 * Beispiel-Adapter für die Anzeige von Fotos in einem RecyclerView
 * Verwendet Glide für effiziente Bildverwaltung
 */
class PhotoAdapterExample(
    private val context: Context,
    private val photos: List<ProgressPhoto>,
    private val onPhotoClick: (ProgressPhoto) -> Unit,
    private val useFlatDesign: Boolean = false
) : RecyclerView.Adapter<PhotoAdapterExample.PhotoViewHolder>() {

    class PhotoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.image_photo)
        val dateText: TextView = itemView.findViewById(R.id.photoDateText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder {
        val layoutRes = if (useFlatDesign) R.layout.item_photo_flat else R.layout.item_photo
        val view = LayoutInflater.from(context)
            .inflate(layoutRes, parent, false)
        return PhotoViewHolder(view)
    }

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) {
        val photo = photos[position]
        
        // Datum benutzerfreundlich formatieren (Long zu Date konvertieren)
        val photoDate = Date(photo.date)
        holder.dateText.text = formatPhotoDate(photoDate)
        
        // Bild laden mit Glide (filePath zu Uri konvertieren)
        val photoUri = if (photo.filePath.isNotEmpty()) {
            photo.filePath.toUri()
        } else null
        loadImageWithGlide(holder.imageView, photoUri)
        
        // Click-Listener
        holder.itemView.setOnClickListener {
            onPhotoClick(photo)
        }
    }

    override fun getItemCount(): Int = photos.size

    /**
     * Lädt ein Bild mit Glide und behandelt Fehler
     */
    private fun loadImageWithGlide(imageView: ImageView, uri: Uri?) {
        if (uri == null) {
            // Kein URI verfügbar - Placeholder anzeigen
            imageView.setImageResource(R.drawable.photo_placeholder)
            return
        }

        // Glide RequestOptions für bessere Performance
        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.photo_placeholder)
            .error(R.drawable.photo_placeholder)
            .centerCrop()

        // Bild laden
        Glide.with(context)
            .load(uri)
            .apply(requestOptions)
            .into(imageView)
    }

    /**
     * Alternative Methode für URL-basierte Bilder
     */
    private fun loadImageFromUrl(imageView: ImageView, url: String?) {
        if (url.isNullOrEmpty()) {
            imageView.setImageResource(R.drawable.photo_placeholder)
            return
        }

        val requestOptions = RequestOptions()
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .placeholder(R.drawable.photo_placeholder)
            .error(R.drawable.photo_placeholder)
            .centerCrop()

        Glide.with(context)
            .load(url)
            .apply(requestOptions)
            .into(imageView)
    }

    /**
     * Formatiert das Foto-Datum benutzerfreundlich
     */
    private fun formatPhotoDate(date: Date): String {
        return DateFormatter.formatDateCompact(context, date)
    }
}


