package com.example.superlighting.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.util.AttributeSet
import android.view.RoundedCorner
import android.view.View
import android.view.WindowInsets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.superlighting.engine.animation.EdgeAnimationController
import com.example.superlighting.util.dpToPx
import kotlin.math.min

class EdgeLightingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var colors: IntArray = EdgeLightingConfig.DEFAULT_COLORS.toIntArray()
    private var borderWidthDp: Float = EdgeLightingConfig.DEFAULT_BORDER_WIDTH
    private var topCornerRadiusDp: Float = EdgeLightingConfig.DEFAULT_CORNER_RADIUS
    private var bottomCornerRadiusDp: Float = EdgeLightingConfig.DEFAULT_CORNER_RADIUS

    private var borderWidthPx: Float = borderWidthDp.dpToPx
    private var topCornerRadiusPx: Float = topCornerRadiusDp.dpToPx
    private var bottomCornerRadiusPx: Float = bottomCornerRadiusDp.dpToPx

    private val borderRect = RectF()
    private val borderPath = Path()
    private val cornerRadii = FloatArray(8)
    private val animationController = EdgeAnimationController(::invalidate)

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

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            updateSystemCornerRadii(insets)
            insets
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recalculateLayout(w, h)
        animationController.onBoundsChanged(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!animationController.applyTo(borderPaint)) return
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
        val newColors = config.colors.toIntArray()
        val needsRecalculate = borderWidthDp != config.borderWidth ||
            topCornerRadiusDp != config.cornerRadius ||
            bottomCornerRadiusDp != config.cornerRadiusBottom

        colors = newColors
        borderWidthDp = config.borderWidth
        topCornerRadiusDp = config.cornerRadius
        bottomCornerRadiusDp = config.cornerRadiusBottom

        borderWidthPx = borderWidthDp.dpToPx
        topCornerRadiusPx = topCornerRadiusDp.dpToPx
        bottomCornerRadiusPx = bottomCornerRadiusDp.dpToPx
        borderPaint.strokeWidth = borderWidthPx

        animationController.updateConfig(
            colors = newColors,
            direction = config.animDirection,
            duration = config.animationDuration
        )

        if (needsRecalculate && width > 0 && height > 0) {
            recalculateLayout(width, height)
        }

        invalidate()
    }

    fun startAnimation() {
        animationController.start()
    }

    fun stopAnimation() {
        animationController.stop()
    }

    fun isAnimating(): Boolean = animationController.isAnimating()

    private fun recalculateLayout(w: Int, h: Int) {
        val halfStroke = borderWidthPx / 2f
        borderRect.set(halfStroke, halfStroke, w - halfStroke, h - halfStroke)
        rebuildBorderPath()
    }

    private fun rebuildBorderPath() {
        val maxCornerRadius = min(borderRect.width(), borderRect.height()) / 2f
        val topLeft = resolveCornerRadius(
            configuredRadiusPx = topCornerRadiusPx,
            systemRadiusPx = systemTopLeftRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val topRight = resolveCornerRadius(
            configuredRadiusPx = topCornerRadiusPx,
            systemRadiusPx = systemTopRightRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val bottomRight = resolveCornerRadius(
            configuredRadiusPx = bottomCornerRadiusPx,
            systemRadiusPx = systemBottomRightRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val bottomLeft = resolveCornerRadius(
            configuredRadiusPx = bottomCornerRadiusPx,
            systemRadiusPx = systemBottomLeftRadiusPx,
            maxCornerRadius = maxCornerRadius
        )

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

    private fun resolveCornerRadius(
        configuredRadiusPx: Float,
        systemRadiusPx: Float,
        maxCornerRadius: Float
    ): Float {
        return maxOf(configuredRadiusPx, systemRadiusPx).coerceAtMost(maxCornerRadius)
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
            recalculateLayout(width, height)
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
