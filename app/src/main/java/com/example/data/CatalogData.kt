package com.example.data

import com.example.R

data class DesignItem(
    val id: String,
    val name: String,
    val category: String, // "Sofa", "Bed", "Cabinet"
    val description: String,
    val imageResId: Int,
    val difficulty: String, // "Easy", "Medium", "Hard"
    val standardLengthFt: Double,
    val standardWidthFt: Double,
    val standardThicknessIn: Double,
    val baseLaborCost: Double,
    val baseHardwareCost: Double,
    val woodVolumeMultiplier: Double = 1.0
)

val PRELOADED_DESIGNS = listOf(
    DesignItem(
        id = "sofa_royal_teak",
        name = "Royal Teak Modular Sofa",
        category = "Sofa",
        description = "A premium hand-crafted modular sofa made of solid high-tensile teak wood. Features thick, high-density cream cushions and modern block joint supports.",
        imageResId = R.drawable.img_sofa_design_1780554300970,
        difficulty = "Hard",
        standardLengthFt = 6.5,
        standardWidthFt = 3.0,
        standardThicknessIn = 2.5,
        baseLaborCost = 12000.0,
        baseHardwareCost = 4500.0
    ),
    DesignItem(
        id = "bed_walnut_dream",
        name = "Walnut Dream King Bed",
        category = "Bed",
        description = "Minimalist luxury king-size platform bed. Designed with beautiful exposed finger-joint joinery, rich wood accents and a sleek tilted headboard.",
        imageResId = R.drawable.img_bed_design_1780554316706,
        difficulty = "Medium",
        standardLengthFt = 6.5,
        standardWidthFt = 6.0,
        standardThicknessIn = 3.0,
        baseLaborCost = 15000.0,
        baseHardwareCost = 6000.0
    ),
    DesignItem(
        id = "cabinet_fluted_oak",
        name = "Fluted Oak Sideboard Cabinet",
        category = "Cabinet",
        description = "A sophisticated floor sideboard with masterfully textured sliding tambour fluted oak doors and solid wooden legs. Perfect for modern storage.",
        imageResId = R.drawable.img_cabinet_design_1780554331857,
        difficulty = "Hard",
        standardLengthFt = 5.0,
        standardWidthFt = 1.8,
        standardThicknessIn = 1.0,
        baseLaborCost = 9500.0,
        baseHardwareCost = 3500.0
    )
)
