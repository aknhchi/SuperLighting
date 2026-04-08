package com.example.superlighting.engine

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.Build
import android.util.AttributeSet
import android.view.RoundedCorner
import android.view.View
import android.view.WindowInsets
import android.view.animation.LinearInterpolator
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.superlighting.util.dpToPx
import kotlin.math.min

class EdgeLightingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var colors: IntArray = EdgeLightingConfig.DEFAULT_COLORS.toIntArray()
    private var borderWidthDp: Float = EdgeLightingConfig.DEFAULT_BORDER_WIDTH
    private var animDuration: Long = EdgeLightingConfig.DEFAULT_ANIMATION_DURATION
    private var cornerRadiusDp: Float = EdgeLightingConfig.DEFAULT_CORNER_RADIUS
    private var animDirection: AnimDirection = AnimDirection.CLOCKWISE

    private var borderWidthPx: Float = borderWidthDp.dpToPx
    private var cornerRadiusPx: Float = cornerRadiusDp.dpToPx
    private val borderRect = RectF()
    private val borderPath = Path()
    private val cornerRadii = FloatArray(8)
    private val gradientMatrix = Matrix()
    private var sweepGradient: SweepGradient? = null
    private var rotationAngle = 0f

    private var systemTopLeftRadiusPx = 0f
    private var systemTopRightRadiusPx = 0f
    private var systemBottomRightRadiusPx = 0f
    private var systemBottomLeftRadiusPx = 0f

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = borderWidthPx
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val animator = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = animDuration
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.RESTART
        interpolator = LinearInterpolator()
        addUpdateListener { animation ->
            rotationAngle = animation.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            updateSystemCornerRadii(insets)
            insets
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recalculateDrawing(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val gradient = sweepGradient ?: return

        gradientMatrix.reset()
        val angle = if (animDirection == AnimDirection.CLOCKWISE) rotationAngle else -rotationAngle
        gradientMatrix.postRotate(angle, width / 2f, height / 2f)
        gradient.setLocalMatrix(gradientMatrix)

        canvas.drawPath(borderPath, borderPaint)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refreshSystemCornerRadii()
        requestApplyInsets()
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        stopAnimation()
        super.onDetachedFromWindow()
    }

    fun updateConfig(config: EdgeLightingConfig) {
        val needsRecalculate = borderWidthDp != config.borderWidth ||
            cornerRadiusDp != config.cornerRadius ||
            !colors.contentEquals(config.colors.toIntArray())

        colors = config.colors.toIntArray()
        borderWidthDp = config.borderWidth
        cornerRadiusDp = config.cornerRadius
        animDirection = config.animDirection

        borderWidthPx = borderWidthDp.dpToPx
        cornerRadiusPx = cornerRadiusDp.dpToPx
        borderPaint.strokeWidth = borderWidthPx

        if (animDuration != config.animationDuration) {
            animDuration = config.animationDuration
            val wasRunning = animator.isRunning
            if (wasRunning) animator.cancel()
            animator.duration = animDuration
            if (wasRunning) animator.start()
        }

        if (needsRecalculate && width > 0 && height > 0) {
            recalculateDrawing(width, height)
        }

        invalidate()
    }

    fun startAnimation() {
        if (!animator.isRunning) {
            animator.start()
        }
    }

    fun stopAnimation() {
        if (animator.isRunning) {
            animator.cancel()
        }
    }

    fun isAnimating(): Boolean = animator.isRunning

    private fun recalculateDrawing(w: Int, h: Int) {
        val halfStroke = borderWidthPx / 2f
        borderRect.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke)
        rebuildBorderPath()

        val seamlessColors = if (colors.isNotEmpty()) {
            colors + colors.first()
        } else {
            intArrayOf(
                0xFFFF0080.toInt(),
                0xFF8000FF.toInt(),
                0xFF0080FF.toInt(),
                0xFF00FF80.toInt(),
                0xFFFF0080.toInt()
            )
        }

        val positions = FloatArray(seamlessColors.size) { index ->
            index.toFloat() / (seamlessColors.size - 1)
        }

        sweepGradient = SweepGradient(w / 2f, h / 2f, seamlessColors, positions)
        borderPaint.shader = sweepGradient
    }

    private fun rebuildBorderPath() {
        val maxCornerRadius = min(borderRect.width(), borderRect.height()) / 2f
        val topLeft = resolveCornerRadius(systemTopLeftRadiusPx, maxCornerRadius)
        val topRight = resolveCornerRadius(systemTopRightRadiusPx, maxCornerRadius)
        val bottomRight = resolveCornerRadius(systemBottomRightRadiusPx, maxCornerRadius)
        val bottomLeft = resolveCornerRadius(systemBottomLeftRadiusPx, maxCornerRadius)

        cornerRadii[0] = topLeft
        cornerRadii[1] = topLeft
        cornerRadii[2] = topRight
        cornerRadii[3] = topRight
        cornerRadii[4] = bottomRight
        cornerRadii[5] = bottomRight
        cornerRadii[6] = bottomLeft
        cornerRadii[7] = bottomLeft

        borderPath.reset()
        borderPath.addRoundRect(borderRect, cornerRadii, Path.Direction.CW)
    }

    private fun resolveCornerRadius(systemRadiusPx: Float, maxCornerRadius: Float): Float {
        return maxOf(cornerRadiusPx, systemRadiusPx).coerceAtMost(maxCornerRadius)
    }

    private fun refreshSystemCornerRadii() {
        updateSystemCornerRadii(ViewCompat.getRootWindowInsets(this))
    }

    private fun updateSystemCornerRadii(insets: WindowInsetsCompat?) {
        val fallbackRadius = resolveRoundedCornerDimen("rounded_corner_radius")
        val topFallback = resolveRoundedCornerDimen("rounded_corner_radius_top")
            .takeIf { it > 0f } ?: fallbackRadius
        val bottomFallback = resolveRoundedCornerDimen("rounded_corner_radius_bottom")
            .takeIf { it > 0f } ?: fallbackRadius

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val platformInsets: WindowInsets? = insets?.toWindowInsets()
            systemTopLeftRadiusPx =
                platformInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius?.toFloat()
                    ?: topFallback
            systemTopRightRadiusPx =
                platformInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius?.toFloat()
                    ?: topFallback
            systemBottomRightRadiusPx =
                platformInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius?.toFloat()
                    ?: bottomFallback
            systemBottomLeftRadiusPx =
                platformInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius?.toFloat()
                    ?: bottomFallback
        } else {
            systemTopLeftRadiusPx = topFallback
            systemTopRightRadiusPx = topFallback
            systemBottomRightRadiusPx = bottomFallback
            systemBottomLeftRadiusPx = bottomFallback
        }

        if (width > 0 && height > 0) {
            recalculateDrawing(width, height)
            invalidate()
        }
    }

    private fun resolveRoundedCornerDimen(name: String): Float {
        val resourceId = resources.getIdentifier(name, "dimen", "android")
        return if (resourceId != 0) {
            resources.getDimensionPixelSize(resourceId).toFloat()
        } else {
            0f
        }
    }
}
