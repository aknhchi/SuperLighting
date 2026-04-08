package com.example.superlighting.util

import android.content.res.Resources
import android.view.View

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
