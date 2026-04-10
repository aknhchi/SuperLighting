package com.example.superlighting.ui.customize

import androidx.lifecycle.viewModelScope
import com.example.superlighting.base.BaseViewModel
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BackgroundItemType
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.NotchType
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CustomizeViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : BaseViewModel() {

    companion object {
        private const val BACKGROUND_PREVIEW_LIMIT = 5
        private const val GALLERY_ITEM_ID = -1000
        private const val MORE_ITEM_ID = -1001
    }

    private val _uiState = MutableStateFlow(CustomizeUiState())
    val uiState: StateFlow<CustomizeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<CustomizeUiEvent>()
    val events: SharedFlow<CustomizeUiEvent> = _events.asSharedFlow()

    private var sliderDebounceJob: Job? = null
    private var allRemoteBackgrounds: List<BackgroundItem> = emptyList()

    init {
        loadInitialData()
        observeConfig()
        observeBackgrounds()
        syncBackgrounds()
    }

    private fun loadInitialData() {
        val presets = repository.getColorPresets()
        val borderStyleItems = BorderStyleData.getItemsByCategory("animal")

        _uiState.update { state ->
            state.copy(
                presets = presets,
                borderStyleItems = borderStyleItems
            )
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                _uiState.update { state ->
                    state.copy(
                        config = config,
                        colorMode = deriveColorMode(config),
                        selectedBorderStyleCategory = config.borderStyleCategory.replaceFirstChar {
                            it.uppercaseChar()
                        }
                    )
                }
                updateBackgroundPreviewItems(config)
            }
        }
    }

    private fun observeBackgrounds() {
        viewModelScope.launch {
            repository.getBackgrounds().collect { backgrounds ->
                allRemoteBackgrounds = backgrounds
                if (backgrounds.isNotEmpty()) {
                    _uiState.update { it.copy(isBackgroundLoading = false) }
                }
                updateBackgroundPreviewItems(_uiState.value.config)
            }
        }
    }

    private fun syncBackgrounds() {
        viewModelScope.launch {
            repository.syncBackgrounds()
            _uiState.update { it.copy(isBackgroundLoading = false) }
        }
    }

    fun onAction(action: CustomizeAction) {
        when (action) {
            is CustomizeAction.SelectColorMode -> handleColorMode(action.mode)
            is CustomizeAction.SelectColorPreset -> saveAction { repository.saveColorPreset(action.index) }
            is CustomizeAction.ChangeAnimSpeed -> debounceSave {
                repository.saveAnimationDuration(action.value.toLong())
            }
            is CustomizeAction.ChangeBorderSize -> debounceSave {
                repository.saveBorderWidth(action.value)
            }
            is CustomizeAction.ChangeRadiusBottom -> debounceSave {
                repository.saveCornerRadiusBottom(action.value)
            }
            is CustomizeAction.ChangeRadiusTop -> debounceSave {
                repository.saveCornerRadius(action.value)
            }
            is CustomizeAction.SelectAnimDirection -> saveAction {
                repository.saveAnimDirection(action.direction)
            }
            is CustomizeAction.SelectBorderStyleCategory -> handleBorderStyleCategory(action.category)
            is CustomizeAction.SelectBorderStyle -> saveAction {
                repository.saveBorderStyleId(action.id)
            }
            is CustomizeAction.ToggleNotch -> saveAction {
                repository.saveNotchEnabled(action.enabled)
            }
            is CustomizeAction.SelectNotchType -> saveAction {
                repository.saveNotchType(action.type.key)
                if (action.type != NotchType.FULL) {
                    repository.saveNotchEnabled(true)
                } else {
                    repository.saveNotchEnabled(false)
                }
            }
            is CustomizeAction.ChangeNotchWidthTop -> debounceSave {
                repository.saveNotchWidthTop(action.value)
            }
            is CustomizeAction.ChangeNotchWidthBottom -> debounceSave {
                repository.saveNotchWidthBottom(action.value)
            }
            is CustomizeAction.ChangeNotchHeight -> debounceSave {
                repository.saveNotchHeight(action.value)
            }
            is CustomizeAction.ChangeNotchRadiusTop -> debounceSave {
                repository.saveNotchRadiusTop(action.value)
            }
            is CustomizeAction.ChangeNotchRadiusBottom -> debounceSave {
                repository.saveNotchRadiusBottom(action.value)
            }
            // Hole / Infinity
            is CustomizeAction.SelectHoleShape -> saveAction {
                repository.saveHoleShape(action.shape)
            }
            is CustomizeAction.ChangeHolePosH -> debounceSave {
                repository.saveHolePosH(action.value)
            }
            is CustomizeAction.ChangeHolePosV -> debounceSave {
                repository.saveHolePosV(action.value)
            }
            is CustomizeAction.ChangeHoleRadius -> debounceSave {
                repository.saveHoleRadius(action.value)
            }
            is CustomizeAction.ChangeHoleWidth -> debounceSave {
                repository.saveHoleWidth(action.value)
            }
            is CustomizeAction.ChangeHoleLength -> debounceSave {
                repository.saveHoleLength(action.value)
            }
            is CustomizeAction.ChangeHoleCorner -> debounceSave {
                repository.saveHoleCorner(action.value)
            }
            is CustomizeAction.SelectBackground -> saveAction {
                repository.saveBackgroundId(action.id)
            }
            is CustomizeAction.ToggleBackgroundEnabled -> handleBackgroundToggle(action.enabled)
            CustomizeAction.OpenGallery -> emitEvent(CustomizeUiEvent.OpenGalleryPicker)
            CustomizeAction.OpenBackgroundLibrary -> emitEvent(CustomizeUiEvent.OpenBackgroundLibrary)
        }
    }

    private fun handleColorMode(mode: ColorMode) {
        _uiState.update { it.copy(colorMode = mode) }
    }

    private fun handleBorderStyleCategory(category: String) {
        val items = BorderStyleData.getItemsByCategory(category)
        _uiState.update { state ->
            state.copy(
                selectedBorderStyleCategory = category,
                borderStyleItems = items
            )
        }
        saveAction { repository.saveBorderStyleCategory(category.lowercase()) }
    }

    private fun handleBackgroundToggle(enabled: Boolean) {
        saveAction {
            val config = _uiState.value.config
            when {
                !enabled -> repository.saveBackgroundId(EdgeLightingConfig.BACKGROUND_NONE_ID)
                config.backgroundId == EdgeLightingConfig.BACKGROUND_CUSTOM_ID &&
                    config.backgroundUri.isNotBlank() -> {
                    repository.saveCustomBackground(config.backgroundUri)
                }
                config.backgroundId > 0 -> repository.saveBackgroundId(config.backgroundId)
                else -> repository.saveBackgroundId(
                    allRemoteBackgrounds.firstOrNull()?.id ?: EdgeLightingConfig.BACKGROUND_NONE_ID
                )
            }
        }
    }

    private fun updateBackgroundPreviewItems(config: EdgeLightingConfig) {
        val selectedId = config.backgroundId
        val visibleBackgrounds = when {
            selectedId <= 0 -> allRemoteBackgrounds.take(BACKGROUND_PREVIEW_LIMIT)
            else -> {
                val selectedBackground = allRemoteBackgrounds.find { it.id == selectedId }
                if (
                    selectedBackground == null ||
                    allRemoteBackgrounds.take(BACKGROUND_PREVIEW_LIMIT).any { it.id == selectedId }
                ) {
                    allRemoteBackgrounds.take(BACKGROUND_PREVIEW_LIMIT)
                } else {
                    buildList {
                        add(selectedBackground)
                        addAll(
                            allRemoteBackgrounds
                                .asSequence()
                                .filterNot { it.id == selectedId }
                                .take(BACKGROUND_PREVIEW_LIMIT - 1)
                                .toList()
                        )
                    }
                }
            }
        }

        val overflowCount = (allRemoteBackgrounds.size - visibleBackgrounds.size).coerceAtLeast(0)
        val overflowLabel = when {
            overflowCount > 99 -> "99+"
            overflowCount > 0 -> "$overflowCount+"
            else -> ""
        }

        val items = buildList {
            add(
                BackgroundItem(
                    id = GALLERY_ITEM_ID,
                    name = "Gallery",
                    thumbnailUrl = config.backgroundUri,
                    imageUrl = config.backgroundUri,
                    itemType = BackgroundItemType.GALLERY
                )
            )
            addAll(visibleBackgrounds)
            if (overflowLabel.isNotBlank()) {
                add(
                    BackgroundItem(
                        id = MORE_ITEM_ID,
                        name = "More",
                        itemType = BackgroundItemType.MORE,
                        badgeText = overflowLabel
                    )
                )
            }
        }

        _uiState.update { it.copy(backgroundItems = items) }
    }

    private fun saveAction(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    private fun emitEvent(event: CustomizeUiEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }

    private fun debounceSave(block: suspend () -> Unit) {
        sliderDebounceJob?.cancel()
        sliderDebounceJob = viewModelScope.launch {
            delay(300L)
            block()
        }
    }

    private fun deriveColorMode(config: EdgeLightingConfig): ColorMode {
        return when (config.colors.size) {
            1 -> ColorMode.ONE_COLOR
            2 -> ColorMode.TWO_COLOR
            3 -> ColorMode.THREE_COLOR
            4 -> ColorMode.FOUR_COLOR
            else -> ColorMode.FOUR_COLOR
        }
    }
}
