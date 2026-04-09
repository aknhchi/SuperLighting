package com.example.superlighting.ui.notification

import android.graphics.Bitmap

data class NotificationDisplayItem(
    val notificationKey: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val iconBitmap: Bitmap?
)
