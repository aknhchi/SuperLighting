package com.example.superlighting.ui.applysuccess

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class ApplySuccessUiState(
    val edgeConfig: EdgeLightingConfig? = null,
    val recommendedBackgrounds: List<BackgroundItem> = emptyList(),
    val previewSource: String = "",
    val isEdgeMode: Boolean = false,
    val isReady: Boolean = false
)

@HiltViewModel
class ApplySuccessViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val edgeConfigRepository: EdgeConfigRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ApplySuccessUiState(
            previewSource = savedStateHandle.get<String>("preview_source").orEmpty(),
            isEdgeMode = savedStateHandle.get<Boolean>("is_edge_mode") ?: false
        )
    )
    val uiState: StateFlow<ApplySuccessUiState> = _uiState.asStateFlow()

    init {
        loadConfig()
        loadRecommended()
    }

    private fun loadConfig() {
        viewModelScope.launch {
            try {
                edgeConfigRepository.getEdgeConfig().collect { config ->
                    _uiState.update { it.copy(edgeConfig = config, isReady = true) }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error loading edge config in ApplySuccessViewModel")
            }
        }
    }

    private fun loadRecommended() {
        viewModelScope.launch {
            try {
                val backgrounds = edgeConfigRepository.getRandomBackgrounds(10, emptySet())
                _uiState.update { it.copy(recommendedBackgrounds = backgrounds) }
            } catch (e: Exception) {
                Timber.e(e, "Error loading recommended backgrounds")
            }
        }
    }
}
