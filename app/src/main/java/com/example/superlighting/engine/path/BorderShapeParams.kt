package com.example.superlighting.engine.path

import android.graphics.RectF

data class BorderShapeParams(
    val borderRect: RectF,
    val topLeftRadius: Float,
    val topRightRadius: Float,
    val bottomRightRadius: Float,
    val bottomLeftRadius: Float,
    val notchEnabled: Boolean,
    val notchType: String,
    val notchWidthTopPx: Float,
    val notchWidthBottomPx: Float,
    val notchHeightPx: Float,
    val notchRadiusTopPx: Float,
    val notchRadiusBottomPx: Float,
    val holeShape: String,
    val holePosH: Float,
    val holePosV: Float,
    val holeRadiusPx: Float,
    val holeWidthPx: Float,
    val holeLengthPx: Float,
    val holeCornerPx: Float,
    // Infinity params
    val infinityShape: String = "U",
    val infinityWidthPx: Float = 0f,
    val infinityHeightPx: Float = 0f,
    val infinityRadiusTopPx: Float = 0f,
    val infinityRadiusBottomPx: Float = 0f
)
