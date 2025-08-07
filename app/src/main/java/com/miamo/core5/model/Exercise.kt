package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(tableName = "exercises")
@TypeConverters(Converters::class)
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "rep" or "timed"
    val description: String,
    val gifResName: String, // e.g., "pushup_gif"
    val tips: List<String> = emptyList(),
    val mistakes: List<String> = emptyList()
)
