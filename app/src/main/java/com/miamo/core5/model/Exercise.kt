package com.miamo.core5.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverters

@Entity(
    tableName = "exercises",
    indices = [Index(value = ["name"], unique = true)]
)
@TypeConverters(Converters::class)
data class Exercise(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "rep" or "timed"
    val description: String,
    val gifResName: String, // e.g., "pushup_gif"
    val tips: List<String> = emptyList(),
    val mistakes: List<String> = emptyList(),
    val displayOrder: Int = 0 // Order for display: 1=handstand, 2=pull-up, 3=push-up, 4=squat, 5=plank
)
