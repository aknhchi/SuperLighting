package com.example.superlighting.ui.customize.dialog

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

class GradientBoardView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private var hueColor: Int = Color.RED
    private var thumbX: Float = 0f
    private var thumbY: Float = 0f
    private var isInitialized = false

    var onColorChanged: ((Int) -> Unit)? = null

    fun setHue(color: Int) {
        hueColor = color
        updateShader()
        invalidate()
        dispatchColor()
    }

    val currentColor: Int
        get() {
            if (width == 0 || height == 0) return hueColor
            val sat = thumbX / width.toFloat()
            val value = 1f - (thumbY / height.toFloat())
            val hsv = FloatArray(3)
            Color.colorToHSV(hueColor, hsv)
            hsv[1] = sat
            hsv[2] = value
            return Color.HSVToColor(hsv)
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!isInitialized) {
            thumbX = w.toFloat()
            thumbY = 0f
            isInitialized = true
        }
        updateShader()
        dispatchColor()
    }

    private fun updateShader() {
        if (width == 0 || height == 0) return
        val valShader = LinearGradient(0f, 0f, 0f, height.toFloat(), Color.WHITE, Color.BLACK, Shader.TileMode.CLAMP)
        val satShader = LinearGradient(0f, 0f, width.toFloat(), 0f, Color.WHITE, hueColor, Shader.TileMode.CLAMP)
        val composeShader = ComposeShader(valShader, satShader, PorterDuff.Mode.MULTIPLY)
        paint.shader = composeShader
    }

    private val thumbDrawable by lazy {
        androidx.core.content.ContextCompat.getDrawable(context, com.example.superlighting.R.drawable.thumb)
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        thumbDrawable?.let {
            val radius = 30 // adjust size
            it.setBounds((thumbX - radius).toInt(), (thumbY - radius).toInt(), (thumbX + radius).toInt(), (thumbY + radius).toInt())
            it.draw(canvas)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                thumbX = event.x.coerceIn(0f, width.toFloat())
                thumbY = event.y.coerceIn(0f, height.toFloat())
                invalidate()
                dispatchColor()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun dispatchColor() {
        onColorChanged?.invoke(currentColor)
    }
}
