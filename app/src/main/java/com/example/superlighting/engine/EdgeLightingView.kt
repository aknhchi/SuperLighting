package com.example.superlighting.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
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

    // Notch config cache
    private var notchEnabled = false
    private var notchType = EdgeLightingConfig.NOTCH_TYPE_FULL
    private var notchWidthTopPx = EdgeLightingConfig.DEFAULT_NOTCH_WIDTH.dpToPx
    private var notchWidthBottomPx = EdgeLightingConfig.DEFAULT_NOTCH_WIDTH.dpToPx
    private var notchHeightPx = EdgeLightingConfig.DEFAULT_NOTCH_HEIGHT.dpToPx
    private var notchRadiusTopPx = EdgeLightingConfig.DEFAULT_NOTCH_RADIUS.dpToPx
    private var notchRadiusBottomPx = EdgeLightingConfig.DEFAULT_NOTCH_RADIUS.dpToPx
    private var holeShape = EdgeLightingConfig.HOLE_SHAPE_CIRCLE
    private var holePosH = EdgeLightingConfig.DEFAULT_HOLE_POS
    private var holePosV = 0f
    private var holeRadiusPx = EdgeLightingConfig.DEFAULT_HOLE_RADIUS.dpToPx
    private var holeWidthPx = EdgeLightingConfig.DEFAULT_HOLE_WIDTH.dpToPx
    private var holeLengthPx = EdgeLightingConfig.DEFAULT_HOLE_LENGTH.dpToPx
    private var holeCornerPx = EdgeLightingConfig.DEFAULT_HOLE_CORNER.dpToPx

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
    private val ICON_SIZE_DP = 24f
    private val ICON_SPACING_DP = 36f

    // Icon alpha cache: chỉ rebuild khi path thay đổi, không mỗi frame
    private var iconCacheBitmap: Bitmap? = null
    private var iconCacheCanvas: Canvas? = null
    private var iconCacheDirty = true
    private val iconAlphaPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val gradientOverlayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
    }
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
        super.onDraw(canvas)
        if (!animationController.applyTo(borderPaint)) return

        if (hasBorderStyle) {
            // Khi có border style → ẩn stroke, chỉ vẽ icons với gradient animation
            drawGradientTintedIcons(canvas)
        } else {
            // Mặc định: vẽ stroke path gradient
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

        colors = newColors
        borderWidthDp = config.borderWidth
        topCornerRadiusDp = config.cornerRadius
        bottomCornerRadiusDp = config.cornerRadiusBottom

        borderWidthPx = borderWidthDp.dpToPx
        topCornerRadiusPx = topCornerRadiusDp.dpToPx
        bottomCornerRadiusPx = bottomCornerRadiusDp.dpToPx
        if (borderPaint.strokeWidth != borderWidthPx) {
            borderPaint.strokeWidth = borderWidthPx
            pathDirty = true
        }

        // Notch params — đánh dấu pathDirty nếu geometry thay đổi
        val oldNotchEnabled = notchEnabled
        val oldNotchType = notchType
        notchEnabled = config.notchEnabled
        notchType = config.notchType
        notchWidthTopPx = config.notchWidthTop.dpToPx
        notchWidthBottomPx = config.notchWidthBottom.dpToPx
        notchHeightPx = config.notchHeight.dpToPx
        notchRadiusTopPx = config.notchRadiusTop.dpToPx
        notchRadiusBottomPx = config.notchRadiusBottom.dpToPx
        holeShape = config.holeShape
        holePosH = config.holePosH
        holePosV = config.holePosV
        holeRadiusPx = config.holeRadius.dpToPx
        holeWidthPx = config.holeWidth.dpToPx
        holeLengthPx = config.holeLength.dpToPx
        holeCornerPx = config.holeCorner.dpToPx

        if (notchEnabled != oldNotchEnabled || notchType != oldNotchType ||
            notchWidthTopPx != config.notchWidthTop.dpToPx) {
            pathDirty = true
        }
        // Simplified: always mark dirty for notch geometry changes
        pathDirty = true

        // Update border style drawable
        val oldHasBorderStyle = hasBorderStyle
        updateBorderStyleDrawable(config.borderStyleDrawableResId)
        if (oldHasBorderStyle != hasBorderStyle) {
            rebuildOffscreenBuffer(width, height)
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

        if (!notchEnabled || notchType == EdgeLightingConfig.NOTCH_TYPE_FULL) {
            // FULL — standard rounded rect
            borderPath.addRoundRect(borderRect, cornerRadii, Path.Direction.CW)
            return
        }

        when (notchType) {
            EdgeLightingConfig.NOTCH_TYPE_NOTCH -> buildNotchPath(topLeft, topRight, bottomRight, bottomLeft)
            EdgeLightingConfig.NOTCH_TYPE_HOLE,
            EdgeLightingConfig.NOTCH_TYPE_INFINITY -> buildHolePath(topLeft, topRight, bottomRight, bottomLeft)
            else -> borderPath.addRoundRect(borderRect, cornerRadii, Path.Direction.CW)
        }
    }

    /**
     * NOTCH mode: rounded rect với cutout hình thang ở cạnh trên.
     * notchWidthTopPx = bề rộng mặt trên, notchWidthBottomPx = bề rộng đáy,
     * notchHeightPx = chiều cao lõm vào.
     */
    private fun buildNotchPath(
        topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float
    ) {
        val cx = borderRect.centerX()
        val halfTop = notchWidthTopPx / 2f
        val halfBottom = notchWidthBottomPx / 2f
        val top = borderRect.top
        val notchBottom = top + notchHeightPx
        val rTop = notchRadiusTopPx.coerceAtMost(halfTop)
        val rBot = notchRadiusBottomPx.coerceAtMost(halfBottom)

        borderPath.moveTo(borderRect.left + topLeft, top)
        // Top edge → notch left corner
        borderPath.lineTo(cx - halfTop - rTop, top)
        borderPath.quadTo(cx - halfTop, top, cx - halfBottom, notchBottom - rBot)
        borderPath.quadTo(cx - halfBottom, notchBottom, cx - halfBottom + rBot, notchBottom)
        // Notch bottom edge
        borderPath.lineTo(cx + halfBottom - rBot, notchBottom)
        borderPath.quadTo(cx + halfBottom, notchBottom, cx + halfBottom, notchBottom - rBot)
        // Notch right slope up
        borderPath.quadTo(cx + halfTop, top, cx + halfTop + rTop, top)
        // Continue top edge
        borderPath.lineTo(borderRect.right - topRight, top)
        // Top-right corner
        borderPath.quadTo(borderRect.right, top, borderRect.right, top + topRight)
        // Right edge
        borderPath.lineTo(borderRect.right, borderRect.bottom - bottomRight)
        // Bottom-right corner
        borderPath.quadTo(borderRect.right, borderRect.bottom, borderRect.right - bottomRight, borderRect.bottom)
        // Bottom edge
        borderPath.lineTo(borderRect.left + bottomLeft, borderRect.bottom)
        // Bottom-left corner
        borderPath.quadTo(borderRect.left, borderRect.bottom, borderRect.left, borderRect.bottom - bottomLeft)
        // Left edge
        borderPath.lineTo(borderRect.left, top + topLeft)
        // Top-left corner
        borderPath.quadTo(borderRect.left, top, borderRect.left + topLeft, top)
        borderPath.close()
    }

    /**
     * HOLE / INFINITY mode: rounded rect with a hole punch at the top edge.
     * holePosH controls horizontal position (0..1), holePosV controls vertical position.
     * If holeShape == CIRCLE → circular cutout; ROUND → rounded rect cutout.
     */
    private fun buildHolePath(
        topLeft: Float, topRight: Float, bottomRight: Float, bottomLeft: Float
    ) {
        val rectW = borderRect.width()
        val top = borderRect.top
        // Hole center X position
        val holeCx = borderRect.left + rectW * holePosH
        // Hole center Y: at the top edge for HOLE, adjustable for INFINITY
        val holeCy = if (notchType == EdgeLightingConfig.NOTCH_TYPE_INFINITY) {
            borderRect.top + borderRect.height() * holePosV.coerceIn(0f, 0.15f)
        } else {
            top
        }

        // Draw the main rounded rect as the outer border
        borderPath.addRoundRect(borderRect, cornerRadii, Path.Direction.CW)

        // Draw hole cutout (subtractive via EVEN_ODD fill rule, but for STROKE mode
        // we build a separate path around the hole)
        // Actually for stroke rendering, we need to modify the path to include the hole.
        // Approach: build path manually, skipping the hole region at top.

        borderPath.reset()

        if (holeShape == EdgeLightingConfig.HOLE_SHAPE_CIRCLE) {
            val r = holeRadiusPx
            val holeLeft = holeCx - r
            val holeRight = holeCx + r

            // Build path: start from top-left, go to hole, arc around it, continue
            borderPath.moveTo(borderRect.left + topLeft, top)
            borderPath.lineTo(holeLeft, top)
            // Arc around the hole (semicircle going downward)
            borderPath.addArc(
                holeLeft, holeCy - r, holeRight, holeCy + r,
                180f, -180f
            )
            borderPath.moveTo(holeRight, top)
            borderPath.lineTo(borderRect.right - topRight, top)
            // Top-right corner
            borderPath.quadTo(borderRect.right, top, borderRect.right, top + topRight)
            // Right side
            borderPath.lineTo(borderRect.right, borderRect.bottom - bottomRight)
            // Bottom-right corner
            borderPath.quadTo(borderRect.right, borderRect.bottom, borderRect.right - bottomRight, borderRect.bottom)
            // Bottom
            borderPath.lineTo(borderRect.left + bottomLeft, borderRect.bottom)
            // Bottom-left corner
            borderPath.quadTo(borderRect.left, borderRect.bottom, borderRect.left, borderRect.bottom - bottomLeft)
            // Left side
            borderPath.lineTo(borderRect.left, top + topLeft)
            // Top-left corner
            borderPath.quadTo(borderRect.left, top, borderRect.left + topLeft, top)
        } else {
            // ROUND shape — rounded rect hole
            val halfW = holeWidthPx / 2f
            val halfL = holeLengthPx / 2f
            val cr = holeCornerPx.coerceAtMost(min(halfW, halfL))
            val holeLeft = holeCx - halfW
            val holeRight = holeCx + halfW
            val holeBottom = holeCy + halfL

            borderPath.moveTo(borderRect.left + topLeft, top)
            borderPath.lineTo(holeLeft, top)
            // Down left side of hole
            borderPath.lineTo(holeLeft, holeBottom - cr)
            borderPath.quadTo(holeLeft, holeBottom, holeLeft + cr, holeBottom)
            // Bottom of hole
            borderPath.lineTo(holeRight - cr, holeBottom)
            borderPath.quadTo(holeRight, holeBottom, holeRight, holeBottom - cr)
            // Up right side of hole
            borderPath.lineTo(holeRight, top)
            // Continue top edge
            borderPath.lineTo(borderRect.right - topRight, top)
            // Top-right corner
            borderPath.quadTo(borderRect.right, top, borderRect.right, top + topRight)
            // Right side
            borderPath.lineTo(borderRect.right, borderRect.bottom - bottomRight)
            // Bottom-right corner
            borderPath.quadTo(borderRect.right, borderRect.bottom, borderRect.right - bottomRight, borderRect.bottom)
            // Bottom
            borderPath.lineTo(borderRect.left + bottomLeft, borderRect.bottom)
            // Bottom-left corner
            borderPath.quadTo(borderRect.left, borderRect.bottom, borderRect.left, borderRect.bottom - bottomLeft)
            // Left side
            borderPath.lineTo(borderRect.left, top + topLeft)
            // Top-left corner
            borderPath.quadTo(borderRect.left, top, borderRect.left + topLeft, top)
        }
        borderPath.close()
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

    // ======== Border Style Drawable ========

    private fun updateBorderStyleDrawable(resId: Int) {
        if (resId == borderStyleResId) return
        borderStyleResId = resId
        borderStyleBitmap = if (resId != 0) {
            loadDrawableBitmap(resId)
        } else {
            null
        }
    }

    private fun loadDrawableBitmap(resId: Int): Bitmap? {
        return try {
            val drawable = AppCompatResources.getDrawable(context, resId) ?: return null
            val sizePx = ICON_SIZE_DP.dpToPx.toInt()
            drawable.toBitmap(sizePx, sizePx)
        } catch (_: Exception) {
            null
        }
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
     * - Dùng Canvas.saveLayer() (GPU-native compositing) thay vì manual offscreen bitmap.
     *   → Tiết kiệm ~18MB RAM, loại bỏ 2 phép full-screen bitmap copy mỗi frame.
     */
    private fun drawGradientTintedIcons(canvas: Canvas) {
        val bitmap = borderStyleBitmap ?: return
        val iCacheBitmap = iconCacheBitmap ?: return
        val iCacheCanvas = iconCacheCanvas ?: return

        // Step 1: Rebuild icon positions cache NẾU path thay đổi (không mỗi frame)
        if (iconCacheDirty) {
            iCacheBitmap.eraseColor(0)
            pathMeasure.setPath(borderPath, true)
            val pathLength = pathMeasure.length
            if (pathLength <= 0f) return

            val spacingPx = ICON_SPACING_DP.dpToPx
            val halfIcon = bitmap.width / 2f
            var distance = spacingPx / 2f

            while (distance < pathLength) {
                pathMeasure.getPosTan(distance, iconPos, iconTan)
                val angleDeg = Math.toDegrees(
                    kotlin.math.atan2(iconTan[1].toDouble(), iconTan[0].toDouble())
                ).toFloat()

                iCacheCanvas.save()
                iCacheCanvas.translate(iconPos[0], iconPos[1])
                iCacheCanvas.rotate(angleDeg + 90f)
                iCacheCanvas.drawBitmap(bitmap, -halfIcon, -halfIcon, iconAlphaPaint)
                iCacheCanvas.restore()

                distance += spacingPx
            }
            iconCacheDirty = false
        }

        // Step 2: GPU-native compositing via saveLayer
        // saveLayer tạo transparent layer trên GPU → không cần manual bitmap alloc
        val saveCount = canvas.saveLayer(layerBounds, null)

        // Vẽ cached icon shapes (alpha mask)
        canvas.drawBitmap(iCacheBitmap, 0f, 0f, null)

        // Overlay gradient (SRC_IN: chỉ tô pixel có alpha từ icons)
        gradientOverlayPaint.shader = borderPaint.shader
        gradientOverlayPaint.alpha = borderPaint.alpha
        canvas.drawRect(layerBounds, gradientOverlayPaint)

        canvas.restoreToCount(saveCount)
    }
}
