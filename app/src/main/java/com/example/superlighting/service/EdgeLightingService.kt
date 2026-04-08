package com.example.superlighting.service

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.view.ViewCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.example.superlighting.MainActivity
import com.example.superlighting.R
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class EdgeLightingService : LifecycleService() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private var edgeLightingView: EdgeLightingView? = null
    private var windowManager: WindowManager? = null
    private var currentConfig: EdgeLightingConfig? = null
    private lateinit var notificationStandbyController: NotificationStandbyController

    private var isTempShowByCaller = false
    private var isScreenLocked = false
    private var isScreenInteractive = true
    private var currentPresentation: OverlayPresentation? = null

    private val notificationHandler = Handler(Looper.getMainLooper())
    private val notificationHideRunnable = Runnable {
        notificationStandbyController.hideNotification()
        updateViewVisibility()
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshScreenState()
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                notificationStandbyController.onUserPresent()
            }
            updateViewVisibility()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "edge_lighting_channel"
        private const val CHANNEL_NAME = "Edge Lighting"
        private const val NOTIFICATION_DISPLAY_DURATION_MS = 10_000L

        const val ACTION_SHOW_TEMPORARY = "ACTION_SHOW_TEMPORARY_CALL"
        const val ACTION_HIDE_TEMPORARY = "ACTION_HIDE_TEMPORARY_CALL"
        const val ACTION_SHOW_NOTIFICATION = "ACTION_SHOW_NOTIFICATION"
    }

    override fun onCreate() {
        super.onCreate()
        Timber.d("EdgeLightingService onCreate")

        notificationStandbyController = NotificationStandbyController(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()

        val notification = createNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenStateReceiver, filter)

        refreshScreenState()
        observeConfigChanges()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        refreshScreenState()

        when (intent?.action) {
            ACTION_SHOW_TEMPORARY -> {
                isTempShowByCaller = true
                notificationStandbyController.onCallBecameActive()
                updateViewVisibility()
            }
            ACTION_HIDE_TEMPORARY -> {
                isTempShowByCaller = false
                updateViewVisibility()
            }
            ACTION_SHOW_NOTIFICATION -> {
                notificationStandbyController.onNotificationTriggered(
                    isScreenInteractive = isScreenInteractive,
                    isCallActive = isTempShowByCaller
                )
                updateViewVisibility()
                notificationHandler.removeCallbacks(notificationHideRunnable)
                notificationHandler.postDelayed(
                    notificationHideRunnable,
                    NOTIFICATION_DISPLAY_DURATION_MS
                )
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        Timber.d("EdgeLightingService onDestroy")
        notificationHandler.removeCallbacks(notificationHideRunnable)
        unregisterReceiver(screenStateReceiver)
        notificationStandbyController.release()
        removeOverlayView()
        super.onDestroy()
    }

    private fun observeConfigChanges() {
        lifecycleScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                currentConfig = config
                Timber.d(
                    "Config updated. allApp=${config.isAllAppsEnabled}, " +
                        "caller=${config.isCallerIdEnabled}, notification=${config.isNotificationEnabled}, " +
                        "lock=${config.isLockScreenEnabled}"
                )
                edgeLightingView?.updateConfig(config)
                updateViewVisibility()
            }
        }
    }

    private fun updateViewVisibility() {
        val config = currentConfig ?: return
        val isNotificationVisible =
            config.isNotificationEnabled && notificationStandbyController.isNotificationVisible()
        val shouldShow = config.isAllAppsEnabled ||
            (config.isCallerIdEnabled && isTempShowByCaller) ||
            isNotificationVisible ||
            (config.isLockScreenEnabled && isScreenLocked)

        if (!shouldShow) {
            removeOverlayView()
            if (!config.isAllAppsEnabled &&
                !config.isCallerIdEnabled &&
                !config.isNotificationEnabled &&
                !config.isLockScreenEnabled
            ) {
                stopSelf()
            }
            return
        }

        val presentation = resolvePresentation(config)
        if (edgeLightingView == null) {
            addOverlayView(presentation)
            return
        }

        edgeLightingView?.updateConfig(config)
        applyPresentation(presentation)
        updateOverlayWindowMode(presentation)
    }

    private fun resolvePresentation(config: EdgeLightingConfig): OverlayPresentation {
        val baseShowOnLockScreen =
            (config.isLockScreenEnabled && isScreenLocked) ||
                (config.isCallerIdEnabled && isTempShowByCaller && isScreenLocked)
        return notificationStandbyController.resolvePresentation(baseShowOnLockScreen)
    }

    private fun addOverlayView(presentation: OverlayPresentation) {
        edgeLightingView = EdgeLightingView(this)
        currentConfig?.let { edgeLightingView?.updateConfig(it) }
        applyPresentation(presentation)

        try {
            windowManager?.addView(edgeLightingView, createOverlayLayoutParams(presentation))
            currentPresentation = presentation

            @Suppress("DEPRECATION")
            run {
                edgeLightingView?.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }

            edgeLightingView?.let(ViewCompat::requestApplyInsets)
            edgeLightingView?.startAnimation()
            Timber.d("Overlay view added successfully: $presentation")
        } catch (e: Exception) {
            Timber.e(e, "Failed to add overlay view")
        }
    }

    private fun applyPresentation(presentation: OverlayPresentation) {
        val view = edgeLightingView ?: return
        view.setBackgroundColor(presentation.backgroundColor)
        view.isClickable = presentation.isTouchable
        if (presentation.isTouchable) {
            view.setOnClickListener {
                notificationHandler.removeCallbacks(notificationHideRunnable)
                notificationStandbyController.hideNotification()
                updateViewVisibility()
            }
        } else {
            view.setOnClickListener(null)
        }
    }

    private fun updateOverlayWindowMode(presentation: OverlayPresentation) {
        if (edgeLightingView == null || currentPresentation == presentation) return

        try {
            windowManager?.updateViewLayout(
                edgeLightingView,
                createOverlayLayoutParams(presentation)
            )
            edgeLightingView?.let(ViewCompat::requestApplyInsets)
            currentPresentation = presentation
            Timber.d("Overlay presentation updated: $presentation")
        } catch (e: Exception) {
            Timber.e(e, "Failed to update overlay view params")
        }
    }

    private fun createOverlayLayoutParams(
        presentation: OverlayPresentation
    ): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        if (!presentation.isTouchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        if (presentation.showOnLockScreen) {
            flags = flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        }
        if (presentation.keepScreenOn) {
            flags = flags or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        }

        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun refreshScreenState() {
        val powerManager = getSystemService(PowerManager::class.java)
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        isScreenInteractive = powerManager?.isInteractive ?: true
        val isKeyguardLocked = keyguardManager?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                it.isDeviceLocked || it.isKeyguardLocked
            } else {
                it.isKeyguardLocked
            }
        } ?: false

        isScreenLocked = !isScreenInteractive || isKeyguardLocked
    }

    private fun removeOverlayView() {
        if (edgeLightingView != null) {
            try {
                edgeLightingView?.stopAnimation()
                windowManager?.removeView(edgeLightingView)
            } catch (e: Exception) {
                Timber.e(e, "Failed to remove overlay view")
            }
            edgeLightingView = null
            currentPresentation = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Edge Lighting is running in background"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Edge Lighting")
            .setContentText("Edge lighting is active")
            .setSmallIcon(R.drawable.ic_edge_lighting)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }
}
