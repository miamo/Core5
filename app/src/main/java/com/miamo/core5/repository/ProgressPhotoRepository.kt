package com.miamo.core5.repository

import com.miamo.core5.model.ProgressPhoto
import com.miamo.core5.model.ProgressPhotoDao

class ProgressPhotoRepository(private val progressPhotoDao: ProgressPhotoDao) {
    suspend fun getAllPhotos(): List<ProgressPhoto> = progressPhotoDao.getAll()
    suspend fun insertPhoto(photo: ProgressPhoto) = progressPhotoDao.insert(photo)
    suspend fun deletePhoto(photo: ProgressPhoto) = progressPhotoDao.delete(photo)
}
