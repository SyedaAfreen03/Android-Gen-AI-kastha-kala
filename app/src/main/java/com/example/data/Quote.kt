package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quotes")
data class Quote(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val clientName: String,
    val projectName: String,
    val designName: String, // e.g. "Royal Modern Sofa"
    val woodType: String, // e.g. "Teak Wood", "Mahogany"
    val lengthFeet: Double,
    val widthFeet: Double,
    val thicknessInches: Double,
    val quantity: Int,
    val calculatedSft: Double, // length * width * quantity
    val calculatedCft: Double, // (length * width * (thickness / 12)) * quantity
    val materialCost: Double,
    val laborCost: Double,
    val hardwareCost: Double,
    val totalCost: Double,
    val timestamp: Long = System.currentTimeMillis()
)
