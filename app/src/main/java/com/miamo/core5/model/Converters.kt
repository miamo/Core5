package com.miamo.core5.model

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return Gson().toJson(value)
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        val listType = object : TypeToken<List<String>>() {}.type
        return Gson().fromJson(value, listType)
    }
    
    @TypeConverter
    fun fromStringIntMap(value: Map<String, Int>?): String? {
        return Gson().toJson(value)
    }
    
    @TypeConverter
    fun toStringIntMap(value: String?): Map<String, Int>? {
        val mapType = object : TypeToken<Map<String, Int>>() {}.type
        return Gson().fromJson(value, mapType)
    }
    
    @TypeConverter
    fun fromWorkoutLevel(value: WorkoutLevel?): String? {
        return value?.name
    }
    
    @TypeConverter
    fun toWorkoutLevel(value: String?): WorkoutLevel? {
        return value?.let { WorkoutLevel.valueOf(it) }
    }
    
    @TypeConverter
    fun fromMemoryProfile(value: MemoryProfile?): String? {
        return value?.name
    }
    
    @TypeConverter
    fun toMemoryProfile(value: String?): MemoryProfile? {
        return value?.let { MemoryProfile.valueOf(it) }
    }
}
