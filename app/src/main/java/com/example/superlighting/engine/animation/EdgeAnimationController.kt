package com.example.superlighting.engine.animation

import android.animation.ValueAnimator
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Shader
import android.view.animation.LinearInterpolator
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.engine.EdgeLightingConfig

class EdgeAnimationController(
    private val invalidateCallback: () -> Unit
) {

    private var width: Float = 0f
    private var height: Float = 0f
    private var colors: IntArray = EdgeLightingConfig.DEFAULT_COLORS.toIntArray()
    private var direction: AnimDirection = AnimDirection.CLOCKWISE
    private var duration: Long = EdgeLightingConfig.DEFAULT_ANIMATION_DURATION
    private var progress: Float = 0f

    private val matrix = Matrix()
    private var strategy: EdgeAnimationStrategy = EdgeAnimationFactory.create(direction)
    private var shader: Shader? = null

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        this.duration = this@EdgeAnimationController.duration
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            progress = animation.animatedValue as Float
            invalidateCallback()
        }
    }

    fun onBoundsChanged(width: Int, height: Int) {
        this.width = width.toFloat()
        this.height = height.toFloat()
        rebuildShader()
    }

    fun updateConfig(colors: IntArray, direction: AnimDirection, duration: Long) {
        val colorsChanged = !this.colors.contentEquals(colors)
        val directionChanged = this.direction != direction

        if (colorsChanged) {
            this.colors = colors.copyOf()
        }
        if (directionChanged) {
            this.direction = direction
            strategy = EdgeAnimationFactory.create(direction)
        }

        if (colorsChanged || directionChanged) {
            rebuildShader()
        }

        if (this.duration != duration) {
            this.duration = duration
            val wasRunning = animator.isRunning
            if (wasRunning) {
                animator.cancel()
            }
            animator.duration = duration
            if (wasRunning) {
                animator.start()
            }
        }
    }

    fun applyTo(paint: Paint): Boolean {
        val activeShader = shader ?: return false.also {
            paint.shader = null
            paint.alpha = 255
        }

        strategy.apply(
            shader = activeShader,
            matrix = matrix,
            progress = progress,
            width = width,
            height = height
        )
        paint.shader = activeShader
        paint.alpha = strategy.resolveAlpha(progress)
        return true
    }

    fun start() {
        if (!animator.isRunning) {
            animator.start()
        }
    }

    fun stop() {
        if (animator.isRunning) {
            animator.cancel()
        }
    }

    fun isAnimating(): Boolean = animator.isRunning

    private fun rebuildShader() {
        if (width <= 0f || height <= 0f) return
        shader = strategy.createShader(width = width, height = height, colors = colors)
        invalidateCallback()
    }
}
