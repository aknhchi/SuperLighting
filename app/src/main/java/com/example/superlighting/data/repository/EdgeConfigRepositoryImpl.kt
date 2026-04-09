package com.example.superlighting.data.repository

import com.example.superlighting.data.local.EdgePresetData
import com.example.superlighting.data.preferences.EdgePreferencesManager
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation Repository — Data layer.
 * Delegate tới DataStore (EdgePreferencesManager) và Local data (EdgePresetData).
 * PHẢI được bind trong RepositoryModule (@Binds) để Hilt inject vào ViewModel.
 */
@Singleton
class EdgeConfigRepositoryImpl @Inject constructor(
    private val preferencesManager: EdgePreferencesManager
) : EdgeConfigRepository {

    override fun getEdgeConfig(): Flow<EdgeLightingConfig> {
        return preferencesManager.edgeConfig
    }

    override fun getColorPresets(): List<EdgePreset> {
        return EdgePresetData.getAllPresets()
    }

    override suspend fun saveColorPreset(index: Int) {
        preferencesManager.saveColorPreset(index)
    }

    override suspend fun saveBorderWidth(width: Float) {
        preferencesManager.saveBorderWidth(width)
    }

    override suspend fun saveAnimationDuration(duration: Long) {
        preferencesManager.saveAnimationDuration(duration)
    }

    override suspend fun saveCornerRadius(radius: Float) {
        preferencesManager.saveCornerRadius(radius)
    }

    override suspend fun setAllAppsEnabled(enabled: Boolean) {
        preferencesManager.setAllAppsEnabled(enabled)
    }

    override suspend fun setCallerIdEnabled(enabled: Boolean) {
        preferencesManager.setCallerIdEnabled(enabled)
    }

    override suspend fun setNotificationEnabled(enabled: Boolean) {
        preferencesManager.setNotificationEnabled(enabled)
    }

    override suspend fun setHomeScreenEnabled(enabled: Boolean) {
        preferencesManager.setHomeScreenEnabled(enabled)
    }
}
