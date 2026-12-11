package com.miamo.core5.ui

import android.content.Context
import android.os.Environment
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil3.compose.AsyncImage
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
    profileId: Long,
    onAddPhoto: (ProgressPhoto) -> Unit,
    onUpdatePhoto: (ProgressPhoto) -> Unit,
    onDeletePhoto: (ProgressPhoto) -> Unit
) {
    val context = LocalContext.current
    var selectedPhoto by remember { mutableStateOf<ProgressPhoto?>(null) }
    var photoToDelete by remember { mutableStateOf<ProgressPhoto?>(null) }
    var showCompareDialog by remember { mutableStateOf(false) }
    var photoFile by remember { mutableStateOf<File?>(null) }

    // System Camera Launcher (delegates to camera app via FileProvider — no CAMERA permission needed)
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val capturedFile = photoFile
        if (success && capturedFile != null) {
            val newPhoto = ProgressPhoto(
                id = 0,
                profileId = profileId,
                filePath = capturedFile.absolutePath,
                date = System.currentTimeMillis(),
                tag = "",
                notes = ""
            )
            onAddPhoto(newPhoto)
        } else {
            capturedFile?.delete()
        }
        photoFile = null
    }

    // Android Photo Picker (Play-Store-compliant, requires zero storage/media permissions)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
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
                    profileId = profileId,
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
                actions = {
                    if (photos.size >= 2) {
                        TextButton(onClick = { showCompareDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Compare,
                                contentDescription = stringResource(R.string.photos_compare),
                                tint = colorResource(id = R.color.workout_primary),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.photos_compare),
                                color = colorResource(id = R.color.workout_primary),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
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
                onSelectFromGalleryClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(photos, key = { it.id }) { photo ->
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
            onDismiss = { selectedPhoto = null },
            onSave = { updated ->
                onUpdatePhoto(updated)
                selectedPhoto = null
            },
            onDeleteRequest = {
                selectedPhoto = null
                photoToDelete = photo
            }
        )
    }

    photoToDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            title = { Text(stringResource(R.string.delete), fontWeight = FontWeight.Bold) },
            text = { Text(stringResource(R.string.photos_delete_confirm)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePhoto(photo)
                        photoToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_error))
                ) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showCompareDialog && photos.size >= 2) {
        BeforeAfterCompareDialog(
            photos = photos,
            onDismiss = { showCompareDialog = false }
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
    onDismiss: () -> Unit,
    onSave: (ProgressPhoto) -> Unit,
    onDeleteRequest: () -> Unit
) {
    var tag by remember(photo.id) { mutableStateOf(photo.tag ?: "") }
    var notes by remember(photo.id) { mutableStateOf(photo.notes ?: "") }
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onSave(photo.copy(tag = tag.trim(), notes = notes.trim()))
                },
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onDeleteRequest) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = stringResource(R.string.delete),
                        tint = colorResource(id = R.color.workout_error),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.delete), color = colorResource(id = R.color.workout_error))
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
            }
        },
        title = {
            Text(
                text = stringResource(R.string.photos_edit_details),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = File(photo.filePath),
                        contentDescription = photo.tag ?: stringResource(R.string.progress_photos),
                        placeholder = painterResource(id = R.drawable.ic_photos),
                        error = painterResource(id = R.drawable.ic_photos),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Text(
                    text = stringResource(R.string.date_format, sdf.format(Date(photo.date))),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorResource(id = R.color.text_secondary)
                )

                OutlinedTextField(
                    value = tag,
                    onValueChange = { tag = it },
                    label = { Text(stringResource(R.string.photos_tag_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.photos_notes_label)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun BeforeAfterCompareDialog(
    photos: List<ProgressPhoto>,
    onDismiss: () -> Unit
) {
    // Photos are ordered newest-first; default "Before" = oldest, "After" = newest
    var beforeIndex by remember { mutableIntStateOf(photos.lastIndex) }
    var afterIndex by remember { mutableIntStateOf(0) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    val dateFormat = remember { SimpleDateFormat("dd.MM.yy", Locale.getDefault()) }

    val beforePhoto = photos[beforeIndex.coerceIn(photos.indices)]
    val afterPhoto = photos[afterIndex.coerceIn(photos.indices)]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${stringResource(R.string.photos_before)} / ${stringResource(R.string.photos_after)}",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Split Before / After Preview Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    // Right / Background: After photo
                    AsyncImage(
                        model = File(afterPhoto.filePath),
                        contentDescription = stringResource(R.string.photos_after),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Left / Clipped Overlay: Before photo
                    AsyncImage(
                        model = File(beforePhoto.filePath),
                        contentDescription = stringResource(R.string.photos_before),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                clipRect(right = size.width * splitFraction) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                    )

                    // Divider line
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(2.dp)
                            .align(Alignment.CenterStart)
                            .offset(x = 0.dp)
                    )

                    // Labels
                    Surface(
                        color = Color.Black.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.photos_before)} • ${dateFormat.format(Date(beforePhoto.date))}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Surface(
                        color = colorResource(id = R.color.workout_primary).copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.photos_after)} • ${dateFormat.format(Date(afterPhoto.date))}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Split Slider
                Slider(
                    value = splitFraction,
                    onValueChange = { splitFraction = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colorResource(id = R.color.workout_primary),
                        activeTrackColor = colorResource(id = R.color.workout_primary)
                    )
                )

                // Cycle Before / After photo buttons when > 2 photos exist
                if (photos.size > 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { beforeIndex = (beforeIndex + 1) % photos.size },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.photos_before)} (${beforeIndex + 1}/${photos.size})",
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        OutlinedButton(
                            onClick = { afterIndex = (afterIndex + 1) % photos.size },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.photos_after)} (${afterIndex + 1}/${photos.size})",
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", fontWeight = FontWeight.Bold)
            }
        },
        shape = RoundedCornerShape(24.dp)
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, colorResource(id = R.color.surface_medium))
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                AsyncImage(
                    model = File(photo.filePath),
                    contentDescription = photo.tag ?: stringResource(R.string.progress_photos),
                    placeholder = painterResource(id = R.drawable.ic_photos),
                    error = painterResource(id = R.drawable.ic_photos),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                )
            }

            val dateString = SimpleDateFormat("dd.MM.yy", Locale.getDefault()).format(Date(photo.date))
            val caption = if (!photo.tag.isNullOrBlank()) "$dateString • ${photo.tag}" else dateString
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = colorResource(id = R.color.text_secondary),
                modifier = Modifier.padding(4.dp),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
        color = colorResource(id = R.color.surface_light),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onTakePhotoClick,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colorResource(id = R.color.workout_primary))
            ) {
                Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.take_photo),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onSelectFromGalleryClick,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(2.dp, colorResource(id = R.color.workout_primary))
            ) {
                Icon(
                    Icons.Default.PhotoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = colorResource(id = R.color.workout_primary)
                )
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
                text = stringResource(R.string.photos_empty_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = colorResource(id = R.color.text_primary)
            )
            Text(
                text = stringResource(R.string.photos_empty_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colorResource(id = R.color.text_secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 40.dp, end = 40.dp, top = 8.dp)
            )
        }
    }
}
