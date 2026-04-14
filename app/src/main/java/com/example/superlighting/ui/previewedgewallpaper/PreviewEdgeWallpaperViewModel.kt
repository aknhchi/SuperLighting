package com.example.superlighting.ui.previewedgewallpaper

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.model.LiveWallpaperSource
import com.example.superlighting.domain.repository.DeviceWallpaperManager
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.domain.repository.LiveWallpaperSourceRepository
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val REMOTE_TYPE_IMAGE = LiveWallpaperSource.REMOTE_TYPE_IMAGE
private const val REMOTE_TYPE_GIF = LiveWallpaperSource.REMOTE_TYPE_GIF
private const val REMOTE_TYPE_VIDEO = LiveWallpaperSource.REMOTE_TYPE_VIDEO
private val VIDEO_EXTENSIONS = setOf(
    "mp4", "mkv", "webm", "3gp", "mov", "m4v", "avi", "m3u8"
)

private fun isVideoSource(source: String): Boolean {
    if (source.isBlank()) return false
    val clean = source.substringBefore('?').substringBefore('#')
    val extension = clean.substringAfterLast('.', "").lowercase()
    return extension in VIDEO_EXTENSIONS
}

private fun isGifSource(source: String): Boolean {
    if (source.isBlank()) return false
    val clean = source.substringBefore('?').substringBefore('#')
    return clean.lowercase().endsWith(".gif")
}

enum class PreviewOptionTab {
    EDGE,
    WALLPAPER
}

data class PreviewEdgeOptionUi(
    val itemId: Long,
    val presetId: Int,
    val colors: List<Int>,
    val borderStyleId: Int,
    val borderStyleResId: Int
)

data class PreviewWallpaperOptionUi(
    val id: Int,
    val thumbSource: String,
    val imageSource: String,
    val remoteType: Int
) {
    val isVideo: Boolean
        get() = remoteType == REMOTE_TYPE_VIDEO || isVideoSource(imageSource)

    val isLiveSource: Boolean
        get() = remoteType == REMOTE_TYPE_GIF ||
            remoteType == REMOTE_TYPE_VIDEO ||
            isGifSource(imageSource) ||
            isVideoSource(imageSource)
}

data class PreviewEdgeWallpaperUiState(
    val isLoading: Boolean = true,
    val isApplying: Boolean = false,
    val selectedTab: PreviewOptionTab = PreviewOptionTab.EDGE,
    val edgeOptions: List<PreviewEdgeOptionUi> = emptyList(),
    val wallpaperOptions: List<PreviewWallpaperOptionUi> = emptyList(),
    val selectedEdgeItemId: Long? = null,
    val selectedWallpaperId: Int? = null,
    val previewBackgroundSource: String = "",
    val previewBackgroundIsVideo: Boolean = false
)

sealed interface PreviewEdgeWallpaperUiEvent {
    data object ShowSetWallpaperTargetDialog : PreviewEdgeWallpaperUiEvent
    data object LaunchLiveWallpaperPicker : PreviewEdgeWallpaperUiEvent
    data object ShowLiveWallpaperUnsupportedDialog : PreviewEdgeWallpaperUiEvent
    data object StaticApplySuccess : PreviewEdgeWallpaperUiEvent
    data object StaticApplyFailed : PreviewEdgeWallpaperUiEvent
    data class SyncServiceState(val shouldRun: Boolean) : PreviewEdgeWallpaperUiEvent
    data object NavigateToLiveResultPlaceholder : PreviewEdgeWallpaperUiEvent
}

private data class PendingApplySource(
    val source: String,
    val remoteType: Int,
    val isLiveSource: Boolean,
    val canSetLiveWallpaper: Boolean
)

