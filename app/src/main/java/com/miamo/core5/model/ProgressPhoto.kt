package com.miamo.core5.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "progress_photos")
data class ProgressPhoto(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(defaultValue = "0") val profileId: Long = 0L,
    val filePath: String,
    val date: Long,
    val tag: String?,
    val notes: String?
)
