package com.example.superlighting.engine.animation

import android.graphics.Matrix
import android.graphics.Shader

interface EdgeAnimationStrategy {
    fun createShader(width: Float, height: Float, colors: IntArray): Shader

    fun apply(
        shader: Shader,
        matrix: Matrix,
        progress: Float,
        width: Float,
        height: Float
    )

    fun resolveAlpha(progress: Float): Int = 255
}
