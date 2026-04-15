package com.example.superlighting.util

import android.content.res.Resources
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Shader
import android.text.TextPaint
import android.view.View
import android.widget.TextView

/**
 * Extension chống double-click / spam click — chặn mọi lượt chạm liên tiếp < 500ms.
 * Sử dụng: view.setOnSingleClickListener { doSomething() }
 */
fun View.setOnSingleClickListener(debounceTime: Long = 500L, action: (View) -> Unit) {
    var lastClickTime = 0L
    setOnClickListener { view ->
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastClickTime >= debounceTime) {
            lastClickTime = currentTime
            action(view)
        }
    }
}

fun TextView.setTextColorGradient() {
    val paint: TextPaint = paint

    val textShader: Shader = LinearGradient(
        0f, 0f, 0f, textSize,
        intArrayOf(
            Color.parseColor("#76D77F"),
            Color.parseColor("#CAE57C")
        ), null, Shader.TileMode.CLAMP
    )
    paint.shader = textShader
}

fun View.visible() {
    visibility = View.VISIBLE
}

fun View.gone() {
    visibility = View.GONE
}

fun View.invisible() {
    visibility = View.INVISIBLE
}

/** Chuyển đổi dp sang pixel */
val Float.dpToPx: Float
    get() = this * Resources.getSystem().displayMetrics.density

val Int.dpToPx: Int
    get() = (this * Resources.getSystem().displayMetrics.density).toInt()
