package com.example.superlighting.ui.home

import androidx.lifecycle.viewModelScope
import com.example.superlighting.base.BaseViewModel
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel cho HomeFragment — quản lý EdgeLightingConfig state.
 * Sử dụng StateFlow (không LiveData) theo chuẩn android-kotlin-expert.
 * Inject Repository qua constructor — Hilt tự động resolve.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val edgeConfigRepository: EdgeConfigRepository
) : BaseViewModel() {

    private val _configState = MutableStateFlow(EdgeLightingConfig())
    val configState: StateFlow<EdgeLightingConfig> = _configState.asStateFlow()

    /** Danh sách 4 preset màu để hiển thị trên UI */
    val colorPresets: List<EdgePreset> = edgeConfigRepository.getColorPresets()

    init {
        // Subscribe reactive config từ DataStore
        viewModelScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                _configState.value = config
            }
        }
    }

    fun selectColorPreset(index: Int) {
        viewModelScope.launch {
            edgeConfigRepository.saveColorPreset(index)
        }
    }

    fun updateBorderWidth(width: Float) {
        viewModelScope.launch {
            edgeConfigRepository.saveBorderWidth(width)
        }
    }

    fun updateAnimationDuration(duration: Long) {
        viewModelScope.launch {
            edgeConfigRepository.saveAnimationDuration(duration)
        }
    }

    fun setAllAppsEnabled(enabled: Boolean) {
        viewModelScope.launch { edgeConfigRepository.setAllAppsEnabled(enabled) }
    }

    fun setCallerIdEnabled(enabled: Boolean) {
        viewModelScope.launch { edgeConfigRepository.setCallerIdEnabled(enabled) }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch { edgeConfigRepository.setNotificationEnabled(enabled) }
    }

    fun setLockScreenEnabled(enabled: Boolean) {
        viewModelScope.launch { edgeConfigRepository.setLockScreenEnabled(enabled) }
    }
}
