package com.example.data

data class WoodType(
    val name: String,
    val localName: String,
    val ratePerCft: Double, // local average list price per Cubic Foot (CFT) in INR
    val description: String,
    val density: String, // e.g. "Heavy", "Medium", "Light"
    val standardThicknessRequired: Double // standard plank thickness in inches
)

val WOOD_TYPES = listOf(
    WoodType(
        name = "Teak Wood",
        localName = "Ságon",
        ratePerCft = 3500.0,
        description = "Highest durability, pest resistant, premium golden grains. Ideal for premium luxury sofas and outdoor furniture.",
        density = "Heavy",
        standardThicknessRequired = 2.0
    ),
    WoodType(
        name = "Rosewood",
        localName = "Sheesham",
        ratePerCft = 4200.0,
        description = "Very hard, distinctive bold dark streaks, polish highlights. Traditional choice for heavy beds, tables, and long-lasting cabinetry.",
        density = "Very Heavy",
        standardThicknessRequired = 1.5
    ),
    WoodType(
        name = "Mahogany",
        localName = "Mahogany",
        ratePerCft = 2800.0,
        description = "Fine reddish-brown coloring, highly stable (doesn't warp). Easy for carving and detail engraving.",
        density = "Medium Heavy",
        standardThicknessRequired = 1.0
    ),
    WoodType(
        name = "Pine Wood",
        localName = "Devdaar",
        ratePerCft = 1200.0,
        description = "Highly cost-effective, easy for cutting. Frequently used for interior drawers, crates, or modern fast-assembly tables.",
        density = "Light",
        standardThicknessRequired = 1.0
    ),
    WoodType(
        name = "Sal Wood",
        localName = "Saal",
        ratePerCft = 1800.0,
        description = "Super dense, structural weight champion. Perfect for door/window frames, rafters, or load-bearing support pillars.",
        density = "Super Heavy",
        standardThicknessRequired = 3.0
    )
)
