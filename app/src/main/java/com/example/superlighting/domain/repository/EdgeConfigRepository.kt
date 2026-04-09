package com.example.superlighting.domain.repository

import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.engine.EdgeLightingConfig
import kotlinx.coroutines.flow.Flow

/**
 * Interface Repository — Domain layer contract.
 * Data layer (EdgeConfigRepositoryImpl) PHẢI implement interface này.
 * Tuyệt đối cấm đặt logic Android SDK trong domain.
 */
interface EdgeConfigRepository {

    /** Lấy cấu hình Edge Lighting hiện tại (reactive flow từ DataStore) */
    fun getEdgeConfig(): Flow<EdgeLightingConfig>

    /** Lấy danh sách preset màu sắc */
    fun getColorPresets(): List<EdgePreset>

    /** Lưu preset màu được chọn */
    suspend fun saveColorPreset(index: Int)

    /** Lưu độ rộng viền (dp) */
    suspend fun saveBorderWidth(width: Float)

    /** Lưu tốc độ animation (ms) */
    suspend fun saveAnimationDuration(duration: Long)

    /** Lưu bán kính bo góc (dp) */
    suspend fun saveCornerRadius(radius: Float)

    suspend fun setAllAppsEnabled(enabled: Boolean)
    suspend fun setCallerIdEnabled(enabled: Boolean)
    suspend fun setNotificationEnabled(enabled: Boolean)
    suspend fun setHomeScreenEnabled(enabled: Boolean)
}
