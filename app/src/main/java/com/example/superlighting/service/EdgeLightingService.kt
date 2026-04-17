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
import com.example.superlighting.domain.model.EdgeLightingMode
import com.example.superlighting.domain.model.EdgeLightingModeProfiles
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import com.example.superlighting.engine.EdgeLightingView
import com.example.superlighting.ui.notification.NotificationActivity
import com.example.superlighting.util.HomeScreenDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class EdgeLightingService : LifecycleService() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private var edgeLightingView: EdgeLightingView? = null
    private var windowManager: WindowManager? = null
    private var currentConfig: EdgeLightingConfig? = null
    private var currentModeProfiles: EdgeLightingModeProfiles = EdgeLightingModeProfiles()
    private var hasLoadedModeProfiles: Boolean = false
    private var activeRenderMode: EdgeLightingMode? = null

    private var isTempShowByCaller = false
    private var isTempShowByNotification = false
    private var isScreenLocked = false
    private var isScreenInteractive = true
    private var isHomeScreenForeground = false
    private var isAppForeground = false
    private var isOverlayShowingOnLockScreen = false
    private var homeNotVisibleSinceMs: Long? = null
    private var homeUnknownSinceMs: Long? = null

    private val notificationHandler = Handler(Looper.getMainLooper())
    private val notificationHideRunnable = Runnable {
        isTempShowByNotification = false
        updateViewVisibility()
    }
    private var homeScreenPollingJob: Job? = null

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
        private const val HOME_SCREEN_FALSE_GRACE_MS = 6_000L
        private const val HOME_SCREEN_UNKNOWN_HOLD_MS = 20_000L

        const val ACTION_SHOW_TEMPORARY = "ACTION_SHOW_TEMPORARY_CALL"
        const val ACTION_HIDE_TEMPORARY = "ACTION_HIDE_TEMPORARY_CALL"
        const val ACTION_SHOW_NOTIFICATION = "ACTION_SHOW_NOTIFICATION"
        const val ACTION_APP_FOREGROUND = "ACTION_APP_FOREGROUND"
        const val ACTION_APP_BACKGROUND = "ACTION_APP_BACKGROUND"

        @Volatile
        private var running = false

        fun isRunning(): Boolean = running
    }

    override fun onCreate() {
        super.onCreate()
        running = true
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
        observeModeProfiles()
        observeRealtimeConfigChanges()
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

            ACTION_APP_FOREGROUND -> {
                isAppForeground = true
                updateViewVisibility()
            }

            ACTION_APP_BACKGROUND -> {
                isAppForeground = false
                updateViewVisibility()
            }
        }

        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        Timber.d("EdgeLightingService onDestroy")
        notificationHandler.removeCallbacks(notificationHideRunnable)
        homeScreenPollingJob?.cancel()
        homeScreenPollingJob = null
        unregisterReceiver(screenStateReceiver)
        removeOverlayView()
        super.onDestroy()
    }

    private fun handleNotificationTrigger() {
        if (currentConfig?.isNotificationEnabled == false) return

        isTempShowByNotification = true
        updateViewVisibility()
        notificationHandler.removeCallbacks(notificationHideRunnable)
        notificationHandler.postDelayed(notificationHideRunnable, NOTIFICATION_DISPLAY_DURATION_MS)

        if (shouldLaunchNotificationActivity()) {
            NotificationActivity.start(this)
        }
    }

    private fun shouldLaunchNotificationActivity(): Boolean {
        return isScreenLocked && !isTempShowByCaller
    }

    private fun observeConfigChanges() {
        lifecycleScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                currentConfig = config
                if (!hasLoadedModeProfiles) {
                    currentModeProfiles = EdgeLightingModeProfiles.fromSingleConfig(config)
                }
                Timber.d(
                    "Config updated. allApp=${config.isAllAppsEnabled}, " +
                        "caller=${config.isCallerIdEnabled}, notification=${config.isNotificationEnabled}, " +
                        "home=${config.isHomeScreenEnabled}"
                )

                updateHomeScreenTracking()
                updateViewVisibility()
            }
        }
    }

    private fun observeModeProfiles() {
        lifecycleScope.launch {
            edgeConfigRepository.getModeProfiles().collect { profiles ->
                currentModeProfiles = profiles
                hasLoadedModeProfiles = true
                updateViewVisibility()
            }
        }
    }

    private fun observeRealtimeConfigChanges() {
        lifecycleScope.launch {
            EdgeLightingLiveConfigBus.updates.collect { config ->
                edgeLightingView?.updateConfig(config)
            }
        }
    }

    private fun updateViewVisibility() {
        val config = currentConfig ?: return
        val shouldShowOnLockScreen = shouldShowOnLockScreen(config)
        val activeMode = resolveActiveMode(config)
        val shouldShow = activeMode != null

        if (isAppForeground) {
            if (edgeLightingView != null) {
                Timber.d("Overlay hidden: app in foreground")
            }
            removeOverlayView()
            return
        }

        if (shouldShow) {
            val renderMode = activeMode ?: return
            val renderConfig = currentModeProfiles.get(renderMode)
            val overlayView = edgeLightingView
            if (overlayView == null || !overlayView.isAttachedToWindow) {
                removeOverlayView()
                addOverlayView(shouldShowOnLockScreen, renderConfig, renderMode)
            } else {
                updateOverlayWindowMode(shouldShowOnLockScreen)
                applyOverlayConfig(renderMode, renderConfig)
            }
            return
        }

        if (edgeLightingView != null) {
            Timber.d(
                "Overlay hidden: no active mode " +
                    "(allApps=${config.isAllAppsEnabled}, " +
                    "homeEnabled=${config.isHomeScreenEnabled}, homeForeground=$isHomeScreenForeground, " +
                    "callerEnabled=${config.isCallerIdEnabled}, callerTrigger=$isTempShowByCaller, " +
                    "notifyEnabled=${config.isNotificationEnabled}, notifyTrigger=$isTempShowByNotification)"
            )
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

    private fun resolveActiveMode(config: EdgeLightingConfig): EdgeLightingMode? {
        if (config.isCallerIdEnabled && isTempShowByCaller) {
            return EdgeLightingMode.CALLER_ID
        }
        if (config.isNotificationEnabled && isTempShowByNotification) {
            return EdgeLightingMode.NOTIFICATION
        }
        if (config.isHomeScreenEnabled && isHomeScreenForeground) {
            return EdgeLightingMode.HOME_SCREEN
        }
        if (config.isAllAppsEnabled) {
            return EdgeLightingMode.ALL_APPS
        }
        return null
    }

    private fun shouldShowOnLockScreen(config: EdgeLightingConfig): Boolean {
        val isIncomingCallOnLockedScreen =
            config.isCallerIdEnabled && isTempShowByCaller && isScreenLocked
        val isNotificationOnLockedScreen =
            config.isNotificationEnabled && isTempShowByNotification && isScreenLocked
        return isIncomingCallOnLockedScreen || isNotificationOnLockedScreen
    }

    private fun addOverlayView(
        showOnLockScreen: Boolean,
        renderConfig: EdgeLightingConfig,
        renderMode: EdgeLightingMode
    ) {
        val overlayView = EdgeLightingView(this).also { createdView ->
            createdView.updateConfig(renderConfig)
        }

        try {
            windowManager?.addView(overlayView, createOverlayLayoutParams(showOnLockScreen))
            edgeLightingView = overlayView
            isOverlayShowingOnLockScreen = showOnLockScreen
            activeRenderMode = renderMode

            // Force edge-to-edge: không cho hệ thống đẩy padding vào
            overlayView.fitsSystemWindows = false
            overlayView.setPadding(0, 0, 0, 0)

            @Suppress("DEPRECATION")
            overlayView.systemUiVisibility =
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                    View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY

            ViewCompat.requestApplyInsets(overlayView)
            overlayView.startAnimation()
            Timber.d("Overlay view added successfully, lockScreen=$showOnLockScreen")
        } catch (e: Exception) {
            edgeLightingView = null
            activeRenderMode = null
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

    private fun applyOverlayConfig(mode: EdgeLightingMode, renderConfig: EdgeLightingConfig) {
        if (activeRenderMode != mode) {
            Timber.d("Overlay render mode switched: $activeRenderMode -> $mode")
        }
        edgeLightingView?.updateConfig(renderConfig)
        activeRenderMode = mode
    }

    private fun createOverlayLayoutParams(showOnLockScreen: Boolean): WindowManager.LayoutParams {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_OVERLAY
        }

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

        val displaySize = resolveRealDisplaySize()

        return WindowManager.LayoutParams(
            displaySize.first,
            displaySize.second,
            overlayType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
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

    /**
     * Lấy kích thước THẬT của màn hình vật lý (bao gồm cả status bar + nav bar).
     * Không dùng MATCH_PARENT vì trên nhiều thiết bị Android sẽ resolve nó
     * thành kích thước "app window" (trừ nav bar), gây ra hiện tượng bị cắt.
     */
    private fun resolveRealDisplaySize(): Pair<Int, Int> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = windowManager?.maximumWindowMetrics?.bounds
            val w = bounds?.width() ?: resources.displayMetrics.widthPixels
            val h = bounds?.height() ?: resources.displayMetrics.heightPixels
            w to h
        } else {
            @Suppress("DEPRECATION")
            val display = windowManager?.defaultDisplay
            val point = Point()
            @Suppress("DEPRECATION")
            display?.getRealSize(point)
            val w = point.x.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
            val h = point.y.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
            w to h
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

        homeScreenPollingJob?.cancel()
        homeScreenPollingJob = null

        if (!shouldTrack) {
            isHomeScreenForeground = false
            homeNotVisibleSinceMs = null
            homeUnknownSinceMs = null
            return
        }

        // Poll trên background thread để không block Main Thread
        homeScreenPollingJob = lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                val now = System.currentTimeMillis()
                when (HomeScreenDetector.resolveHomeScreenState(this@EdgeLightingService)) {
                    HomeScreenDetector.HomeScreenState.HOME -> {
                        homeNotVisibleSinceMs = null
                        homeUnknownSinceMs = null
                        if (!isHomeScreenForeground) {
                            withContext(Dispatchers.Main) {
                                if (!isHomeScreenForeground) {
                                    isHomeScreenForeground = true
                                    Timber.d("Home foreground confirmed")
                                    updateViewVisibility()
                                }
                            }
                        }
                    }

                    HomeScreenDetector.HomeScreenState.NOT_HOME -> {
                        homeUnknownSinceMs = null
                        if (homeNotVisibleSinceMs == null) {
                            homeNotVisibleSinceMs = now
                        }
                        val elapsed = now - (homeNotVisibleSinceMs ?: now)
                        if (isHomeScreenForeground && elapsed >= HOME_SCREEN_FALSE_GRACE_MS) {
                            withContext(Dispatchers.Main) {
                                if (isHomeScreenForeground) {
                                    isHomeScreenForeground = false
                                    Timber.d("Home foreground lost after ${elapsed}ms")
                                    updateViewVisibility()
                                }
                            }
                        }
                    }

                    HomeScreenDetector.HomeScreenState.UNKNOWN -> {
                        homeNotVisibleSinceMs = null
                        if (homeUnknownSinceMs == null) {
                            homeUnknownSinceMs = now
                        }
                        val elapsed = now - (homeUnknownSinceMs ?: now)
                        if (isHomeScreenForeground && elapsed >= HOME_SCREEN_UNKNOWN_HOLD_MS) {
                            withContext(Dispatchers.Main) {
                                if (isHomeScreenForeground) {
                                    isHomeScreenForeground = false
                                    Timber.d("Home foreground unknown for ${elapsed}ms, hiding overlay")
                                    updateViewVisibility()
                                }
                            }
                        }
                    }
                }
                delay(HOME_SCREEN_POLL_INTERVAL_MS)
            }
        }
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
            activeRenderMode = null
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
