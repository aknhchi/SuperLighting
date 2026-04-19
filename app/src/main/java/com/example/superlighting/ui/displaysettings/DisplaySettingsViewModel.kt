package com.example.superlighting.ui.displaysettings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DisplaySettingsViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DisplaySettingsUiState())
    val uiState: StateFlow<DisplaySettingsUiState> = _uiState.asStateFlow()

    init {
        observeConfig()
    }

    fun onAction(action: DisplaySettingsAction) {
        when (action) {
            is DisplaySettingsAction.SetAllAppsEnabled -> save {
                repository.setAllAppsEnabled(action.enabled)
            }
            is DisplaySettingsAction.SetHomeScreenEnabled -> save {
                repository.setHomeScreenEnabled(action.enabled)
            }
            is DisplaySettingsAction.SetNotificationEnabled -> save {
                repository.setNotificationEnabled(action.enabled)
            }
            is DisplaySettingsAction.SetNotificationSourceMode -> save {
                repository.saveNotificationSourceMode(action.mode)
            }
            is DisplaySettingsAction.SetNotificationSelectedPackages -> save {
                repository.saveNotificationSelectedPackages(action.packages)
            }
            is DisplaySettingsAction.SetNotificationDurationSec -> save {
                repository.saveNotificationDisplayDurationSec(action.seconds)
            }
            is DisplaySettingsAction.SetNotificationHideContent -> save {
                repository.saveNotificationHideContent(action.enabled)
            }
            is DisplaySettingsAction.SetShowWhileCharging -> save {
                repository.saveShowWhileCharging(action.enabled)
            }
            is DisplaySettingsAction.SetDisableBelowBatteryEnabled -> save {
                repository.saveDisableBelowBatteryEnabled(action.enabled)
            }
            is DisplaySettingsAction.SetDisableBelowBatteryPercent -> save {
                repository.saveDisableBelowBatteryPercent(action.percent)
            }
            is DisplaySettingsAction.SetQuietHoursEnabled -> save {
                repository.saveQuietHoursEnabled(action.enabled)
            }
            is DisplaySettingsAction.SetQuietHoursStartMinutes -> save {
                repository.saveQuietHoursStartMinutes(action.minutes)
            }
            is DisplaySettingsAction.SetQuietHoursEndMinutes -> save {
                repository.saveQuietHoursEndMinutes(action.minutes)
            }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                _uiState.update { it.copy(config = config) }
            }
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
        }
    }

    fun clampDuration(seconds: Int): Int {
        return seconds.coerceIn(
            EdgeLightingConfig.MIN_NOTIFICATION_DURATION_SEC,
            EdgeLightingConfig.MAX_NOTIFICATION_DURATION_SEC
        )
    }

    fun clampBatteryPercent(percent: Int): Int {
        return percent.coerceIn(
            EdgeLightingConfig.MIN_BATTERY_THRESHOLD_PERCENT,
            EdgeLightingConfig.MAX_BATTERY_THRESHOLD_PERCENT
        )
    }
}
