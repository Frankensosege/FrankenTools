package com.frankensosege.frankentools.data.strings

import androidx.room.Entity

@Entity(tableName = "app_strings", primaryKeys = ["language", "stringKey"])
data class StringEntity(
    val language: String,
    val stringKey: String,
    val text: String,
)