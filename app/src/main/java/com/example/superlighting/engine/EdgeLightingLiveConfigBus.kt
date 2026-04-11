package com.example.superlighting.engine

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * In-memory bus cho cập nhật EdgeLightingConfig realtime.
 * Dùng để đẩy thay đổi khi kéo slider mà không cần chờ DataStore round-trip.
 */
object EdgeLightingLiveConfigBus {
    private val _updates = MutableSharedFlow<EdgeLightingConfig>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    val updates: SharedFlow<EdgeLightingConfig> = _updates.asSharedFlow()

    fun publish(config: EdgeLightingConfig) {
        _updates.tryEmit(config)
    }
}
