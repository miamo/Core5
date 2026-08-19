package com.miamo.core5.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.viewModels
import com.google.android.material.snackbar.Snackbar
import com.miamo.core5.model.ProgressPhoto
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@AndroidEntryPoint
class PhotosFragment : BaseFragment() {
    private val viewModel: PhotosViewModel by viewModels()
    private var photoFile: File? = null
    
    // Permission request launcher
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            dispatchTakePictureIntent()
        } else {
            showSnackbar("Camera permission is required to take photos")
        }
    }
    
    // Gallery permission launcher
    private val galleryPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            dispatchSelectPictureIntent()
        } else {
            showSnackbar("Storage permission is required to select photos")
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
                showSnackbar("Failed to load image: ${e.message}")
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val photos by viewModel.photos.collectAsState()

                PhotosScreen(
                    photos = photos,
                    onPhotoClick = { photo ->
                        PhotoDetailDialogFragment.newInstance(photo).show(parentFragmentManager, "photo_detail")
                    },
                    onTakePhotoClick = { checkCameraPermissionAndTakePhoto() },
                    onSelectFromGalleryClick = { checkGalleryPermissionAndSelectPhoto() }
                )
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        viewModel.loadPhotos()
    }

    private fun checkCameraPermissionAndTakePhoto() {
        when {
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED -> {
                dispatchTakePictureIntent()
            }
            shouldShowRequestPermissionRationale(Manifest.permission.CAMERA) -> {
                showSnackbar("Camera permission is needed to take photos")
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
                showSnackbar("Storage permission is needed to select photos")
            }
            else -> {
                galleryPermissionLauncher.launch(permission)
            }
        }
    }

    private fun dispatchTakePictureIntent() {
        try {
            val photoFile = createImageFile()
            this.photoFile = photoFile
            val photoURI: Uri = FileProvider.getUriForFile(
                requireContext(),
                requireContext().packageName + ".fileprovider",
                photoFile
            )
            cameraLauncher.launch(photoURI)
        } catch (e: Exception) {
            showSnackbar("Failed to create image file: ${e.message}")
        }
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
    
    private fun showSnackbar(message: String) {
        view?.let { Snackbar.make(it, message, Snackbar.LENGTH_LONG).show() }
    }
}
