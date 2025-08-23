package com.miamo.core5.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.miamo.core5.ui.BaseFragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.R
import com.miamo.core5.model.ProgressPhoto
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class PhotosFragment : BaseFragment() {
    private val viewModel: PhotosViewModel by viewModels()
    private lateinit var adapter: PhotoAdapter
    private var photoFile: File? = null
    
    // Permission request launcher
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            dispatchTakePictureIntent()
        } else {
            Snackbar.make(requireView(), "Camera permission is required to take photos", Snackbar.LENGTH_LONG).show()
        }
    }
    
    // Gallery permission launcher
    private val galleryPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            dispatchSelectPictureIntent()
        } else {
            Snackbar.make(requireView(), "Storage permission is required to select photos", Snackbar.LENGTH_LONG).show()
        }
    }
    
    // Camera result launcher
    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            photoFile?.let { file ->
                val newPhoto = ProgressPhoto(
                    id = 0,
                    filePath = file.absolutePath,
                    date = System.currentTimeMillis(),
                    tag = "",
                    notes = ""
                )
                viewModel.addPhoto(newPhoto)
            }
        }
    }
    
    // Gallery result launcher
    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { imageUri ->
            try {
                val inputStream = requireContext().contentResolver.openInputStream(imageUri)
                val file = createImageFile()
                inputStream?.use { input ->
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                }
                val newPhoto = ProgressPhoto(
                    id = 0,
                    filePath = file.absolutePath,
                    date = System.currentTimeMillis(),
                    tag = "",
                    notes = ""
                )
                viewModel.addPhoto(newPhoto)
            } catch (e: Exception) {
                Snackbar.make(requireView(), "Failed to load image: ${e.message}", Snackbar.LENGTH_LONG).show()
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_photos, container, false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.recycler_photos)
        val buttonTakePhoto = view.findViewById<MaterialButton>(R.id.takePhotoButton)
        val buttonSelectPhoto = view.findViewById<MaterialButton>(R.id.selectFromGalleryButton)

        adapter = PhotoAdapter(emptyList()) { photo ->
            PhotoDetailDialogFragment.newInstance(photo).show(parentFragmentManager, "photo_detail")
        }
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 3)
        recyclerView.adapter = adapter

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.photos.collectLatest { photos ->
                    adapter.submitList(photos)
                }
            }
        }

        buttonTakePhoto.setOnClickListener {
            checkCameraPermissionAndTakePhoto()
        }
        buttonSelectPhoto.setOnClickListener {
            checkGalleryPermissionAndSelectPhoto()
        }
        viewModel.loadPhotos()
        return view
    }

    private fun checkCameraPermissionAndTakePhoto() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                dispatchTakePictureIntent()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                Snackbar.make(requireView(), "Camera permission is needed to take photos", Snackbar.LENGTH_LONG).show()
            }
            else -> {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    private fun checkGalleryPermissionAndSelectPhoto() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        
        when {
            ContextCompat.checkSelfPermission(requireContext(), permission) == PackageManager.PERMISSION_GRANTED -> {
                dispatchSelectPictureIntent()
            }
            shouldShowRequestPermissionRationale(permission) -> {
                Snackbar.make(requireView(), "Storage permission is needed to select photos", Snackbar.LENGTH_LONG).show()
            }
            else -> {
                galleryPermissionLauncher.launch(permission)
            }
        }
    }

    private fun dispatchTakePictureIntent() {
        val photoFile = createImageFile()
        this.photoFile = photoFile
        val photoURI: Uri = FileProvider.getUriForFile(
            requireContext(),
            requireContext().packageName + ".fileprovider",
            photoFile
        )
        cameraLauncher.launch(photoURI)
    }

    private fun dispatchSelectPictureIntent() {
        galleryLauncher.launch("image/*")
    }

    private fun createImageFile(): File {
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir: File? = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_",
            ".jpg",
            storageDir
        )
    }

}
