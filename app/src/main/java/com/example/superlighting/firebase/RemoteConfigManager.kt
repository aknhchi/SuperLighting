package com.example.superlighting.firebase

import com.example.superlighting.BuildConfig
import com.google.firebase.ktx.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import com.google.firebase.remoteconfig.ktx.remoteConfig
import timber.log.Timber

object RemoteConfigManager {
    private val remoteConfig by lazy { Firebase.remoteConfig }

    fun setUp() {
        val minimumFetchInterval = if (BuildConfig.DEBUG) 0L else 3600L
        val settings = FirebaseRemoteConfigSettings.Builder()
            .setMinimumFetchIntervalInSeconds(minimumFetchInterval)
            .build()

        remoteConfig.setConfigSettingsAsync(settings)
        remoteConfig.fetchAndActivate()
            .addOnFailureListener { error ->
                Timber.w(error, "Remote Config fetch failed")
            }
    }

    fun getString(key: String, defaultValue: String = ""): String {
        return remoteConfig.getString(key).ifBlank { defaultValue }
    }
}
