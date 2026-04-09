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
import android.graphics.Point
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
import com.example.superlighting.ui.notification.NotificationActivity
import com.example.superlighting.util.HomeScreenDetector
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

    private var isTempShowByCaller = false
    private var isTempShowByNotification = false
    private var isScreenLocked = false
    private var isScreenInteractive = true
    private var isHomeScreenForeground = false
    private var isOverlayShowingOnLockScreen = false

    private val notificationHandler = Handler(Looper.getMainLooper())
    private val homeScreenHandler = Handler(Looper.getMainLooper())
    private val notificationHideRunnable = Runnable {
        isTempShowByNotification = false
        updateViewVisibility()
    }
    private val homeScreenCheckRunnable = object : Runnable {
        override fun run() {
            val shouldTrack =
                currentConfig?.isHomeScreenEnabled == true && isScreenInteractive && !isScreenLocked
            if (!shouldTrack) {
                isHomeScreenForeground = false
                return
            }

            val homeVisible = HomeScreenDetector.isHomeScreenForeground(this@EdgeLightingService)
            if (isHomeScreenForeground != homeVisible) {
                isHomeScreenForeground = homeVisible
                updateViewVisibility()
            }

            homeScreenHandler.postDelayed(this, HOME_SCREEN_POLL_INTERVAL_MS)
        }
    }

    private val screenStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            refreshScreenState()
            updateViewVisibility()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "edge_lighting_channel"
        private const val CHANNEL_NAME = "Edge Lighting"
        private const val NOTIFICATION_DISPLAY_DURATION_MS = 10_000L
        private const val HOME_SCREEN_POLL_INTERVAL_MS = 750L

        const val ACTION_SHOW_TEMPORARY = "ACTION_SHOW_TEMPORARY_CALL"
        const val ACTION_HIDE_TEMPORARY = "ACTION_HIDE_TEMPORARY_CALL"
        const val ACTION_SHOW_NOTIFICATION = "ACTION_SHOW_NOTIFICATION"
    }

    override fun onCreate() {
        super.onCreate()
        Timber.d("EdgeLightingService onCreate")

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
                updateViewVisibility()
            }

            ACTION_HIDE_TEMPORARY -> {
                isTempShowByCaller = false
                updateViewVisibility()
            }

            ACTION_SHOW_NOTIFICATION -> handleNotificationTrigger()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        Timber.d("EdgeLightingService onDestroy")
        notificationHandler.removeCallbacks(notificationHideRunnable)
        homeScreenHandler.removeCallbacks(homeScreenCheckRunnable)
        unregisterReceiver(screenStateReceiver)
        removeOverlayView()
        super.onDestroy()
    }

    private fun handleNotificationTrigger() {
        if (currentConfig?.isNotificationEnabled == false) return

        if (shouldLaunchNotificationActivity()) {
            isTempShowByNotification = false
            NotificationActivity.start(this)
            return
        }

        isTempShowByNotification = true
        updateViewVisibility()
        notificationHandler.removeCallbacks(notificationHideRunnable)
        notificationHandler.postDelayed(notificationHideRunnable, NOTIFICATION_DISPLAY_DURATION_MS)
    }

    private fun shouldLaunchNotificationActivity(): Boolean {
        return isScreenLocked && !isTempShowByCaller
    }

    private fun observeConfigChanges() {
        lifecycleScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                currentConfig = config
                Timber.d(
                    "Config updated. allApp=${config.isAllAppsEnabled}, " +
                        "caller=${config.isCallerIdEnabled}, notification=${config.isNotificationEnabled}, " +
                        "home=${config.isHomeScreenEnabled}"
                )

                edgeLightingView?.updateConfig(config)
                updateHomeScreenTracking()
                updateViewVisibility()
            }
        }
    }

    private fun updateViewVisibility() {
        val config = currentConfig ?: return
        val shouldShowOnLockScreen = shouldShowOnLockScreen(config)
        val shouldShow = config.isAllAppsEnabled ||
            (config.isHomeScreenEnabled && isHomeScreenForeground) ||
            (config.isCallerIdEnabled && isTempShowByCaller) ||
            (config.isNotificationEnabled && isTempShowByNotification)

        if (shouldShow) {
            val overlayView = edgeLightingView
            if (overlayView == null || !overlayView.isAttachedToWindow) {
                removeOverlayView()
                addOverlayView(shouldShowOnLockScreen)
            } else {
                overlayView.updateConfig(config)
                updateOverlayWindowMode(shouldShowOnLockScreen)
            }
            return
        }

        removeOverlayView()

        if (!config.isAllAppsEnabled &&
            !config.isHomeScreenEnabled &&
            !config.isCallerIdEnabled &&
            !config.isNotificationEnabled
        ) {
            stopSelf()
        }
    }

    private fun shouldShowOnLockScreen(config: EdgeLightingConfig): Boolean {
        val isIncomingCallOnLockedScreen =
            config.isCallerIdEnabled && isTempShowByCaller && isScreenLocked
        return isIncomingCallOnLockedScreen
    }

    private fun addOverlayView(showOnLockScreen: Boolean) {
        val overlayView = EdgeLightingView(this).also { createdView ->
            currentConfig?.let(createdView::updateConfig)
        }

        try {
            windowManager?.addView(overlayView, createOverlayLayoutParams(showOnLockScreen))
            edgeLightingView = overlayView
            isOverlayShowingOnLockScreen = showOnLockScreen

            @Suppress("DEPRECATION")
            run {
                overlayView.systemUiVisibility =
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                        View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                        View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            }

            ViewCompat.requestApplyInsets(overlayView)
            overlayView.startAnimation()
            Timber.d("Overlay view added successfully, lockScreen=$showOnLockScreen")
        } catch (e: Exception) {
            edgeLightingView = null
            Timber.e(e, "Failed to add overlay view")
        }
    }

    private fun updateOverlayWindowMode(showOnLockScreen: Boolean) {
        if (edgeLightingView == null || isOverlayShowingOnLockScreen == showOnLockScreen) return

        try {
            windowManager?.updateViewLayout(
                edgeLightingView,
                createOverlayLayoutParams(showOnLockScreen)
            )
            isOverlayShowingOnLockScreen = showOnLockScreen
            edgeLightingView?.let(ViewCompat::requestApplyInsets)
            Timber.d("Overlay view params updated, lockScreen=$showOnLockScreen")
        } catch (e: Exception) {
            Timber.e(e, "Failed to update overlay view params")
        }
    }

    private fun createOverlayLayoutParams(showOnLockScreen: Boolean): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }
        val overlaySize = resolveOverlayDisplaySize()

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        @Suppress("DEPRECATION")
        run {
            flags = flags or WindowManager.LayoutParams.FLAG_LAYOUT_IN_OVERSCAN
        }

        if (showOnLockScreen) {
            flags = flags or WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        }

        return WindowManager.LayoutParams(
            overlaySize.first,
            overlaySize.second,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                setFitInsetsTypes(0)
                setFitInsetsSides(0)
                setFitInsetsIgnoringVisibility(true)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun resolveOverlayDisplaySize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager?.maximumWindowMetrics?.bounds
            (bounds?.width() ?: WindowManager.LayoutParams.MATCH_PARENT) to
                (bounds?.height() ?: WindowManager.LayoutParams.MATCH_PARENT)
        } else {
            @Suppress("DEPRECATION")
            val display = windowManager?.defaultDisplay
            val point = Point()
            @Suppress("DEPRECATION")
            display?.getRealSize(point)
            val width = point.x.takeIf { it > 0 } ?: WindowManager.LayoutParams.MATCH_PARENT
            val height = point.y.takeIf { it > 0 } ?: WindowManager.LayoutParams.MATCH_PARENT
            width to height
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
        updateHomeScreenTracking()
    }

    private fun updateHomeScreenTracking() {
        val shouldTrack =
            currentConfig?.isHomeScreenEnabled == true && isScreenInteractive && !isScreenLocked

        homeScreenHandler.removeCallbacks(homeScreenCheckRunnable)

        if (!shouldTrack) {
            isHomeScreenForeground = false
            return
        }

        homeScreenHandler.post(homeScreenCheckRunnable)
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
            isOverlayShowingOnLockScreen = false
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
