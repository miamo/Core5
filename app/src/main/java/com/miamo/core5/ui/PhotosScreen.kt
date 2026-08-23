package com.miamo.core5.ui

import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.miamo.core5.R
import com.miamo.core5.model.ProgressPhoto
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosScreen(
    photos: List<ProgressPhoto>,
    onAddPhoto: (ProgressPhoto) -> Unit
) {
    val context = LocalContext.current
    var selectedPhoto by remember { mutableStateOf<ProgressPhoto?>(null) }
    var photoFile by remember { mutableStateOf<File?>(null) }

    // Launchers
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) {
            photoFile?.let { file ->
                val newPhoto = ProgressPhoto(
                    id = 0,
                    filePath = file.absolutePath,
                    date = System.currentTimeMillis(),
                    tag = "",
                    notes = ""
                )
                onAddPhoto(newPhoto)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { imageUri ->
            try {
                val inputStream = context.contentResolver.openInputStream(imageUri)
                val file = createImageFile(context)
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
                onAddPhoto(newPhoto)
            } catch (e: Exception) {
                android.util.Log.e("PhotosScreen", "Failed to load image: ${e.message}")
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.nav_photos),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorResource(id = R.color.workout_primary)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorResource(id = R.color.surface_light)
                )
            )
        },
        containerColor = colorResource(id = R.color.surface_light),
        bottomBar = {
            PhotoControlButtons(
                onTakePhotoClick = {
                    val file = createImageFile(context)
                    photoFile = file
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    cameraLauncher.launch(uri)
                },
                onSelectFromGalleryClick = { galleryLauncher.launch("image/*") }
            )
        }
    ) { paddingValues ->
        if (photos.isEmpty()) {
            EmptyPhotosState(modifier = Modifier.padding(paddingValues))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(photos) { photo ->
                    PhotoItem(
                        photo = photo,
                        onClick = { selectedPhoto = photo }
                    )
                }
            }
        }
    }

    selectedPhoto?.let { photo ->
        PhotoDetailDialog(
            photo = photo,
            onDismiss = { selectedPhoto = null }
        )
    }
}

private fun createImageFile(context: Context): File {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
    val storageDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
    return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
}

@Composable
fun PhotoDetailDialog(
    photo: ProgressPhoto,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.ok))
            }
        },
        title = {
            Text(
                text = stringResource(R.string.progress_photos),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AndroidView(
                        factory = { context ->
                            ImageView(context).apply {
                                scaleType = ImageView.ScaleType.CENTER_CROP
                            }
                        },
                        update = { imageView ->
                            Glide.with(imageView.context)
                                .load(photo.filePath)
                                .placeholder(R.drawable.ic_photos)
                                .error(R.drawable.ic_photos)
                                .into(imageView)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
                Text(
                    text = stringResource(R.string.date_format, sdf.format(Date(photo.date))),
                    style = MaterialTheme.typography.bodyLarge
                )

                if (!photo.tag.isNullOrEmpty()) {
                    Text(
                        text = "Tag: ${photo.tag}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(id = R.color.text_secondary)
                    )
                }

                if (!photo.notes.isNullOrEmpty()) {
                    Text(
                        text = "Notes: ${photo.notes}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorResource(id = R.color.text_secondary)
                    )
                }
            }
        },
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun PhotoItem(
    photo: ProgressPhoto,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .aspectRatio(1f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AndroidView(
                    factory = { context ->
                        ImageView(context).apply {
                            scaleType = ImageView.ScaleType.CENTER_CROP
                        }
                    },
                    update = { imageView ->
                        Glide.with(imageView.context)
                            .load(photo.filePath)
                            .placeholder(R.drawable.ic_photos)
                            .error(R.drawable.ic_photos)
                            .into(imageView)
                    },
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
            }
            
            val dateString = SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(Date(photo.date))
            Text(
                text = dateString,
                style = MaterialTheme.typography.labelSmall,
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(4.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PhotoControlButtons(
    onTakePhotoClick: () -> Unit,
    onSelectFromGalleryClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onTakePhotoClick,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.take_photo), fontWeight = FontWeight.Bold, maxLines = 1)
            }

            OutlinedButton(
                onClick = onSelectFromGalleryClick,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                border = androidx.compose.foundation.BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = colorResource(id = R.color.workout_primary))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.select_from_gallery),
                    color = colorResource(id = R.color.workout_primary),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyPhotosState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.PhotoLibrary,
                contentDescription = null,
                modifier = Modifier.size(80.dp).alpha(0.6f),
                tint = colorResource(id = R.color.workout_primary)
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Noch keine Fotos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary)
            )
            Text(
                text = "Dokumentiere deinen Fortschritt mit Fotos.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorResource(id = R.color.text_secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 40.dp, end = 40.dp, top = 8.dp)
            )
        }
    }
}
