package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "portfolios")
data class Portfolio(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val projectName: String,
    val clientName: String,
    val woodType: String,
    val cost: Double,
    val description: String,
    val imageResName: String? = null, // Store name of preloaded drawable if any or standard placeholder
    val customImageUri: String? = null, // URI of picked image
    val timestamp: Long = System.currentTimeMillis()
)
