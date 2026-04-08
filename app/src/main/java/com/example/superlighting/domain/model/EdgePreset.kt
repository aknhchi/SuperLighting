package com.example.superlighting.domain.model

/**
 * Domain model cho preset màu gradient Edge Lighting.
 * Không phụ thuộc Android SDK — thuần Kotlin data class.
 */
data class EdgePreset(
    val id: Int,
    val name: String,
    val colors: List<Int>
)
