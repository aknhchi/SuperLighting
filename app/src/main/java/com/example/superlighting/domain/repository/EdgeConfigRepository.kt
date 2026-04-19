package com.example.superlighting.domain.repository

import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.EdgeLightingMode
import com.example.superlighting.domain.model.EdgeLightingModeProfiles
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.engine.EdgeLightingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

interface EdgeConfigRepository {

    fun getEdgeConfig(): Flow<EdgeLightingConfig>
    fun getModeProfiles(): Flow<EdgeLightingModeProfiles>

    fun getColorPresets(): List<EdgePreset>

    fun getBackgrounds(): Flow<List<BackgroundItem>>
    fun getBackgroundsPagingRandom(types: Set<Int> = emptySet()): Flow<PagingData<BackgroundItem>>
    suspend fun getRandomBackgrounds(limit: Int, types: Set<Int> = emptySet()): List<BackgroundItem>

    suspend fun syncBackgrounds()

    suspend fun saveColorPreset(index: Int)
    suspend fun saveCustomColors(colors: List<Int>)
    suspend fun saveBorderWidth(width: Float)
    suspend fun saveEdgeInset(inset: Float)
    suspend fun saveAnimationDuration(duration: Long)
    suspend fun saveInnerCornerRadius(radius: Float)
    suspend fun saveOuterCornerRadius(radius: Float)
    suspend fun saveAnimDirection(direction: AnimDirection)

    suspend fun saveNotchEnabled(enabled: Boolean)
    suspend fun saveNotchType(type: String)
    suspend fun saveNotchWidthTop(value: Float)
    suspend fun saveNotchWidthBottom(value: Float)
    suspend fun saveNotchHeight(value: Float)
    suspend fun saveNotchRadiusTop(value: Float)
    suspend fun saveNotchRadiusBottom(value: Float)

    suspend fun saveBorderStyleCategory(category: String)
    suspend fun saveBorderStyleId(id: Int)

    // Hole / Infinity
    suspend fun saveHoleShape(shape: String)
    suspend fun saveHolePosH(value: Float)
    suspend fun saveHolePosV(value: Float)
    suspend fun saveHoleRadius(value: Float)
    suspend fun saveHoleWidth(value: Float)
    suspend fun saveHoleLength(value: Float)
    suspend fun saveHoleCorner(value: Float)

    suspend fun saveInfinityShape(shape: String)
    suspend fun saveInfinityWidth(value: Float)
    suspend fun saveInfinityHeight(value: Float)
    suspend fun saveInfinityRadiusTop(value: Float)
    suspend fun saveInfinityRadiusBottom(value: Float)

    suspend fun saveBackgroundId(id: Int)
    suspend fun saveCustomBackground(uri: String)

    suspend fun setAllAppsEnabled(enabled: Boolean)
    suspend fun setCallerIdEnabled(enabled: Boolean)
    suspend fun setNotificationEnabled(enabled: Boolean)
    suspend fun setHomeScreenEnabled(enabled: Boolean)
    suspend fun saveNotificationSourceMode(mode: String)
    suspend fun saveNotificationSelectedPackages(packages: List<String>)
    suspend fun saveNotificationDisplayDurationSec(seconds: Int)
    suspend fun saveNotificationHideContent(enabled: Boolean)
    suspend fun saveShowWhileCharging(enabled: Boolean)
    suspend fun saveDisableBelowBatteryEnabled(enabled: Boolean)
    suspend fun saveDisableBelowBatteryPercent(percent: Int)
    suspend fun saveQuietHoursEnabled(enabled: Boolean)
    suspend fun saveQuietHoursStartMinutes(minutes: Int)
    suspend fun saveQuietHoursEndMinutes(minutes: Int)
    suspend fun saveModeProfile(mode: EdgeLightingMode, config: EdgeLightingConfig)
}