@HiltViewModel
class PreviewEdgeWallpaperViewModel @Inject constructor(
    private val repository: EdgeConfigRepository,
    private val wallpaperManager: DeviceWallpaperManager,
    private val liveWallpaperSourceRepository: LiveWallpaperSourceRepository
) : ViewModel() {

    companion object {
        private const val EDGE_OPTION_COUNT = 40
    }

    private val _uiState = MutableStateFlow(PreviewEdgeWallpaperUiState())
    val uiState: StateFlow<PreviewEdgeWallpaperUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<PreviewEdgeWallpaperUiEvent>()
    val events: SharedFlow<PreviewEdgeWallpaperUiEvent> = _events.asSharedFlow()

    private var latestConfig: EdgeLightingConfig = EdgeLightingConfig()
    private var pendingApplySource: PendingApplySource? = null

    private val colorPresetPool: List<EdgePreset> by lazy {
        repository.getColorPresets().ifEmpty {
            listOf(
                EdgePreset(
                    id = 0,
                    name = "Fallback",
                    colors = EdgeLightingConfig.DEFAULT_COLORS
                )
            )
        }
    }

    private val borderStylePool: List<BorderStyleItem> by lazy {
        BorderStyleData.getCategories()
            .flatMap { category -> BorderStyleData.getItemsByCategory(category) }
            .filter { it.iconResId != 0 }
            .ifEmpty {
                listOf(BorderStyleItem(id = 0, iconResId = 0, name = "Default"))
            }
    }

    init {
        observeData()
        viewModelScope.launch {
            repository.syncBackgrounds()
        }
    }

    fun onTabSelected(tab: PreviewOptionTab) {
        _uiState.update { state -> state.copy(selectedTab = tab) }
    }

    fun onEdgeOptionSelected(itemId: Long) {
        val selected = _uiState.value.edgeOptions.firstOrNull { it.itemId == itemId } ?: return
        _uiState.update { state ->
            state.copy(selectedEdgeItemId = selected.itemId)
        }
        val liveConfig = latestConfig.copy(
            colorPresetIndex = selected.presetId,
            colors = selected.colors,
            borderStyleId = selected.borderStyleId,
            borderStyleDrawableResId = selected.borderStyleResId
        )
        latestConfig = liveConfig
        EdgeLightingLiveConfigBus.publish(liveConfig)
        viewModelScope.launch {
            repository.saveColorPreset(selected.presetId)
            repository.saveBorderStyleId(selected.borderStyleId)
        }
    }

    fun onWallpaperSelected(wallpaperId: Int) {
        _uiState.update { state ->
            val selected = state.wallpaperOptions.firstOrNull { it.id == wallpaperId } ?: return@update state
            state.copy(
                selectedWallpaperId = selected.id,
                previewBackgroundSource = selected.imageSource,
                previewBackgroundIsVideo = selected.isVideo
            )
        }
    }

    fun onApplyClicked(canSetLiveWallpaper: Boolean) {
        val selectedWallpaper = resolveSelectedWallpaperOption(_uiState.value)
        if (selectedWallpaper == null || selectedWallpaper.imageSource.isBlank()) {
            emitEvent(PreviewEdgeWallpaperUiEvent.StaticApplyFailed)
            return
        }

        pendingApplySource = PendingApplySource(
            source = selectedWallpaper.imageSource,
            remoteType = selectedWallpaper.remoteType,
            isLiveSource = selectedWallpaper.isLiveSource,
            canSetLiveWallpaper = canSetLiveWallpaper
        )

        if (canSetLiveWallpaper) {
            emitEvent(PreviewEdgeWallpaperUiEvent.ShowSetWallpaperTargetDialog)
            return
        }

        if (selectedWallpaper.isLiveSource) {
            emitEvent(PreviewEdgeWallpaperUiEvent.ShowLiveWallpaperUnsupportedDialog)
        } else {
            emitEvent(PreviewEdgeWallpaperUiEvent.ShowSetWallpaperTargetDialog)
        }
    }

    fun onWallpaperTargetSelected(target: WallpaperTarget) {
        val pendingSource = pendingApplySource ?: return
        if (!pendingSource.canSetLiveWallpaper) {
            applyStaticWallpaper(pendingSource.source, target)
            return
        }
        applyLiveWallpaper(
            source = pendingSource.source,
            remoteType = pendingSource.remoteType,
            target = target
        )
    }

    private fun applyLiveWallpaper(
        source: String,
        remoteType: Int,
        target: WallpaperTarget
    ) {
        viewModelScope.launch {
            if (_uiState.value.isApplying) return@launch

            _uiState.update { it.copy(isApplying = true) }
            try {
                liveWallpaperSourceRepository.saveLiveWallpaperSource(
                    source = source,
                    remoteType = remoteType,
                    target = target.toLiveWallpaperTarget()
                )
                _events.emit(PreviewEdgeWallpaperUiEvent.LaunchLiveWallpaperPicker)
            } finally {
                _uiState.update { it.copy(isApplying = false) }
            }
        }
    }

    fun onLivePickerLaunchFailed() {
        emitEvent(PreviewEdgeWallpaperUiEvent.ShowLiveWallpaperUnsupportedDialog)
    }

    private fun WallpaperTarget.toLiveWallpaperTarget(): String {
        return when (this) {
            WallpaperTarget.HOME -> LiveWallpaperSource.TARGET_HOME
            WallpaperTarget.LOCK -> LiveWallpaperSource.TARGET_LOCK
            WallpaperTarget.BOTH -> LiveWallpaperSource.TARGET_BOTH
        }
    }

    fun onLiveWallpaperPickerResult(resultCode: Int) {
        viewModelScope.launch {
            if (resultCode == Activity.RESULT_OK) {
                enableEdgeLightingAllApps()
                _events.emit(PreviewEdgeWallpaperUiEvent.SyncServiceState(true))
                _events.emit(PreviewEdgeWallpaperUiEvent.NavigateToLiveResultPlaceholder)
            }
        }
    }

    fun applyStaticWallpaper(source: String, target: WallpaperTarget) {
        if (source.isBlank()) {
            emitEvent(PreviewEdgeWallpaperUiEvent.StaticApplyFailed)
            return
        }

        viewModelScope.launch {
            if (_uiState.value.isApplying) return@launch

            _uiState.update { it.copy(isApplying = true) }
            try {
                val success = wallpaperManager.setWallpaper(source, target)
                if (!success) {
                    _events.emit(PreviewEdgeWallpaperUiEvent.StaticApplyFailed)
                    return@launch
                }

                enableEdgeLightingAllApps()
                _events.emit(PreviewEdgeWallpaperUiEvent.SyncServiceState(true))
                _events.emit(PreviewEdgeWallpaperUiEvent.StaticApplySuccess)
                _events.emit(PreviewEdgeWallpaperUiEvent.NavigateToLiveResultPlaceholder)
            } finally {
                _uiState.update { it.copy(isApplying = false) }
            }
        }
    }

    private suspend fun enableEdgeLightingAllApps() {
        repository.setAllAppsEnabled(true)
    }

    private fun observeData() {
        viewModelScope.launch {
            combine(
                repository.getEdgeConfig(),
                repository.getBackgrounds()
            ) { config, backgrounds -> config to backgrounds }
                .collect { (config, backgrounds) ->
                    latestConfig = config
                    val edgeOptions = buildEdgeOptions()
                    val wallpaperOptions = buildWallpaperOptions(config, backgrounds)

                    val previousState = _uiState.value
                    val selectedEdgeId = resolveSelectedEdgeId(previousState, edgeOptions, config)
                    val selectedWallpaperId = resolveSelectedWallpaperId(previousState, wallpaperOptions, config)

                    val selectedEdge = edgeOptions.firstOrNull { it.itemId == selectedEdgeId }
                    val selectedWallpaper = wallpaperOptions.firstOrNull { it.id == selectedWallpaperId }

                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            edgeOptions = edgeOptions,
                            wallpaperOptions = wallpaperOptions,
                            selectedEdgeItemId = selectedEdge?.itemId,
                            selectedWallpaperId = selectedWallpaper?.id,
                            previewBackgroundSource = selectedWallpaper?.imageSource.orEmpty(),
                            previewBackgroundIsVideo = selectedWallpaper?.isVideo ?: false
                        )
                    }
                }
        }
    }

    private fun buildEdgeOptions(): List<PreviewEdgeOptionUi> {
        val unique = HashSet<Long>(EDGE_OPTION_COUNT * 2)
        val result = ArrayList<PreviewEdgeOptionUi>(EDGE_OPTION_COUNT)

        var index = 0
        while (result.size < EDGE_OPTION_COUNT && index < EDGE_OPTION_COUNT * 8) {
            val preset = colorPresetPool[index % colorPresetPool.size]
            val borderStyle = borderStylePool[(index * 7) % borderStylePool.size]
            val itemId = composeEdgeItemId(preset.id, borderStyle.id)

            if (unique.add(itemId)) {
                result += PreviewEdgeOptionUi(
                    itemId = itemId,
                    presetId = preset.id,
                    colors = preset.colors,
                    borderStyleId = borderStyle.id,
                    borderStyleResId = borderStyle.iconResId
                )
            }
            index++
        }

        if (result.isEmpty()) {
            result += PreviewEdgeOptionUi(
                itemId = composeEdgeItemId(0, 0),
                presetId = 0,
                colors = EdgeLightingConfig.DEFAULT_COLORS,
                borderStyleId = 0,
                borderStyleResId = 0
            )
        }

        return result
    }

    private fun buildWallpaperOptions(
        config: EdgeLightingConfig,
        backgrounds: List<BackgroundItem>
    ): List<PreviewWallpaperOptionUi> {
        val result = ArrayList<PreviewWallpaperOptionUi>(backgrounds.size + 1)

        if (config.backgroundId == EdgeLightingConfig.BACKGROUND_CUSTOM_ID &&
            config.backgroundUri.isNotBlank()
        ) {
            result += PreviewWallpaperOptionUi(
                id = EdgeLightingConfig.BACKGROUND_CUSTOM_ID,
                thumbSource = config.backgroundUri,
                imageSource = config.backgroundUri,
                remoteType = when {
                    isVideoSource(config.backgroundUri) -> REMOTE_TYPE_VIDEO
                    isGifSource(config.backgroundUri) -> REMOTE_TYPE_GIF
                    else -> REMOTE_TYPE_IMAGE
                }
            )
        }

        result += backgrounds.map {
            PreviewWallpaperOptionUi(
                id = it.id,
                thumbSource = it.displayThumb,
                imageSource = it.imageUrl,
                remoteType = it.remoteType
            )
        }

        return result
    }

    private fun resolveSelectedEdgeId(
        previousState: PreviewEdgeWallpaperUiState,
        edgeOptions: List<PreviewEdgeOptionUi>,
        config: EdgeLightingConfig
    ): Long? {
        val previousId = previousState.selectedEdgeItemId
        if (previousId != null && edgeOptions.any { it.itemId == previousId }) {
            return previousId
        }

        val fromConfig = composeEdgeItemId(config.colorPresetIndex, config.borderStyleId)
        return if (edgeOptions.any { it.itemId == fromConfig }) {
            fromConfig
        } else {
            edgeOptions.firstOrNull()?.itemId
        }
    }

    private fun resolveSelectedWallpaperId(
        previousState: PreviewEdgeWallpaperUiState,
        wallpaperOptions: List<PreviewWallpaperOptionUi>,
        config: EdgeLightingConfig
    ): Int? {
        val previousId = previousState.selectedWallpaperId
        if (previousId != null && wallpaperOptions.any { it.id == previousId }) {
            return previousId
        }

        val configId = config.backgroundId
        return if (wallpaperOptions.any { it.id == configId }) {
            configId
        } else {
            wallpaperOptions.firstOrNull()?.id
        }
    }

    private fun resolveSelectedWallpaperOption(
        state: PreviewEdgeWallpaperUiState
    ): PreviewWallpaperOptionUi? {
        val selectedId = state.selectedWallpaperId
        if (selectedId != null) {
            val selected = state.wallpaperOptions.firstOrNull { it.id == selectedId }
            if (selected != null) return selected
        }
        return state.wallpaperOptions.firstOrNull()
    }

    private fun composeEdgeItemId(presetId: Int, borderStyleId: Int): Long {
        return (presetId.toLong() shl 32) or (borderStyleId.toLong() and 0xFFFFFFFFL)
    }

    private fun emitEvent(event: PreviewEdgeWallpaperUiEvent) {
        viewModelScope.launch {
            _events.emit(event)
        }
    }
}
