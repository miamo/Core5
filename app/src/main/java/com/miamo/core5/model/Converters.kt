package com.miamo.core5.model

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Type converters for Room database to handle custom data types
 */
class Converters {
    
    private val gson = Gson()
    
    // WorkoutLevel converters
    @TypeConverter
    fun fromWorkoutLevel(workoutLevel: WorkoutLevel): String {
        return workoutLevel.name
    }
    
    @TypeConverter
    fun toWorkoutLevel(value: String): WorkoutLevel {
        return try {
            WorkoutLevel.valueOf(value)
        } catch (e: IllegalArgumentException) {
            WorkoutLevel.BEGINNER // Default fallback
        }
    }
    

    
    // List<String> converters
    @TypeConverter
    fun fromStringList(value: List<String>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringList(value: String): List<String> {
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // Map<String, Int> converters
    @TypeConverter
    fun fromStringIntMap(value: Map<String, Int>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringIntMap(value: String): Map<String, Int> {
        return try {
            val type = object : TypeToken<Map<String, Int>>() {}.type
            gson.fromJson(value, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    // Map<String, String> converters
    @TypeConverter
    fun fromStringStringMap(value: Map<String, String>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringStringMap(value: String): Map<String, String> {
        return try {
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson(value, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    // Map<String, Boolean> converters
    @TypeConverter
    fun fromStringBooleanMap(value: Map<String, Boolean>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringBooleanMap(value: String): Map<String, Boolean> {
        return try {
            val type = object : TypeToken<Map<String, Boolean>>() {}.type
            gson.fromJson(value, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    // List<Int> converters
    @TypeConverter
    fun fromIntList(value: List<Int>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toIntList(value: String): List<Int> {
        return try {
            val type = object : TypeToken<List<Int>>() {}.type
            gson.fromJson(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // List<Float> converters
    @TypeConverter
    fun fromFloatList(value: List<Float>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toFloatList(value: String): List<Float> {
        return try {
            val type = object : TypeToken<List<Float>>() {}.type
            gson.fromJson(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // List<Long> converters
    @TypeConverter
    fun fromLongList(value: List<Long>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toLongList(value: String): List<Long> {
        return try {
            val type = object : TypeToken<List<Long>>() {}.type
            gson.fromJson(value, type) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    // Set<String> converters
    @TypeConverter
    fun fromStringSet(value: Set<String>): String {
        return gson.toJson(value)
    }
    
    @TypeConverter
    fun toStringSet(value: String): Set<String> {
        return try {
            val type = object : TypeToken<Set<String>>() {}.type
            gson.fromJson(value, type) ?: emptySet()
        } catch (e: Exception) {
            emptySet()
        }
    }
    
    // Null-safe converters
    @TypeConverter
    fun fromNullableString(value: String?): String {
        return value ?: ""
    }
    
    @TypeConverter
    fun toNullableString(value: String): String? {
        return if (value.isEmpty()) null else value
    }
    
    @TypeConverter
    fun fromNullableInt(value: Int?): Int {
        return value ?: 0
    }
    
    @TypeConverter
    fun toNullableInt(value: Int): Int? {
        return if (value == 0) null else value
    }
    
    @TypeConverter
    fun fromNullableFloat(value: Float?): Float {
        return value ?: 0f
    }
    
    @TypeConverter
    fun toNullableFloat(value: Float): Float? {
        return if (value == 0f) null else value
    }
    
    @TypeConverter
    fun fromNullableLong(value: Long?): Long {
        return value ?: 0L
    }
    
    @TypeConverter
    fun toNullableLong(value: Long): Long? {
        return if (value == 0L) null else value
    }
    
    @TypeConverter
    fun fromNullableBoolean(value: Boolean?): Boolean {
        return value ?: false
    }
    
    @TypeConverter
    fun toNullableBoolean(value: Boolean): Boolean? {
        return if (!value) null else true
    }
}
