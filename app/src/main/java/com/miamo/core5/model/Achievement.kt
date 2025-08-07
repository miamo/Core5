package com.miamo.core5.model

data class Achievement(
    val id: String,
    val name: String,
    val description: String,
    val iconResName: String,
    var isEarned: Boolean = false,
    var dateEarned: Long? = null
)



