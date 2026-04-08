package com.example.superlighting.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.service.EdgeLightingService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@AndroidEntryPoint
class CallStateReceiver : BroadcastReceiver() {

    @Inject
    lateinit var edgeConfigRepository: EdgeConfigRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        Timber.d("CallStateReceiver received state: $state")

        scope.launch {
            val config = edgeConfigRepository.getEdgeConfig().first()
            if (!config.isCallerIdEnabled) return@launch

            val serviceIntent = Intent(context, EdgeLightingService::class.java).apply {
                if (state == TelephonyManager.EXTRA_STATE_RINGING) {
                    action = EdgeLightingService.ACTION_SHOW_TEMPORARY
                } else if (state == TelephonyManager.EXTRA_STATE_IDLE || state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
                    action = EdgeLightingService.ACTION_HIDE_TEMPORARY
                }
            }

            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    context.startForegroundService(serviceIntent)
                } else {
                    context.startService(serviceIntent)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to start EdgeLightingService from CallStateReceiver")
            }
        }
    }
}
