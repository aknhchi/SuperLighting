package com.example.superlighting.ui.preview.model

import android.os.Bundle
import com.example.superlighting.engine.EdgeLightingConfig

data class PreviewModeSelection(
    val enabled: Boolean,
    val overApps: Boolean,
    val callerId: Boolean,
    val notify: Boolean,
    val homeScreen: Boolean
) {
    val hasAnyMode: Boolean
        get() = overApps || callerId || notify || homeScreen

    fun normalized(): PreviewModeSelection {
        val scoped = if (overApps) {
            // "Over apps" is exclusive with Caller ID and Home screen.
            copy(callerId = false, homeScreen = false)
        } else {
            this
        }

        if (!scoped.enabled) {
            return scoped.copy(
                overApps = false,
                callerId = false,
                notify = false,
                homeScreen = false
            )
        }
        return if (scoped.hasAnyMode) scoped else scoped.copy(enabled = false)
    }

    fun toBundle(): Bundle = Bundle().apply {
        putBoolean(KEY_ENABLED, enabled)
        putBoolean(KEY_OVER_APPS, overApps)
        putBoolean(KEY_CALLER_ID, callerId)
        putBoolean(KEY_NOTIFY, notify)
        putBoolean(KEY_HOME_SCREEN, homeScreen)
    }

    companion object {
        const val KEY_ENABLED = "enabled"
        const val KEY_OVER_APPS = "over_apps"
        const val KEY_CALLER_ID = "caller_id"
        const val KEY_NOTIFY = "notify"
        const val KEY_HOME_SCREEN = "home_screen"

        fun fromConfig(config: EdgeLightingConfig): PreviewModeSelection {
            val hasAnyMode = config.isAllAppsEnabled ||
                config.isCallerIdEnabled ||
                config.isNotificationEnabled ||
                config.isHomeScreenEnabled

            return PreviewModeSelection(
                enabled = hasAnyMode,
                overApps = config.isAllAppsEnabled,
                callerId = config.isCallerIdEnabled,
                notify = config.isNotificationEnabled,
                homeScreen = config.isHomeScreenEnabled
            )
        }

        fun fromBundle(bundle: Bundle): PreviewModeSelection {
            return PreviewModeSelection(
                enabled = bundle.getBoolean(KEY_ENABLED, false),
                overApps = bundle.getBoolean(KEY_OVER_APPS, false),
                callerId = bundle.getBoolean(KEY_CALLER_ID, false),
                notify = bundle.getBoolean(KEY_NOTIFY, false),
                homeScreen = bundle.getBoolean(KEY_HOME_SCREEN, false)
            ).normalized()
        }
    }
}
