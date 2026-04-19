package com.example.superlighting.ui.customize

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModel
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.data.local.EdgePresetData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BackgroundItemType
import com.example.superlighting.domain.model.ColorMode
import com.example.superlighting.domain.model.NotchType
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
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

import android.content.Context
import com.example.superlighting.util.DownloadAssetHelper
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class CustomizeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadAssetHelper: DownloadAssetHelper,
    private val repository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val REMOTE_TYPE_IMAGE = 1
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
    private var lastEnabledBorderStyleId: Int = 0

    init {
        loadInitialData()
        observeConfig()
        observeBackgrounds()
        syncBackgrounds()
    }

    private fun loadInitialData() {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val mode = deriveColorMode(_uiState.value.config)
            val presets = EdgePresetData.getPresetsByMode(mode)
            val defaultBorderStyles = BorderStyleData.getItemsByCategory("animal")
            _uiState.update { state ->
                state.copy(
                    colorMode = mode,
                    presets = presets,
                    borderStyleItems = defaultBorderStyles
                )
            }
        }
    }

    private fun observeConfig() {
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                if (config.borderStyleId > 0) {
                    lastEnabledBorderStyleId = config.borderStyleId
                }
                val categoryDisplay = config.borderStyleCategory.replaceFirstChar {
                    it.uppercaseChar()
                }
                val currentState = _uiState.value
                val needReloadStyles = currentState.borderStyleItems.isEmpty() ||
                    currentState.selectedBorderStyleCategory != categoryDisplay
                
                if (needReloadStyles) {
                    val newItems = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        BorderStyleData.getItemsByCategory(config.borderStyleCategory)
                    }
                    val mode = deriveColorMode(config)
                    _uiState.update { state ->
                        state.copy(
                            config = config,
                            colorMode = mode,
                            presets = EdgePresetData.getPresetsByMode(mode),
                            customColors = if (mode == ColorMode.CUSTOM) config.colors else emptyList(),
                            selectedBorderStyleCategory = categoryDisplay,
                            borderStyleItems = newItems
                        )
                    }
                } else {
                    val mode = deriveColorMode(config)
                    _uiState.update { state ->
                        state.copy(
                            config = config,
                            colorMode = mode,
                            presets = EdgePresetData.getPresetsByMode(mode),
                            customColors = if (mode == ColorMode.CUSTOM) config.colors else emptyList(),
                            selectedBorderStyleCategory = categoryDisplay
                        )
                    }
                }
                updateBackgroundPreviewItems(config)
            }
        }
    }

    fun resetBackgroundOnScreenEnter() {
        updateLocalConfig {
            it.copy(
                backgroundId = EdgeLightingConfig.BACKGROUND_NONE_ID,
                backgroundUri = ""
            )
        }
        updateBackgroundPreviewItems(_uiState.value.config)
        saveAction {
            repository.saveBackgroundId(EdgeLightingConfig.BACKGROUND_NONE_ID)
        }
    }

    private fun observeBackgrounds() {
        viewModelScope.launch {
            repository.getBackgrounds().collect { backgrounds ->
                allRemoteBackgrounds = backgrounds.filter { it.remoteType == REMOTE_TYPE_IMAGE }
                if (allRemoteBackgrounds.isNotEmpty()) {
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
            is CustomizeAction.AddCustomColor -> handleAddCustomColor(action.color)
            is CustomizeAction.RemoveCustomColor -> handleRemoveCustomColor(action.index)
            is CustomizeAction.ChangeAnimSpeed -> {
                updateLocalConfig { it.copy(animationDuration = action.value.toLong()) }
                debounceSave { repository.saveAnimationDuration(action.value.toLong()) }
            }
            is CustomizeAction.ChangeBorderSize -> {
                val newBorderWidth = action.value.coerceIn(
                    EdgeLightingConfig.MIN_BORDER_WIDTH,
                    EdgeLightingConfig.MAX_BORDER_WIDTH
                )
                updateLocalConfig { it.copy(borderWidth = newBorderWidth) }
                debounceSave { repository.saveBorderWidth(newBorderWidth) }
            }
            is CustomizeAction.ChangeEdgeInset -> {
                val newInset = action.value.coerceIn(
                    EdgeLightingConfig.MIN_EDGE_INSET,
                    EdgeLightingConfig.MAX_EDGE_INSET
                )
                updateLocalConfig { it.copy(edgeInset = newInset) }
                debounceSave { repository.saveEdgeInset(newInset) }
            }
            is CustomizeAction.ChangeOuterRadius -> {
                val newOuterRadius = action.value.coerceIn(
                    EdgeLightingConfig.MIN_CORNER_RADIUS,
                    EdgeLightingConfig.MAX_CORNER_RADIUS
                )
                updateLocalConfig { it.copy(outerCornerRadius = newOuterRadius) }
                debounceSave { repository.saveOuterCornerRadius(newOuterRadius) }
            }
            is CustomizeAction.ChangeInnerRadius -> {
                val newInnerRadius = action.value.coerceIn(
                    EdgeLightingConfig.MIN_CORNER_RADIUS,
                    EdgeLightingConfig.MAX_CORNER_RADIUS
                )
                updateLocalConfig { it.copy(innerCornerRadius = newInnerRadius) }
                debounceSave { repository.saveInnerCornerRadius(newInnerRadius) }
            }
            is CustomizeAction.SelectAnimDirection -> saveAction {
                repository.saveAnimDirection(action.direction)
            }
            is CustomizeAction.SelectBorderStyleCategory -> handleBorderStyleCategory(action.category)
            is CustomizeAction.SelectBorderStyle -> saveAction {
                repository.saveBorderStyleId(action.id)
            }
            is CustomizeAction.ToggleBorderStyle -> handleBorderStyleToggle(action.enabled)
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
            is CustomizeAction.ChangeNotchWidthTop -> {
                updateLocalConfig { it.copy(notchWidthTop = action.value) }
                debounceSave { repository.saveNotchWidthTop(action.value) }
            }
            is CustomizeAction.ChangeNotchWidthBottom -> {
                updateLocalConfig { it.copy(notchWidthBottom = action.value) }
                debounceSave { repository.saveNotchWidthBottom(action.value) }
            }
            is CustomizeAction.ChangeNotchHeight -> {
                updateLocalConfig { it.copy(notchHeight = action.value) }
                debounceSave { repository.saveNotchHeight(action.value) }
            }
            is CustomizeAction.ChangeNotchRadiusTop -> {
                updateLocalConfig { it.copy(notchRadiusTop = action.value) }
                debounceSave { repository.saveNotchRadiusTop(action.value) }
            }
            is CustomizeAction.ChangeNotchRadiusBottom -> {
                updateLocalConfig { it.copy(notchRadiusBottom = action.value) }
                debounceSave { repository.saveNotchRadiusBottom(action.value) }
            }
            // Hole / Infinity
            is CustomizeAction.SelectHoleShape -> {
                updateLocalConfig { it.copy(holeShape = action.shape) }
                saveAction { repository.saveHoleShape(action.shape) }
            }
            is CustomizeAction.ChangeHolePosH -> {
                updateLocalConfig { it.copy(holePosH = action.value) }
                debounceSave { repository.saveHolePosH(action.value) }
            }
            is CustomizeAction.ChangeHolePosV -> {
                updateLocalConfig { it.copy(holePosV = action.value) }
                debounceSave { repository.saveHolePosV(action.value) }
            }
            is CustomizeAction.ChangeHoleRadius -> {
                updateLocalConfig { it.copy(holeRadius = action.value) }
                debounceSave { repository.saveHoleRadius(action.value) }
            }
            is CustomizeAction.ChangeHoleWidth -> {
                updateLocalConfig { it.copy(holeWidth = action.value) }
                debounceSave { repository.saveHoleWidth(action.value) }
            }
            is CustomizeAction.ChangeHoleLength -> {
                updateLocalConfig { it.copy(holeLength = action.value) }
                debounceSave { repository.saveHoleLength(action.value) }
            }
            is CustomizeAction.ChangeHoleCorner -> {
                updateLocalConfig { it.copy(holeCorner = action.value) }
                debounceSave { repository.saveHoleCorner(action.value) }
            }
            // Infinity
            is CustomizeAction.SelectInfinityShape -> {
                updateLocalConfig { it.copy(infinityShape = action.shape) }
                saveAction { repository.saveInfinityShape(action.shape) }
            }
            is CustomizeAction.ChangeInfinityWidth -> {
                updateLocalConfig { it.copy(infinityWidth = action.value) }
                debounceSave { repository.saveInfinityWidth(action.value) }
            }
            is CustomizeAction.ChangeInfinityHeight -> {
                updateLocalConfig { it.copy(infinityHeight = action.value) }
                debounceSave { repository.saveInfinityHeight(action.value) }
            }
            is CustomizeAction.ChangeInfinityRadiusTop -> {
                updateLocalConfig { it.copy(infinityRadiusTop = action.value) }
                debounceSave { repository.saveInfinityRadiusTop(action.value) }
            }
            is CustomizeAction.ChangeInfinityRadiusBottom -> {
                updateLocalConfig { it.copy(infinityRadiusBottom = action.value) }
                debounceSave { repository.saveInfinityRadiusBottom(action.value) }
            }
            is CustomizeAction.SelectBackground -> saveAction {
                repository.saveBackgroundId(action.id)
            }
            is CustomizeAction.ToggleBackgroundEnabled -> handleBackgroundToggle(action.enabled)
            CustomizeAction.OpenGallery -> emitEvent(CustomizeUiEvent.OpenGalleryPicker)
            CustomizeAction.OpenBackgroundLibrary -> emitEvent(CustomizeUiEvent.OpenBackgroundLibrary)
        }
    }

    fun onPreviewClicked() {
        val config = _uiState.value.config
        val hasBackground = config.hasBackground

        if (!hasBackground) {
            emitEvent(CustomizeUiEvent.OpenPreview(hasBackground = false))
            return
        }

        // Has background → preload the image before navigating
        viewModelScope.launch {
            emitEvent(CustomizeUiEvent.ShowLoading)

            // Find the background URL to preload
            val backgroundUrl = resolveBackgroundUrl(config)
            if (backgroundUrl.isNotBlank() && backgroundUrl.startsWith("http")) {
                downloadAssetHelper.preloadAsset(context, backgroundUrl, isVideo = false)
            }

            emitEvent(CustomizeUiEvent.DismissLoading)
            emitEvent(CustomizeUiEvent.OpenPreview(hasBackground = true))
        }
    }

    private fun resolveBackgroundUrl(config: EdgeLightingConfig): String {
        // Gallery/custom background → local URI, no need to preload
        if (config.backgroundId == EdgeLightingConfig.BACKGROUND_CUSTOM_ID) {
            return config.backgroundUri
        }
        // Remote background → find imageUrl from cached list
        return allRemoteBackgrounds.firstOrNull { it.id == config.backgroundId }?.imageUrl.orEmpty()
    }

    private fun handleColorMode(mode: ColorMode) {
        _uiState.update {
            it.copy(
                colorMode = mode,
                presets = EdgePresetData.getPresetsByMode(mode)
            )
        }
        if (mode == ColorMode.CUSTOM) {
            val customColors = _uiState.value.customColors
            if (customColors.isNotEmpty()) {
                saveAction { repository.saveCustomColors(customColors) }
            } else {
                saveAction { repository.saveColorPreset(EdgeLightingConfig.COLOR_PRESET_CUSTOM) }
            }
        }
    }

    private fun handleAddCustomColor(color: Int) {
        val currentColors = _uiState.value.customColors.toMutableList()
        currentColors.add(color)
        _uiState.update { it.copy(customColors = currentColors) }
        saveAction { repository.saveCustomColors(currentColors) }
    }

    private fun handleRemoveCustomColor(index: Int) {
        val currentColors = _uiState.value.customColors.toMutableList()
        if (index in currentColors.indices) {
            currentColors.removeAt(index)
            _uiState.update { it.copy(customColors = currentColors) }
            saveAction { repository.saveCustomColors(currentColors) }
        }
    }

    private fun handleBorderStyleCategory(category: String) {
        viewModelScope.launch {
            val items = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                BorderStyleData.getItemsByCategory(category)
            }
            _uiState.update { state ->
                state.copy(
                    selectedBorderStyleCategory = category,
                    borderStyleItems = items
                )
            }
            repository.saveBorderStyleCategory(category.lowercase())
        }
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

    private fun handleBorderStyleToggle(enabled: Boolean) {
        saveAction {
            val currentState = _uiState.value
            val currentId = currentState.config.borderStyleId
            if (!enabled) {
                if (currentId > 0) {
                    lastEnabledBorderStyleId = currentId
                }
                repository.saveBorderStyleId(0)
                return@saveAction
            }

            val preferredId = when {
                currentId > 0 -> currentId
                lastEnabledBorderStyleId > 0 &&
                    currentState.borderStyleItems.any { it.id == lastEnabledBorderStyleId } ->
                    lastEnabledBorderStyleId
                currentState.borderStyleItems.isNotEmpty() ->
                    currentState.borderStyleItems.first().id
                else -> 0
            }
            repository.saveBorderStyleId(preferredId)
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

    private fun updateLocalConfig(updater: (EdgeLightingConfig) -> EdgeLightingConfig) {
        var updatedConfig: EdgeLightingConfig? = null
        _uiState.update { state ->
            val nextConfig = updater(state.config)
            if (nextConfig == state.config) {
                state
            } else {
                updatedConfig = nextConfig
                state.copy(config = nextConfig)
            }
        }
        updatedConfig?.let(EdgeLightingLiveConfigBus::publish)
    }

    private fun debounceSave(block: suspend () -> Unit) {
        sliderDebounceJob?.cancel()
        sliderDebounceJob = viewModelScope.launch {
            delay(300L)
            block()
        }
    }

    private fun deriveColorMode(config: EdgeLightingConfig): ColorMode {
        if (config.colorPresetIndex == EdgeLightingConfig.COLOR_PRESET_CUSTOM) return ColorMode.CUSTOM
        return EdgePresetData.resolveColorMode(config.colorPresetIndex, config.colors)
    }
}

