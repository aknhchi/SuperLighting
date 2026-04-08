package com.example.superlighting.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.service.ServiceController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class BootStateReceiver : BroadcastReceiver() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        val pendingResult = goAsync()
        scope.launch {
            try {
                val config = edgeConfigRepository.getEdgeConfig().first()
                if (config.isAllAppsEnabled || config.isLockScreenEnabled) {
                    ServiceController.startEdgeLighting(context.applicationContext)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to restore service state after boot/update")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
