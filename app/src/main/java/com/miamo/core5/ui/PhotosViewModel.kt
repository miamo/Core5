package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.ProgressPhoto
import com.miamo.core5.repository.ProgressPhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class PhotosViewModel @Inject constructor(
    private val repository: ProgressPhotoRepository
) : ViewModel() {
    private val _photos = MutableStateFlow<List<ProgressPhoto>>(emptyList())
    val photos: StateFlow<List<ProgressPhoto>> = _photos

    private var currentProfileId: Long? = null

    fun loadPhotos(profileId: Long? = currentProfileId) {
        currentProfileId = profileId
        viewModelScope.launch {
            _photos.value = if (profileId != null && profileId > 0L) {
                repository.getPhotosForProfile(profileId)
            } else {
                repository.getAllPhotos()
            }
        }
    }

    fun addPhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            val taggedPhoto = if (photo.profileId == 0L && (currentProfileId ?: 0L) > 0L) {
                photo.copy(profileId = currentProfileId ?: 0L)
            } else {
                photo
            }
            repository.insertPhoto(taggedPhoto)
            loadPhotos(currentProfileId)
        }
    }

    fun updatePhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            repository.updatePhoto(photo)
            loadPhotos(currentProfileId)
        }
    }

    fun deletePhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            repository.deletePhoto(photo)
            withContext(Dispatchers.IO) {
                runCatching { File(photo.filePath).delete() }
            }
            loadPhotos(currentProfileId)
        }
    }
}
