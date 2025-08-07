package com.miamo.core5.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.miamo.core5.model.ProgressPhoto
import com.miamo.core5.repository.ProgressPhotoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PhotosViewModel @Inject constructor(
    private val repository: ProgressPhotoRepository
) : ViewModel() {
    private val _photos = MutableStateFlow<List<ProgressPhoto>>(emptyList())
    val photos: StateFlow<List<ProgressPhoto>> = _photos

    fun loadPhotos() {
        viewModelScope.launch {
            _photos.value = repository.getAllPhotos()
        }
    }

    fun addPhoto(photo: ProgressPhoto) {
        viewModelScope.launch {
            repository.insertPhoto(photo)
            loadPhotos()
        }
    }
}
