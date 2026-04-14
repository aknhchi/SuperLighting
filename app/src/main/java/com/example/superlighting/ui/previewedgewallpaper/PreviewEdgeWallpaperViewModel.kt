package com.example.superlighting.ui.previewedgewallpaper

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val REMOTE_TYPE_IMAGE = 1
private const val REMOTE_TYPE_VIDEO = 3
private val VIDEO_EXTENSIONS = setOf(
    "mp4", "mkv", "webm", "3gp", "mov", "m4v", "avi", "m3u8"
)

private fun isVideoSource(source: String): Boolean {
    if (source.isBlank()) return false
    val clean = source.substringBefore('?').substringBefore('#')
    val extension = clean.substringAfterLast('.', "").lowercase()
    return extension in VIDEO_EXTENSIONS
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
}

data class PreviewEdgeWallpaperUiState(
    val isLoading: Boolean = true,
    val selectedTab: PreviewOptionTab = PreviewOptionTab.EDGE,
    val edgeOptions: List<PreviewEdgeOptionUi> = emptyList(),
    val wallpaperOptions: List<PreviewWallpaperOptionUi> = emptyList(),
    val selectedEdgeItemId: Long? = null,
    val selectedWallpaperId: Int? = null,
    val previewBackgroundSource: String = "",
    val previewBackgroundIsVideo: Boolean = false
)

@HiltViewModel
class PreviewEdgeWallpaperViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val EDGE_OPTION_COUNT = 40
    }

    private val _uiState = MutableStateFlow(PreviewEdgeWallpaperUiState())
    val uiState: StateFlow<PreviewEdgeWallpaperUiState> = _uiState.asStateFlow()
    private var latestConfig: EdgeLightingConfig = EdgeLightingConfig()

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
                remoteType = if (isVideoSource(config.backgroundUri)) REMOTE_TYPE_VIDEO else REMOTE_TYPE_IMAGE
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

    private fun composeEdgeItemId(presetId: Int, borderStyleId: Int): Long {
        return (presetId.toLong() shl 32) or (borderStyleId.toLong() and 0xFFFFFFFFL)
    }
}
