package com.example.superlighting.ui.home.view

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.util.AttributeSet
import android.view.View
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.withSave
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.atan2
import kotlin.math.max

class StaticEdgePreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val borderRect = RectF()
    private val viewRect = Rect()
    private val shaderMatrix = Matrix()
    private var gradient: SweepGradient? = null
    private var centerX = 0f
    private var centerY = 0f
    private val borderPath = Path()
    private val pathMeasure = PathMeasure()

    private var colors: IntArray = DEFAULT_COLORS.copyOf()
    private var edgeEnabled: Boolean = true
    @DrawableRes
    private var borderStyleResId: Int = 0
    private var borderIconBitmap: Bitmap? = null
    private var renderBitmap: Bitmap? = null
    private var iconMaskBitmap: Bitmap? = null
    private var iconMaskCanvas: Canvas? = null

    private val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private val borderWidthPx = 2.4f * density
    private val glowWidthPx = 6.2f * density
    private val cornerRadiusPx = 10f * density

    fun setColors(newColors: List<Int>) {
        val mapped = when {
            newColors.isEmpty() -> DEFAULT_COLORS.copyOf()
            newColors.size == 1 -> intArrayOf(newColors.first(), newColors.first())
            else -> newColors.toIntArray()
        }
        val colorChanged = !colors.contentEquals(mapped)
        if (colorChanged) {
            colors = mapped
        }

        if (!edgeEnabled) return

        if (width > 0 && height > 0) {
            if (colorChanged || gradient == null || renderBitmap == null) {
                rebuildShader(width.toFloat(), height.toFloat())
                rebuildRenderBitmap(width, height)
                invalidate()
            }
        }
    }

    fun setBorderStyle(@DrawableRes resId: Int) {
        val shouldReload = borderStyleResId != resId || (resId != 0 && borderIconBitmap == null)
        if (!shouldReload) {
            if (edgeEnabled && renderBitmap == null && width > 0 && height > 0) {
                if (gradient == null) rebuildShader(width.toFloat(), height.toFloat())
                rebuildRenderBitmap(width, height)
                invalidate()
            }
            return
        }
        borderStyleResId = resId
        recycleBitmap(borderIconBitmap)
        borderIconBitmap = loadBorderIcon(resId)

        if (!edgeEnabled) return

        if (width > 0 && height > 0) {
            if (gradient == null) rebuildShader(width.toFloat(), height.toFloat())
            rebuildRenderBitmap(width, height)
            invalidate()
        }
    }

    fun setEdgeEnabled(enabled: Boolean) {
        if (edgeEnabled == enabled) {
            if (enabled && renderBitmap == null && width > 0 && height > 0) {
                if (gradient == null) rebuildShader(width.toFloat(), height.toFloat())
                rebuildRenderBitmap(width, height)
                invalidate()
            }
            return
        }

        edgeEnabled = enabled
        if (!enabled) {
            recycleBitmap(renderBitmap)
            renderBitmap = null
            invalidate()
            return
        }

        if (width > 0 && height > 0) {
            if (gradient == null) rebuildShader(width.toFloat(), height.toFloat())
            rebuildRenderBitmap(width, height)
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShader(w.toFloat(), h.toFloat())
        if (edgeEnabled) {
            rebuildRenderBitmap(w, h)
        } else {
            recycleBitmap(renderBitmap)
            renderBitmap = null
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (!edgeEnabled) return
        val bitmap = renderBitmap
        if (bitmap != null && !bitmap.isRecycled) {
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            return
        }
        super.onDraw(canvas)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (edgeEnabled && renderBitmap == null && width > 0 && height > 0) {
            if (gradient == null) rebuildShader(width.toFloat(), height.toFloat())
            rebuildRenderBitmap(width, height)
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        recycleBitmap(renderBitmap)
        renderBitmap = null
        recycleBitmap(iconMaskBitmap)
        iconMaskBitmap = null
        iconMaskCanvas = null
    }

    private fun rebuildShader(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) {
            gradient = null
            return
        }
        centerX = w / 2f
        centerY = h / 2f

        gradient = SweepGradient(centerX, centerY, colors, null).also { sweep ->
            shaderMatrix.reset()
            shaderMatrix.setRotate(-90f, centerX, centerY)
            sweep.setLocalMatrix(shaderMatrix)
        }

        val inset = glowWidthPx / 2f + 1f
        borderRect.set(inset, inset, w - inset, h - inset)
        borderPath.reset()
        borderPath.addRoundRect(borderRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        viewRect.set(0, 0, w.toInt(), h.toInt())
    }

    private fun rebuildRenderBitmap(w: Int, h: Int) {
        if (w <= 0 || h <= 0 || !edgeEnabled) return
        val gradientShader = gradient ?: return

        val target = if (renderBitmap?.width == w && renderBitmap?.height == h) {
            renderBitmap
        } else {
            recycleBitmap(renderBitmap)
            createBitmap(w, h).also { renderBitmap = it }
        } ?: return

        val renderCanvas = Canvas(target)
        target.eraseColor(0)

        borderPaint.shader = gradientShader
        borderPaint.strokeWidth = borderWidthPx
        outerGlowPaint.shader = gradientShader
        outerGlowPaint.strokeWidth = glowWidthPx
        outerGlowPaint.alpha = 92

        val styleIcon = borderIconBitmap
        if (styleIcon == null) {
            renderCanvas.withSave {
                drawRoundRect(borderRect, cornerRadiusPx, cornerRadiusPx, outerGlowPaint)
                drawRoundRect(borderRect, cornerRadiusPx, cornerRadiusPx, borderPaint)
            }
            return
        }

        val iconLayer = ensureIconMaskBitmap(w, h) ?: return
        iconLayer.eraseColor(0)
        val iconCanvas = iconMaskCanvas ?: Canvas(iconLayer).also { iconMaskCanvas = it }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        val pathLength = computePathLength()
        if (pathLength > 0f) {
            val iconSize = max(styleIcon.width, 1)
            val spacing = max(iconSize * 1.45f, iconSize + 2f * density)
            val half = iconSize / 2f
            val pos = FloatArray(2)
            val tan = FloatArray(2)
            var distance = spacing / 2f

            while (distance < pathLength) {
                pathMeasure.getPosTan(distance, pos, tan)
                val angle = Math.toDegrees(atan2(tan[1].toDouble(), tan[0].toDouble())).toFloat()
                iconCanvas.withSave {
                    translate(pos[0], pos[1])
                    rotate(angle + 90f)
                    drawBitmap(styleIcon, -half, -half, iconPaint)
                }
                distance += spacing
            }
        }

        val composedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = ComposeShader(
                android.graphics.BitmapShader(
                    iconLayer,
                    Shader.TileMode.CLAMP,
                    Shader.TileMode.CLAMP
                ),
                gradientShader,
                PorterDuff.Mode.SRC_IN
            )
        }
        renderCanvas.drawRect(viewRect, composedPaint)
    }

    private fun computePathLength(): Float {
        pathMeasure.setPath(borderPath, true)
        return pathMeasure.length
    }

    private fun loadBorderIcon(@DrawableRes resId: Int): Bitmap? {
        if (resId == 0) return null
        val drawable = AppCompatResources.getDrawable(context, resId) ?: return null
        val iconSize = (borderWidthPx * 2.3f).toInt()
            .coerceAtLeast((9f * density).toInt())
            .coerceAtMost((18f * density).toInt())
        return try {
            drawable.toBitmap(iconSize, iconSize).let { src ->
                if (src.config == Bitmap.Config.ARGB_8888) src else src.copy(Bitmap.Config.ARGB_8888, false)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun recycleBitmap(bitmap: Bitmap?) {
        if (bitmap != null && !bitmap.isRecycled) {
            bitmap.recycle()
        }
    }

    private fun ensureIconMaskBitmap(w: Int, h: Int): Bitmap? {
        val current = iconMaskBitmap
        if (current != null && !current.isRecycled && current.width == w && current.height == h) {
            return current
        }
        recycleBitmap(iconMaskBitmap)
        return createBitmap(w, h).also {
            iconMaskBitmap = it
            iconMaskCanvas = Canvas(it)
        }
    }

    companion object {
        private val DEFAULT_COLORS = intArrayOf(
            0xFFFF0080.toInt(),
            0xFF8000FF.toInt(),
            0xFF00B4FF.toInt(),
            0xFF00FF85.toInt()
        )
    }
}
