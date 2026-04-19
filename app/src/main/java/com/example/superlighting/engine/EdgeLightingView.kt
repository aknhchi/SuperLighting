package com.example.superlighting.engine

import android.content.Context
import android.graphics.BitmapShader
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.util.AttributeSet
import android.view.RoundedCorner
import android.view.View
import android.view.WindowInsets
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.superlighting.engine.animation.EdgeAnimationController
import kotlin.math.max
import kotlin.math.min

class EdgeLightingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    // Cache density để tránh 13 lần lookup Resources.displayMetrics mỗi updateConfig
    private val density = context.resources.displayMetrics.density
    private fun Float.dp(): Float = this * density

    private var colors: IntArray = EdgeLightingConfig.DEFAULT_COLORS.toIntArray()
    private var borderWidthDp: Float = EdgeLightingConfig.DEFAULT_BORDER_WIDTH
    private var edgeInsetDp: Float = EdgeLightingConfig.DEFAULT_EDGE_INSET
    private var innerCornerRadiusDp: Float = EdgeLightingConfig.DEFAULT_INNER_CORNER_RADIUS
    private var outerCornerRadiusDp: Float = EdgeLightingConfig.DEFAULT_OUTER_CORNER_RADIUS

    private var borderWidthPx: Float = borderWidthDp.dp()
    private var edgeInsetPx: Float = edgeInsetDp.dp()
    private var innerCornerRadiusPx: Float = innerCornerRadiusDp.dp()
    private var outerCornerRadiusPx: Float = outerCornerRadiusDp.dp()
    private var centerCornerRadiusPx: Float = (innerCornerRadiusPx + outerCornerRadiusPx) / 2f

    // Notch config cache
    private var notchEnabled = false
    private var notchType = EdgeLightingConfig.NOTCH_TYPE_FULL
    private var notchWidthTopPx = EdgeLightingConfig.DEFAULT_NOTCH_WIDTH.dp()
    private var notchWidthBottomPx = EdgeLightingConfig.DEFAULT_NOTCH_WIDTH.dp()
    private var notchHeightPx = EdgeLightingConfig.DEFAULT_NOTCH_HEIGHT.dp()
    private var notchRadiusTopPx = EdgeLightingConfig.DEFAULT_NOTCH_RADIUS.dp()
    private var notchRadiusBottomPx = EdgeLightingConfig.DEFAULT_NOTCH_RADIUS.dp()
    private var holeShape = EdgeLightingConfig.HOLE_SHAPE_CIRCLE
    private var holePosH = EdgeLightingConfig.DEFAULT_HOLE_POS
    private var holePosV = 0f
    private var holeRadiusPx = EdgeLightingConfig.DEFAULT_HOLE_RADIUS.dp()
    private var holeWidthPx = EdgeLightingConfig.DEFAULT_HOLE_WIDTH.dp()
    private var holeLengthPx = EdgeLightingConfig.DEFAULT_HOLE_LENGTH.dp()
    private var holeCornerPx = EdgeLightingConfig.DEFAULT_HOLE_CORNER.dp()
    // Infinity config cache
    private var infinityShape = EdgeLightingConfig.INFINITY_SHAPE_U
    private var infinityWidthPx = EdgeLightingConfig.DEFAULT_INFINITY_WIDTH.dp()
    private var infinityHeightPx = EdgeLightingConfig.DEFAULT_INFINITY_HEIGHT.dp()
    private var infinityRadiusTopPx = EdgeLightingConfig.DEFAULT_INFINITY_RADIUS_TOP.dp()
    private var infinityRadiusBottomPx = EdgeLightingConfig.DEFAULT_INFINITY_RADIUS_BOTTOM.dp()

    private val borderRect = RectF()
    private val borderPath = Path()
    private val cornerRadii = FloatArray(8)
    private val animationController = EdgeAnimationController(::invalidate)
    private var pathDirty = true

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

    // Border style drawable overlay
    private var borderStyleResId: Int = 0
    private var borderStyleBitmap: Bitmap? = null
    private val pathMeasure = PathMeasure()
    private var cachedPathLength = 0f
    private val iconPos = FloatArray(2)
    private val iconTan = FloatArray(2)
    private val ICON_MIN_SIZE_DP = EdgeLightingConfig.MIN_BORDER_WIDTH
    private val ICON_MAX_SIZE_DP = 72f
    private val ICON_SPACING_FACTOR = 1.5f
    private var iconSizePx: Int = resolveIconSizePx(borderWidthDp)
    private var iconSpacingPx: Int = resolveIconSpacingPx(iconSizePx)

    // Icon alpha cache: chỉ rebuild khi path thay đổi, không mỗi frame
    private var iconCacheBitmap: Bitmap? = null
    private var iconCacheCanvas: Canvas? = null
    private var iconCacheDirty = true
    private var iconBitmapShader: BitmapShader? = null  // cache shader của icon bitmap
    private val iconAlphaPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    // ComposeShader paint: kết hợp icon alpha + gradient trong 1 draw call, KHÔNG cần saveLayer
    private val composedPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val layerBounds = RectF()

    /** true khi có border style drawable → ẩn stroke path, chỉ vẽ icons */
    private val hasBorderStyle: Boolean get() = borderStyleBitmap != null

    init {
        // LAYER_TYPE_NONE: vẽ trực tiếp lên hardware-accelerated canvas.
        // KHÔNG dùng LAYER_TYPE_HARDWARE vì nó cache view thành GPU texture,
        // phải re-upload MỖI frame khi gradient animation thay đổi → gây lag nặng.
        setLayerType(LAYER_TYPE_NONE, null)
        fitsSystemWindows = false
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            updateSystemCornerRadii(insets)
            // Force zero padding — overlay phải chiếm toàn bộ màn hình
            super.setPadding(0, 0, 0, 0)
            WindowInsetsCompat.CONSUMED
        }
    }

    /** Không cho phép set padding — overlay luôn edge-to-edge */
    override fun setPadding(left: Int, top: Int, right: Int, bottom: Int) {
        super.setPadding(0, 0, 0, 0)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        pathDirty = true
        iconCacheDirty = true
        recalculateLayout(w, h)
        animationController.onBoundsChanged(w, h)
        rebuildOffscreenBuffer(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        if (!animationController.applyTo(borderPaint)) return

        if (hasBorderStyle) {
            drawGradientTintedIcons(canvas)
        } else {
            canvas.drawPath(borderPath, borderPaint)
        }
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
        val newBorderWidthPx = config.borderWidth.dp()
        val newEdgeInsetPx = config.edgeInset.dp()
        val newInnerCornerRadiusPx = config.innerCornerRadius.dp()
        val newOuterCornerRadiusPx = config.outerCornerRadius.dp()
        val newCenterCornerRadiusPx = (newInnerCornerRadiusPx + newOuterCornerRadiusPx) / 2f
        val newIconSizePx = resolveIconSizePx(config.borderWidth)
        val newIconSpacingPx = resolveIconSpacingPx(newIconSizePx)

        colors = newColors
        borderWidthDp = config.borderWidth
        edgeInsetDp = config.edgeInset
        innerCornerRadiusDp = config.innerCornerRadius
        outerCornerRadiusDp = config.outerCornerRadius

        if (edgeInsetPx != newEdgeInsetPx ||
            innerCornerRadiusPx != newInnerCornerRadiusPx ||
            outerCornerRadiusPx != newOuterCornerRadiusPx ||
            centerCornerRadiusPx != newCenterCornerRadiusPx
        ) {
            pathDirty = true
        }
        borderWidthPx = newBorderWidthPx
        edgeInsetPx = newEdgeInsetPx
        innerCornerRadiusPx = newInnerCornerRadiusPx
        outerCornerRadiusPx = newOuterCornerRadiusPx
        centerCornerRadiusPx = newCenterCornerRadiusPx
        if (borderPaint.strokeWidth != newBorderWidthPx) {
            borderPaint.strokeWidth = newBorderWidthPx
            pathDirty = true
        }
        val iconScaleChanged = iconSizePx != newIconSizePx || iconSpacingPx != newIconSpacingPx
        if (iconScaleChanged) {
            iconSizePx = newIconSizePx
            iconSpacingPx = newIconSpacingPx
        }

        // Notch params — so sánh trước khi gán, chỉ đánh pathDirty khi thực sự đổi
        val newNotchWidthTopPx = config.notchWidthTop.dp()
        val newNotchWidthBottomPx = config.notchWidthBottom.dp()
        val newNotchHeightPx = config.notchHeight.dp()
        val newNotchRadiusTopPx = config.notchRadiusTop.dp()
        val newNotchRadiusBottomPx = config.notchRadiusBottom.dp()
        val newHoleRadiusPx = config.holeRadius.dp()
        val newHoleWidthPx = config.holeWidth.dp()
        val newHoleLengthPx = config.holeLength.dp()
        val newHoleCornerPx = config.holeCorner.dp()
        val newInfinityWidthPx = config.infinityWidth.dp()
        val newInfinityHeightPx = config.infinityHeight.dp()
        val newInfinityRadiusTopPx = config.infinityRadiusTop.dp()
        val newInfinityRadiusBottomPx = config.infinityRadiusBottom.dp()

        if (notchEnabled != config.notchEnabled || notchType != config.notchType ||
            notchWidthTopPx != newNotchWidthTopPx || notchWidthBottomPx != newNotchWidthBottomPx ||
            notchHeightPx != newNotchHeightPx || notchRadiusTopPx != newNotchRadiusTopPx ||
            notchRadiusBottomPx != newNotchRadiusBottomPx ||
            holeShape != config.holeShape || holePosH != config.holePosH ||
            holePosV != config.holePosV || holeRadiusPx != newHoleRadiusPx ||
            holeWidthPx != newHoleWidthPx || holeLengthPx != newHoleLengthPx ||
            holeCornerPx != newHoleCornerPx ||
            infinityShape != config.infinityShape ||
            infinityWidthPx != newInfinityWidthPx || infinityHeightPx != newInfinityHeightPx ||
            infinityRadiusTopPx != newInfinityRadiusTopPx ||
            infinityRadiusBottomPx != newInfinityRadiusBottomPx) {
            pathDirty = true
        }

        notchEnabled = config.notchEnabled
        notchType = config.notchType
        notchWidthTopPx = newNotchWidthTopPx
        notchWidthBottomPx = newNotchWidthBottomPx
        notchHeightPx = newNotchHeightPx
        notchRadiusTopPx = newNotchRadiusTopPx
        notchRadiusBottomPx = newNotchRadiusBottomPx
        holeShape = config.holeShape
        holePosH = config.holePosH
        holePosV = config.holePosV
        holeRadiusPx = newHoleRadiusPx
        holeWidthPx = newHoleWidthPx
        holeLengthPx = newHoleLengthPx
        holeCornerPx = newHoleCornerPx
        infinityShape = config.infinityShape
        infinityWidthPx = newInfinityWidthPx
        infinityHeightPx = newInfinityHeightPx
        infinityRadiusTopPx = newInfinityRadiusTopPx
        infinityRadiusBottomPx = newInfinityRadiusBottomPx

        // Update border style drawable
        val oldHasBorderStyle = hasBorderStyle
        val styleChanged = updateBorderStyleDrawable(
            resId = config.borderStyleDrawableResId,
            forceReload = iconScaleChanged && config.borderStyleDrawableResId != 0
        )
        if (oldHasBorderStyle != hasBorderStyle) {
            rebuildOffscreenBuffer(width, height)
            pathDirty = true
        }
        if (styleChanged || iconScaleChanged) {
            iconCacheDirty = true
            if (hasBorderStyle) pathDirty = true
        }

        animationController.updateConfig(
            colors = newColors,
            direction = config.animDirection,
            duration = config.animationDuration
        )

        if (width > 0 && height > 0 && pathDirty) {
            recalculateLayout(width, height)
            pathDirty = false
            iconCacheDirty = true  // path đổi → phải vẽ lại icons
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
        val renderHalfThickness = resolveRenderHalfThicknessPx()
        val renderThickness = renderHalfThickness * 2f
        val maxInset = ((min(w.toFloat(), h.toFloat()) - renderThickness) / 2f - 1f).coerceAtLeast(0f)
        val appliedInset = edgeInsetPx.coerceIn(0f, maxInset)
        borderRect.set(
            renderHalfThickness + appliedInset,
            renderHalfThickness + appliedInset,
            w - renderHalfThickness - appliedInset,
            h - renderHalfThickness - appliedInset
        )
        rebuildBorderPath()
    }

    private fun rebuildBorderPath() {
        val maxCornerRadius = min(borderRect.width(), borderRect.height()) / 2f
        
        // Stroke path dùng center radius; center = (innerRadius + outerRadius) / 2
        val configuredRadiusPx = centerCornerRadiusPx
        
        val topLeft = resolveCornerRadius(
            configuredRadiusPx = configuredRadiusPx,
            systemRadiusPx = systemTopLeftRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val topRight = resolveCornerRadius(
            configuredRadiusPx = configuredRadiusPx,
            systemRadiusPx = systemTopRightRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val bottomRight = resolveCornerRadius(
            configuredRadiusPx = configuredRadiusPx,
            systemRadiusPx = systemBottomRightRadiusPx,
            maxCornerRadius = maxCornerRadius
        )
        val bottomLeft = resolveCornerRadius(
            configuredRadiusPx = configuredRadiusPx,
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

        val params = com.example.superlighting.engine.path.BorderShapeParams(
            borderRect = borderRect,
            topLeftRadius = topLeft,
            topRightRadius = topRight,
            bottomRightRadius = bottomRight,
            bottomLeftRadius = bottomLeft,
            notchEnabled = notchEnabled,
            notchType = notchType,
            notchWidthTopPx = notchWidthTopPx,
            notchWidthBottomPx = notchWidthBottomPx,
            notchHeightPx = notchHeightPx,
            notchRadiusTopPx = notchRadiusTopPx,
            notchRadiusBottomPx = notchRadiusBottomPx,
            holeShape = holeShape,
            holePosH = holePosH,
            holePosV = holePosV,
            holeRadiusPx = holeRadiusPx,
            holeWidthPx = holeWidthPx,
            holeLengthPx = holeLengthPx,
            holeCornerPx = holeCornerPx,
            infinityShape = infinityShape,
            infinityWidthPx = infinityWidthPx,
            infinityHeightPx = infinityHeightPx,
            infinityRadiusTopPx = infinityRadiusTopPx,
            infinityRadiusBottomPx = infinityRadiusBottomPx
        )

        borderPath.reset()
        val newPath = com.example.superlighting.engine.path.BorderPathProvider.getPath(params)
        borderPath.addPath(newPath)
    }

    private fun resolveCornerRadius(
        configuredRadiusPx: Float,
        systemRadiusPx: Float,
        maxCornerRadius: Float
    ): Float {
        return max(configuredRadiusPx, systemRadiusPx).coerceIn(0f, maxCornerRadius)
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

    // ======== Border Style Drawable ========

    private fun updateBorderStyleDrawable(
        resId: Int,
        forceReload: Boolean = false
    ): Boolean {
        if (!forceReload && resId == borderStyleResId) return false
        borderStyleResId = resId
        borderStyleBitmap = if (resId != 0) {
            loadDrawableBitmap(resId)
        } else {
            null
        }
        return true
    }

    private fun loadDrawableBitmap(resId: Int): Bitmap? {
        return try {
            val drawable = AppCompatResources.getDrawable(context, resId) ?: return null
            val sizePx = iconSizePx.coerceAtLeast(1)
            drawable.toBitmap(sizePx, sizePx)
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveIconSizePx(borderWidthDp: Float): Int {
        return borderWidthDp
            .coerceIn(ICON_MIN_SIZE_DP, ICON_MAX_SIZE_DP)
            .dp()
            .toInt()
            .coerceAtLeast(1)
    }

    private fun resolveRenderHalfThicknessPx(): Float {
        val halfStroke = borderWidthPx / 2f
        if (!hasBorderStyle) return halfStroke
        val halfIcon = iconSizePx / 2f
        return max(halfStroke, halfIcon)
    }

    private fun resolveIconSpacingPx(iconSizePx: Int): Int {
        val minGapPx = 4f.dp().toInt().coerceAtLeast(2)
        return (iconSizePx * ICON_SPACING_FACTOR)
            .toInt()
            .coerceAtLeast(iconSizePx + minGapPx)
    }

    private fun rebuildOffscreenBuffer(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        if (!hasBorderStyle) {
            iconCacheBitmap?.recycle()
            iconCacheBitmap = null
            iconCacheCanvas = null
            return
        }

        layerBounds.set(0f, 0f, w.toFloat(), h.toFloat())

        if (iconCacheBitmap?.width != w || iconCacheBitmap?.height != h) {
            iconCacheBitmap?.recycle()
            iconCacheBitmap = createBitmap(w, h)
            iconCacheCanvas = Canvas(iconCacheBitmap!!)
            iconCacheDirty = true
        }
    }

    /**
     * Vẽ icons dọc border path với gradient animation.
     * TỐI ƯU:
     * - Icon positions cache trong iconCacheBitmap, chỉ rebuild khi path đổi.
     * - ComposeShader kết hợp icon alpha + gradient trong 1 draw call duy nhất.
     *   KHÔNG dùng saveLayer (tốn GPU buffer), KHÔNG dùng offscreen bitmap.
     *   → Zero buffer allocation per frame.
     */
    private fun drawGradientTintedIcons(canvas: Canvas) {
        val bitmap = borderStyleBitmap ?: return
        val iCacheBitmap = iconCacheBitmap ?: return
        val iCacheCanvas = iconCacheCanvas ?: return

        if (iconCacheDirty) {
            iCacheBitmap.eraseColor(0)
            pathMeasure.setPath(borderPath, true)
            val spacingPx = iconSpacingPx.toFloat()
            val halfIcon = bitmap.width / 2f
            var hasAnyContour = false
            do {
                val pathLength = pathMeasure.length
                if (pathLength <= 0f) continue
                hasAnyContour = true

                var distance = spacingPx / 2f
                while (distance < pathLength) {
                    pathMeasure.getPosTan(distance, iconPos, iconTan)
                    iCacheCanvas.save()
                    iCacheCanvas.translate(iconPos[0], iconPos[1])
                    iCacheCanvas.drawBitmap(bitmap, -halfIcon, -halfIcon, iconAlphaPaint)
                    iCacheCanvas.restore()

                    distance += spacingPx
                }
            } while (pathMeasure.nextContour())

            if (!hasAnyContour) return

            iconCacheDirty = false

            iconBitmapShader = BitmapShader(
                iCacheBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP
            )
        }

        val gradientShader = borderPaint.shader ?: return
        val alphaShader = iconBitmapShader ?: return

        composedPaint.shader = ComposeShader(alphaShader, gradientShader, PorterDuff.Mode.SRC_IN)
        composedPaint.alpha = borderPaint.alpha
        canvas.drawRect(layerBounds, composedPaint)
    }
}
