package com.example.superlighting.ui.home

import androidx.lifecycle.viewModelScope
import com.example.superlighting.base.BaseViewModel
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val edgeConfigRepository: EdgeConfigRepository
) : BaseViewModel() {

    private val _configState = MutableStateFlow(EdgeLightingConfig())
    val configState: StateFlow<EdgeLightingConfig> = _configState.asStateFlow()

    private val _events = MutableSharedFlow<HomeUiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<HomeUiEvent> = _events.asSharedFlow()

    val colorPresets: List<EdgePreset> = edgeConfigRepository.getColorPresets()

    private var lastServiceState: Boolean? = null

    init {
        viewModelScope.launch {
            edgeConfigRepository.getEdgeConfig().collect { config ->
                _configState.value = config

                val shouldRunService = config.isAllAppsEnabled ||
                    config.isCallerIdEnabled ||
                    config.isNotificationEnabled ||
                    config.isHomeScreenEnabled

                if (lastServiceState != shouldRunService) {
                    lastServiceState = shouldRunService
                    _events.tryEmit(HomeUiEvent.SyncServiceState(shouldRunService))
                }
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
        viewModelScope.launch {
            edgeConfigRepository.setAllAppsEnabled(enabled)
        }
    }

    fun setCallerIdEnabled(enabled: Boolean) {
        viewModelScope.launch {
            edgeConfigRepository.setCallerIdEnabled(enabled)
        }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        viewModelScope.launch {
            edgeConfigRepository.setNotificationEnabled(enabled)
        }
    }

    fun setHomeScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            edgeConfigRepository.setHomeScreenEnabled(enabled)
        }
    }
}
