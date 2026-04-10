package com.example.superlighting.engine.animation

import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import android.graphics.SweepGradient
import com.example.superlighting.engine.EdgeLightingConfig
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val fallbackColors = EdgeLightingConfig.DEFAULT_COLORS.toIntArray()

class RotatingSweepStrategy(
    private val clockwise: Boolean
) : EdgeAnimationStrategy {

    override fun createShader(width: Float, height: Float, colors: IntArray): Shader {
        val resolvedColors = buildCircularColors(colors)
        return SweepGradient(
            width / 2f,
            height / 2f,
            resolvedColors,
            buildDistributedPositions(resolvedColors.size)
        )
    }

    override fun apply(
        shader: Shader,
        matrix: Matrix,
        progress: Float,
        width: Float,
        height: Float
    ) {
        matrix.reset()
        val angle = if (clockwise) {
            360f * progress
        } else {
            -360f * progress
        }
        matrix.postRotate(angle, width / 2f, height / 2f)
        shader.setLocalMatrix(matrix)
    }
}

class SlidingLinearStrategy(
    directionX: Float,
    directionY: Float
) : EdgeAnimationStrategy {

    private val directionLength = hypot(directionX.toDouble(), directionY.toDouble()).toFloat()
    private val unitX = directionX / directionLength
    private val unitY = directionY / directionLength
    private var cachedTravelDistance = 0f

    override fun createShader(width: Float, height: Float, colors: IntArray): Shader {
        val resolvedColors = buildCircularColors(colors)
        val gradientReach = hypot(width.toDouble(), height.toDouble()).toFloat()
        val centerX = width / 2f
        val centerY = height / 2f

        return LinearGradient(
            centerX - unitX * gradientReach,
            centerY - unitY * gradientReach,
            centerX + unitX * gradientReach,
            centerY + unitY * gradientReach,
            resolvedColors,
            buildDistributedPositions(resolvedColors.size),
            Shader.TileMode.MIRROR
        ).also {
            cachedTravelDistance = gradientReach
        }
    }

    override fun apply(
        shader: Shader,
        matrix: Matrix,
        progress: Float,
        width: Float,
        height: Float
    ) {
        val offset = (progress * 2f - 1f) * cachedTravelDistance

        matrix.reset()
        matrix.postTranslate(unitX * offset, unitY * offset)
        shader.setLocalMatrix(matrix)
    }
}

object FlickerSweepStrategy : EdgeAnimationStrategy {
    override fun createShader(width: Float, height: Float, colors: IntArray): Shader {
        val resolvedColors = buildCircularColors(colors)
        return SweepGradient(
            width / 2f,
            height / 2f,
            resolvedColors,
            buildDistributedPositions(resolvedColors.size)
        )
    }

    override fun apply(
        shader: Shader,
        matrix: Matrix,
        progress: Float,
        width: Float,
        height: Float
    ) {
        matrix.reset()
        matrix.postRotate(90f * progress, width / 2f, height / 2f)
        shader.setLocalMatrix(matrix)
    }

    override fun resolveAlpha(progress: Float): Int {
        val primaryPulse = 0.55f + 0.45f * abs(sin(progress * PI * 8)).toFloat()
        val burstPulse = 0.75f + 0.25f * abs(sin(progress * PI * 26)).toFloat()
        return (255f * primaryPulse * burstPulse).roundToInt().coerceIn(110, 255)
    }
}

object SnakeSweepStrategy : EdgeAnimationStrategy {
    override fun createShader(width: Float, height: Float, colors: IntArray): Shader {
        val palette = normalizeColors(colors)
        val snakeColors = intArrayOf(
            Color.TRANSPARENT,
            Color.TRANSPARENT,
            palette[0].withAlpha(120),
            palette[1].withAlpha(170),
            palette[2].withAlpha(220),
            palette[3].withAlpha(255),
            Color.TRANSPARENT
        )
        val positions = floatArrayOf(0f, 0.58f, 0.74f, 0.84f, 0.91f, 0.97f, 1f)

        return SweepGradient(width / 2f, height / 2f, snakeColors, positions)
    }

    override fun apply(
        shader: Shader,
        matrix: Matrix,
        progress: Float,
        width: Float,
        height: Float
    ) {
        matrix.reset()
        matrix.postRotate(360f * progress, width / 2f, height / 2f)
        shader.setLocalMatrix(matrix)
    }
}

private fun buildCircularColors(input: IntArray): IntArray {
    val colors = normalizeColors(input)
    return colors + colors.first()
}

private fun buildDistributedPositions(size: Int): FloatArray {
    if (size <= 1) return floatArrayOf(0f)
    return FloatArray(size) { index ->
        index.toFloat() / (size - 1)
    }
}

private fun normalizeColors(input: IntArray): IntArray {
    val source = when {
        input.isEmpty() -> fallbackColors
        input.size == 1 -> intArrayOf(input[0], input[0], input[0], input[0])
        input.size >= 4 -> input.copyOf()
        else -> {
            IntArray(4) { index -> input[index % input.size] }
        }
    }
    return source
}

private fun Int.withAlpha(alpha: Int): Int {
    return Color.argb(
        alpha.coerceIn(0, 255),
        Color.red(this),
        Color.green(this),
        Color.blue(this)
    )
}
