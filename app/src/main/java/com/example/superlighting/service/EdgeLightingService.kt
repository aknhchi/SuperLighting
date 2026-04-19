package com.example.superlighting.service

import android.Manifest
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
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.core.content.ContextCompat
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
import com.example.superlighting.ui.notification.NotificationDisplayStore
import com.example.superlighting.util.HomeScreenDetector
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Calendar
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
    private var isDeviceCharging = false
    private var batteryLevelPercent = 100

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

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_BATTERY_CHANGED) return
            updateBatteryState(intent)
            updateViewVisibility()
        }
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "edge_lighting_channel"
        private const val CHANNEL_NAME = "Edge Lighting"
        private const val WAKE_NOTIFICATION_ID = 1002
        private const val WAKE_CHANNEL_ID = "edge_lighting_wake_channel"
        private const val WAKE_CHANNEL_NAME = "Edge Lighting Wake Alerts"
        private const val HOME_SCREEN_POLL_INTERVAL_MS = 750L
        private const val WAKE_LOCK_TIMEOUT_MS = 2500L
        private const val WAKE_ACTIVITY_RETRY_DELAY_MS = 650L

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
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?.let(::updateBatteryState)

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
        unregisterReceiverSafe(batteryReceiver)
        removeOverlayView()
        super.onDestroy()
    }

    private fun handleNotificationTrigger() {
        val config = currentConfig ?: return
        if (!config.isNotificationEnabled) return
        if (isBlockedByDisplayRules(config)) {
            Timber.d("Notification trigger blocked by display rules")
            return
        }

        isTempShowByNotification = true
        updateViewVisibility()
        notificationHandler.removeCallbacks(notificationHideRunnable)
        notificationHandler.postDelayed(
            notificationHideRunnable,
            resolveNotificationDisplayDurationMs(config)
        )

        if (shouldLaunchNotificationActivity()) {
            if (isScreenInteractive) {
                NotificationActivity.start(this)
            } else {
                wakeScreenBestEffort()
                postWakeNotification()
                retryOpenNotificationActivityAfterWake()
            }
        }
    }

    private fun shouldLaunchNotificationActivity(): Boolean {
        return isScreenLocked && !isTempShowByCaller
    }

    @Suppress("DEPRECATION")
    private fun wakeScreenBestEffort() {
        val powerManager = getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isInteractive) return

        runCatching {
            val wakeLock = powerManager.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "SuperLighting:NotifyWake"
            )
            wakeLock.setReferenceCounted(false)
            wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS)
            Timber.d("Wake lock acquired for notification trigger")
        }.onFailure { throwable ->
            Timber.w(throwable, "Failed to acquire wake lock for notification")
        }
    }

    private fun postWakeNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Timber.d("Skip wake notification: POST_NOTIFICATIONS not granted")
            return
        }

        val displayItem = NotificationDisplayStore.currentItem.value
        val launchIntent = Intent(this, NotificationActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            WAKE_NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = displayItem?.appName?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notification_edge_title)
        val text = displayItem?.text?.takeIf { it.isNotBlank() }
            ?: getString(R.string.notification_edge_text)

        val wakeNotification = NotificationCompat.Builder(this, WAKE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_edge_lighting)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(contentPendingIntent)
            .build()

        getSystemService(NotificationManager::class.java)
            ?.notify(WAKE_NOTIFICATION_ID, wakeNotification)
    }

    private fun retryOpenNotificationActivityAfterWake() {
        notificationHandler.postDelayed(
            {
                refreshScreenState()
                if (shouldLaunchNotificationActivity() && isScreenInteractive) {
                    NotificationActivity.start(this)
                }
            },
            WAKE_ACTIVITY_RETRY_DELAY_MS
        )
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
        val blockedByRules = isBlockedByDisplayRules(config)
        val shouldShowOnLockScreen = shouldShowOnLockScreen(config)
        val activeMode = if (blockedByRules) null else resolveActiveMode(config)
        val shouldShow = activeMode != null

        if (isAppForeground) {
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

    private fun resolveNotificationDisplayDurationMs(config: EdgeLightingConfig): Long {
        return config.notificationDisplayDurationSec
            .coerceIn(
                EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC,
                EdgeLightingConfig.MAX_NOTIFICATION_DURATION_SEC
            ) * 1000L
    }

    private fun isBlockedByDisplayRules(config: EdgeLightingConfig): Boolean {
        if (config.quietHoursEnabled &&
            isWithinQuietHours(config.quietHoursStartMinutes, config.quietHoursEndMinutes)
        ) {
            return true
        }
        if (config.showWhileCharging && !isDeviceCharging) {
            return true
        }
        if (config.disableBelowBatteryEnabled &&
            batteryLevelPercent < config.disableBelowBatteryPercent
        ) {
            return true
        }
        return false
    }

    private fun isWithinQuietHours(startMinutes: Int, endMinutes: Int): Boolean {
        val now = currentMinutesOfDay()
        return if (startMinutes <= endMinutes) {
            now in startMinutes until endMinutes
        } else {
            now >= startMinutes || now < endMinutes
        }
    }

    private fun currentMinutesOfDay(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
    }

    private fun updateBatteryState(intent: Intent) {
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        isDeviceCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level >= 0 && scale > 0) {
            batteryLevelPercent = ((level * 100f) / scale).toInt().coerceIn(0, 100)
        }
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
            return
        }

        // Poll trên background thread để không block Main Thread
        homeScreenPollingJob = lifecycleScope.launch(Dispatchers.Default) {
            while (isActive) {
                val homeVisible = HomeScreenDetector.isHomeScreenForeground(
                    this@EdgeLightingService
                )
                if (isHomeScreenForeground != homeVisible) {
                    withContext(Dispatchers.Main) {
                        isHomeScreenForeground = homeVisible
                        updateViewVisibility()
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

    private fun unregisterReceiverSafe(receiver: BroadcastReceiver) {
        runCatching {
            unregisterReceiver(receiver)
        }.onFailure { throwable ->
            Timber.w(throwable, "Receiver already unregistered")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Edge Lighting is running in background"
                setShowBadge(false)
            }
            val wakeChannel = NotificationChannel(
                WAKE_CHANNEL_ID,
                WAKE_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Wake alert for incoming notifications"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                enableVibration(true)
                enableLights(true)
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(serviceChannel)
            notificationManager.createNotificationChannel(wakeChannel)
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
