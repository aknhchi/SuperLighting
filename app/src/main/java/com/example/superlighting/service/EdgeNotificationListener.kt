package com.example.superlighting.service

import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.superlighting.domain.repository.EdgeConfigRepository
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

        // Không xử lý thông báo của chính hệ thống (tránh vòng lặp)
        if (sbn.packageName == packageName || sbn.packageName == "android") return
        if (sbn.isOngoing || sbn.notification.flags and android.app.Notification.FLAG_GROUP_SUMMARY != 0) return

        Timber.d("Notification posted from: ${sbn.packageName}")

        scope.launch {
            val config = edgeConfigRepository.getEdgeConfig().first()
            if (!config.isNotificationEnabled) return@launch

            // Yêu cầu Service bật viền tạm thời (ví dụ: sáng 10 giây)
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
    }
}
