package com.example.superlighting.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.example.superlighting.data.local.EdgePresetData
import com.example.superlighting.data.mapper.toDomain
import com.example.superlighting.data.mapper.toEntity
import com.example.superlighting.data.preferences.EdgePreferencesManager
import com.example.superlighting.data.retrofit.ApiRetrofit
import com.example.superlighting.data.room.dao.BackgroundDao
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.EdgeLightingMode
import com.example.superlighting.domain.model.EdgeLightingModeProfiles
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.AnimDirection
import com.example.superlighting.engine.EdgeLightingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EdgeConfigRepositoryImpl @Inject constructor(
    private val preferencesManager: EdgePreferencesManager,
    private val backgroundDao: BackgroundDao,
    private val apiRetrofit: ApiRetrofit
) : EdgeConfigRepository {

    override fun getEdgeConfig(): Flow<EdgeLightingConfig> = preferencesManager.edgeConfig
    override fun getModeProfiles(): Flow<EdgeLightingModeProfiles> = preferencesManager.modeProfiles

    override fun getColorPresets(): List<EdgePreset> = EdgePresetData.getAllPresets()

    override fun getBackgrounds(): Flow<List<BackgroundItem>> {
        return backgroundDao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getBackgroundsPagingRandom(types: Set<Int>): Flow<PagingData<BackgroundItem>> {
        val normalizedTypes = types.filter { it > 0 }.distinct()
        return Pager(
            config = PagingConfig(
                pageSize = 21,
                initialLoadSize = 21,
                prefetchDistance = 6,
                enablePlaceholders = true
            ),
            pagingSourceFactory = {
                if (normalizedTypes.isEmpty()) {
                    backgroundDao.getPagingRandom()
                } else {
                    backgroundDao.getPagingRandomByTypes(normalizedTypes)
                }
            }
        ).flow.map { pagingData ->
            pagingData.map { it.toDomain() }
        }
    }

    override suspend fun getRandomBackgrounds(limit: Int, types: Set<Int>): List<BackgroundItem> {
        return withContext(Dispatchers.IO) {
            if (limit <= 0) return@withContext emptyList()

            val entities = if (types.isEmpty()) {
                backgroundDao.getRandom(limit)
            } else {
                backgroundDao.getRandomByTypes(types.toList(), limit)
            }
            entities.map { it.toDomain() }
        }
    }

    override suspend fun syncBackgrounds() {
        withContext(Dispatchers.IO) {
            runCatching {
                val remoteItems = apiRetrofit.getBackgrounds()
                    .map { it.toEntity() }
                backgroundDao.upsertAll(remoteItems)
            }.onFailure { throwable ->
                Timber.w(throwable, "Failed to sync remote backgrounds")
            }
        }
    }

    override suspend fun saveColorPreset(index: Int) {
        preferencesManager.saveColorPreset(index)
    }

    override suspend fun saveCustomColors(colors: List<Int>) {
        preferencesManager.saveCustomColors(colors)
    }

    override suspend fun saveBorderWidth(width: Float) {
        preferencesManager.saveBorderWidth(width)
    }

    override suspend fun saveEdgeInset(inset: Float) {
        preferencesManager.saveEdgeInset(inset)
    }

    override suspend fun saveAnimationDuration(duration: Long) {
        preferencesManager.saveAnimationDuration(duration)
    }

    override suspend fun saveInnerCornerRadius(radius: Float) {
        preferencesManager.saveInnerCornerRadius(radius)
    }

    override suspend fun saveOuterCornerRadius(radius: Float) {
        preferencesManager.saveOuterCornerRadius(radius)
    }

    override suspend fun saveAnimDirection(direction: AnimDirection) {
        preferencesManager.saveAnimDirection(direction)
    }

    override suspend fun saveNotchEnabled(enabled: Boolean) {
        preferencesManager.saveNotchEnabled(enabled)
    }

    override suspend fun saveNotchType(type: String) {
        preferencesManager.saveNotchType(type)
    }

    override suspend fun saveNotchWidthTop(value: Float) {
        preferencesManager.saveNotchWidthTop(value)
    }

    override suspend fun saveNotchWidthBottom(value: Float) {
        preferencesManager.saveNotchWidthBottom(value)
    }

    override suspend fun saveNotchHeight(value: Float) {
        preferencesManager.saveNotchHeight(value)
    }

    override suspend fun saveNotchRadiusTop(value: Float) {
        preferencesManager.saveNotchRadiusTop(value)
    }

    override suspend fun saveNotchRadiusBottom(value: Float) {
        preferencesManager.saveNotchRadiusBottom(value)
    }

    override suspend fun saveBorderStyleCategory(category: String) {
        preferencesManager.saveBorderStyleCategory(category)
    }

    override suspend fun saveBorderStyleId(id: Int) {
        preferencesManager.saveBorderStyleId(id)
    }

    // Hole / Infinity
    override suspend fun saveHoleShape(shape: String) = preferencesManager.saveHoleShape(shape)
    override suspend fun saveHolePosH(value: Float) = preferencesManager.saveHolePosH(value)
    override suspend fun saveHolePosV(value: Float) = preferencesManager.saveHolePosV(value)
    override suspend fun saveHoleRadius(value: Float) = preferencesManager.saveHoleRadius(value)
    override suspend fun saveHoleWidth(value: Float) = preferencesManager.saveHoleWidth(value)
    override suspend fun saveHoleLength(value: Float) = preferencesManager.saveHoleLength(value)
    override suspend fun saveHoleCorner(value: Float) = preferencesManager.saveHoleCorner(value)

    // Infinity
    override suspend fun saveInfinityShape(shape: String) = preferencesManager.saveInfinityShape(shape)
    override suspend fun saveInfinityWidth(value: Float) = preferencesManager.saveInfinityWidth(value)
    override suspend fun saveInfinityHeight(value: Float) = preferencesManager.saveInfinityHeight(value)
    override suspend fun saveInfinityRadiusTop(value: Float) = preferencesManager.saveInfinityRadiusTop(value)
    override suspend fun saveInfinityRadiusBottom(value: Float) = preferencesManager.saveInfinityRadiusBottom(value)

    override suspend fun saveBackgroundId(id: Int) {
        preferencesManager.saveBackgroundId(id)
    }

    override suspend fun saveCustomBackground(uri: String) {
        preferencesManager.saveCustomBackground(uri)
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

    override suspend fun saveNotificationSourceMode(mode: String) {
        preferencesManager.saveNotificationSourceMode(mode)
    }

    override suspend fun saveNotificationSelectedPackages(packages: List<String>) {
        preferencesManager.saveNotificationSelectedPackages(packages)
    }

    override suspend fun saveNotificationDisplayDurationSec(seconds: Int) {
        preferencesManager.saveNotificationDisplayDurationSec(seconds)
    }

    override suspend fun saveNotificationHideContent(enabled: Boolean) {
        preferencesManager.saveNotificationHideContent(enabled)
    }

    override suspend fun saveShowWhileCharging(enabled: Boolean) {
        preferencesManager.saveShowWhileCharging(enabled)
    }

    override suspend fun saveDisableBelowBatteryEnabled(enabled: Boolean) {
        preferencesManager.saveDisableBelowBatteryEnabled(enabled)
    }

    override suspend fun saveDisableBelowBatteryPercent(percent: Int) {
        preferencesManager.saveDisableBelowBatteryPercent(percent)
    }

    override suspend fun saveQuietHoursEnabled(enabled: Boolean) {
        preferencesManager.saveQuietHoursEnabled(enabled)
    }

    override suspend fun saveQuietHoursStartMinutes(minutes: Int) {
        preferencesManager.saveQuietHoursStartMinutes(minutes)
    }

    override suspend fun saveQuietHoursEndMinutes(minutes: Int) {
        preferencesManager.saveQuietHoursEndMinutes(minutes)
    }

    override suspend fun saveModeProfile(mode: EdgeLightingMode, config: EdgeLightingConfig) {
        preferencesManager.saveModeProfile(mode, config)
    }
}
