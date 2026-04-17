package com.example.superlighting.domain.model

import com.example.superlighting.engine.EdgeLightingConfig

enum class EdgeLightingMode(val key: String) {
    ALL_APPS("all_apps"),
    HOME_SCREEN("home_screen"),
    CALLER_ID("caller_id"),
    NOTIFICATION("notification");

    companion object {
        fun fromKey(key: String): EdgeLightingMode =
            entries.firstOrNull { it.key == key } ?: ALL_APPS
    }
}

data class EdgeLightingModeProfiles(
    val allApps: EdgeLightingConfig = EdgeLightingConfig(),
    val homeScreen: EdgeLightingConfig = EdgeLightingConfig(),
    val callerId: EdgeLightingConfig = EdgeLightingConfig(),
    val notification: EdgeLightingConfig = EdgeLightingConfig()
) {
    fun get(mode: EdgeLightingMode): EdgeLightingConfig {
        return when (mode) {
            EdgeLightingMode.ALL_APPS -> allApps
            EdgeLightingMode.HOME_SCREEN -> homeScreen
            EdgeLightingMode.CALLER_ID -> callerId
            EdgeLightingMode.NOTIFICATION -> notification
        }
    }

    fun put(mode: EdgeLightingMode, config: EdgeLightingConfig): EdgeLightingModeProfiles {
        return when (mode) {
            EdgeLightingMode.ALL_APPS -> copy(allApps = config)
            EdgeLightingMode.HOME_SCREEN -> copy(homeScreen = config)
            EdgeLightingMode.CALLER_ID -> copy(callerId = config)
            EdgeLightingMode.NOTIFICATION -> copy(notification = config)
        }
    }

    companion object {
        fun fromSingleConfig(config: EdgeLightingConfig): EdgeLightingModeProfiles {
            val normalized = config.asProfileConfig()
            return EdgeLightingModeProfiles(
                allApps = normalized,
                homeScreen = normalized,
                callerId = normalized,
                notification = normalized
            )
        }
    }
}

fun EdgeLightingConfig.asProfileConfig(): EdgeLightingConfig {
    return copy(
        isAllAppsEnabled = false,
        isCallerIdEnabled = false,
        isNotificationEnabled = false,
        isHomeScreenEnabled = false
    )
}

