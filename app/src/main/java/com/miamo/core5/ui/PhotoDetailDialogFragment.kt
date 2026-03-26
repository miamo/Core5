
package com.miamo.core5.ui

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.model.ProgressPhoto
import java.text.SimpleDateFormat
import java.util.*

class PhotoDetailDialogFragment : DialogFragment() {
    companion object {
        private const val ARG_FILE_PATH = "filePath"
        private const val ARG_DATE = "date"
        private const val ARG_TAG = "tag"
        private const val ARG_NOTES = "notes"

        fun newInstance(photo: ProgressPhoto): PhotoDetailDialogFragment {
            val args = Bundle().apply {
                putString(ARG_FILE_PATH, photo.filePath)
                putLong(ARG_DATE, photo.date)
                putString(ARG_TAG, photo.tag)
                putString(ARG_NOTES, photo.notes)
            }
            val fragment = PhotoDetailDialogFragment()
            fragment.arguments = args
            return fragment
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val view = layoutInflater.inflate(R.layout.dialog_photo_detail, null)
        val image = view.findViewById<ImageView>(R.id.image_full)
        val textDate = view.findViewById<TextView>(R.id.photoDateText)
        val textTag = view.findViewById<TextView>(R.id.photoTagText)
        val textNotes = view.findViewById<TextView>(R.id.photoNotesText)

        val filePath = requireArguments().getString(ARG_FILE_PATH, "")
        val date = requireArguments().getLong(ARG_DATE, 0L)
        val tag = requireArguments().getString(ARG_TAG, "")
        val notes = requireArguments().getString(ARG_NOTES, "")

        Glide.with(this)
            .load(filePath)
            .placeholder(R.drawable.ic_exercise_placeholder)
            .into(image)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                    textDate.text = getString(R.string.date_format, sdf.format(Date(date)))
        textTag.text = if (tag.isNullOrEmpty()) "" else "Tag: $tag"
        textNotes.text = if (notes.isNullOrEmpty()) "" else "Notes: $notes"

        return AlertDialog.Builder(requireContext())
            .setView(view)
            .setPositiveButton("Close", null)
            .create()
    }
}



