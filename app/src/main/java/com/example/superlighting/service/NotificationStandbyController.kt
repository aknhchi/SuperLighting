package com.example.superlighting.service

import android.content.Context
import android.graphics.Color
import android.os.PowerManager
import timber.log.Timber

data class OverlayPresentation(
    val showOnLockScreen: Boolean,
    val isTouchable: Boolean,
    val keepScreenOn: Boolean,
    val backgroundColor: Int
) {
    companion object {
        fun standard(showOnLockScreen: Boolean): OverlayPresentation {
            return OverlayPresentation(
                showOnLockScreen = showOnLockScreen,
                isTouchable = false,
                keepScreenOn = false,
                backgroundColor = Color.TRANSPARENT
            )
        }

        fun standby(): OverlayPresentation {
            return OverlayPresentation(
                showOnLockScreen = true,
                isTouchable = true,
                keepScreenOn = true,
                backgroundColor = Color.BLACK
            )
        }
    }
}

class NotificationStandbyController(
    private val context: Context
) {

    companion object {
        private const val WAKE_DURATION_MS = 5_000L
    }

    private var isNotificationVisible = false
    private var isStandbyVisible = false
    private var wakeLock: PowerManager.WakeLock? = null

    fun onNotificationTriggered(isScreenInteractive: Boolean, isCallActive: Boolean) {
        isNotificationVisible = true
        isStandbyVisible = !isScreenInteractive && !isCallActive
        if (isStandbyVisible) {
            acquireWakeLock()
        } else {
            releaseWakeLock()
        }
    }

    fun onCallBecameActive() {
        if (isStandbyVisible) {
            isStandbyVisible = false
            releaseWakeLock()
        }
    }

    fun onUserPresent() {
        if (isStandbyVisible) {
            isStandbyVisible = false
            releaseWakeLock()
        }
    }

    fun hideNotification() {
        isNotificationVisible = false
        isStandbyVisible = false
        releaseWakeLock()
    }

    fun isNotificationVisible(): Boolean = isNotificationVisible

    fun resolvePresentation(baseShowOnLockScreen: Boolean): OverlayPresentation {
        return if (isStandbyVisible) {
            OverlayPresentation.standby()
        } else {
            OverlayPresentation.standard(showOnLockScreen = baseShowOnLockScreen)
        }
    }

    fun release() {
        releaseWakeLock()
    }

    private fun acquireWakeLock() {
        val powerManager = context.getSystemService(PowerManager::class.java) ?: return
        if (wakeLock?.isHeld == true) return

        @Suppress("DEPRECATION")
        val flags = PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
            PowerManager.ACQUIRE_CAUSES_WAKEUP or
            PowerManager.ON_AFTER_RELEASE

        wakeLock = powerManager.newWakeLock(flags, "${context.packageName}:notification-standby").apply {
            setReferenceCounted(false)
            acquire(WAKE_DURATION_MS)
        }
        Timber.d("Notification standby wake lock acquired")
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) {
                lock.release()
                Timber.d("Notification standby wake lock released")
            }
        }
        wakeLock = null
    }
}
