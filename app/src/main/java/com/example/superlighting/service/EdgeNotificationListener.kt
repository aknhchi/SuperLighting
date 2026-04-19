package com.example.superlighting.service

import android.app.Notification
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.createBitmap
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.ui.notification.NotificationDisplayItem
import com.example.superlighting.ui.notification.NotificationDisplayStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class EdgeNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        super.onNotificationPosted(sbn)

        if (shouldIgnoreNotification(sbn)) return

        scope.launch {
            val config = edgeConfigRepository.getEdgeConfig().first()
            if (!config.isNotificationEnabled) return@launch
            if (shouldSkipBySourceMode(config, sbn.packageName)) return@launch

            Timber.d("Notification posted from: ${sbn.packageName}")
            buildDisplayItem(sbn)?.let(NotificationDisplayStore::update)

            val serviceIntent = Intent(applicationContext, EdgeLightingService::class.java).apply {
                action = EdgeLightingService.ACTION_SHOW_NOTIFICATION
            }

            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    applicationContext.startForegroundService(serviceIntent)
                } else {
                    applicationContext.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to start EdgeLightingService from NotificationListener")
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        super.onNotificationRemoved(sbn)
        NotificationDisplayStore.clearIfMatches(sbn.key)
    }

    private fun buildDisplayItem(sbn: StatusBarNotification): NotificationDisplayItem? {
        val appName = resolveAppName(sbn.packageName)
        val title = resolveTitle(sbn.notification, appName)
        val text = resolveText(sbn.notification)
        return NotificationDisplayItem(
            notificationKey = sbn.key,
            packageName = sbn.packageName,
            appName = appName,
            title = title,
            text = text,
            iconBitmap = resolveNotificationIcon(sbn)
        )
    }

    private fun resolveTitle(notification: Notification, fallback: String): String {
        val title = notification.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()
        return if (title.isNullOrBlank()) fallback else title
    }

    private fun resolveText(notification: Notification): String {
        val bigText = notification.extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        if (!bigText.isNullOrBlank()) return bigText

        val text = notification.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        if (!text.isNullOrBlank()) return text

        val subText = notification.extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim()
        return subText.orEmpty()
    }

    private fun resolveNotificationIcon(sbn: StatusBarNotification): Bitmap? {
        val notification = sbn.notification

        notification.getLargeIcon()?.loadDrawable(this)?.let(::drawableToBitmap)?.let { return it }
        notification.smallIcon?.loadDrawable(this)?.let(::drawableToBitmap)?.let { return it }

        return try {
            packageManager.getApplicationIcon(sbn.packageName)?.let(::drawableToBitmap)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    private fun resolveAppName(packageName: String): String {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
    }

    private fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return drawable.bitmap
        }

        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun shouldIgnoreNotification(sbn: StatusBarNotification): Boolean {
        if (sbn.packageName == packageName || sbn.packageName == "android") return true
        if (sbn.isOngoing) return true
        return sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
    }

    private fun shouldSkipBySourceMode(config: EdgeLightingConfig, packageName: String): Boolean {
        return when (config.notificationSourceMode) {
            EdgeLightingConfig.NOTIFICATION_SOURCE_SELECTED_APPS -> {
                config.notificationSelectedPackages.none { it == packageName }
            }
            else -> false
        }
    }
}
