package com.example.superlighting.ui.edgewallpaperlibrary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

import android.content.Context
import com.example.superlighting.util.DownloadAssetHelper
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class EdgeWallpaperLibraryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadAssetHelper: DownloadAssetHelper,
    private val repository: EdgeConfigRepository
) : ViewModel() {

    private data class BorderStyleEntry(
        val category: String,
        val item: BorderStyleItem
    )

    private data class SelectedEdgeStyle(
        val preset: EdgePreset,
        val borderStyle: BorderStyleEntry
    )

    data class EdgeStylePools(
        val colorPools: List<List<Int>>,
        val borderStyleResIds: List<Int>
    )

    companion object {
        private const val COLOR_SEED = 0x7A3C5B21
        private const val BORDER_SEED = 0x1F9D72C4
    }

    val backgroundsPagingFlow: Flow<PagingData<BackgroundItem>> =
        repository.getBackgroundsPagingRandom().cachedIn(viewModelScope)

    val selectedBackgroundId = repository.getEdgeConfig()
        .map { it.backgroundId }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EdgeLightingConfig.BACKGROUND_NONE_ID
        )

    private var colorPresetPool: List<EdgePreset> = emptyList()
    private var borderStylePool: List<BorderStyleEntry> = emptyList()

    private val _edgeStylePoolsState = MutableStateFlow<EdgeStylePools?>(null)
    val edgeStylePoolsState: StateFlow<EdgeStylePools?> = _edgeStylePoolsState.asStateFlow()

    private val _events = MutableSharedFlow<EdgeWallpaperLibraryUiEvent>()
    val events: SharedFlow<EdgeWallpaperLibraryUiEvent> = _events.asSharedFlow()
    private var latestConfig: EdgeLightingConfig = EdgeLightingConfig()

    init {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val colorPresets = repository.getColorPresets().ifEmpty {
                listOf(EdgePreset(id = 0, name = "Fallback", colors = EdgeLightingConfig.DEFAULT_COLORS))
            }
            val borderStyles = BorderStyleData.getCategories()
                .map { it.lowercase() }
                .flatMap { category -> BorderStyleData.getItemsByCategory(category).map { style -> BorderStyleEntry(category = category, item = style) } }
                .ifEmpty { listOf(BorderStyleEntry(category = "animal", item = BorderStyleItem(id = 0, iconResId = 0, name = "Default"))) }

            colorPresetPool = colorPresets
            borderStylePool = borderStyles

            val pools = EdgeStylePools(
                colorPools = colorPresets.map { it.colors }.ifEmpty { listOf(EdgeLightingConfig().colors) },
                borderStyleResIds = borderStyles.map { it.item.iconResId }.ifEmpty { listOf(0) }
            )
            _edgeStylePoolsState.value = pools
        }

        viewModelScope.launch {
            repository.syncBackgrounds()
        }
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                latestConfig = config
            }
        }
    }

    fun onBackgroundSelected(item: BackgroundItem) {
        viewModelScope.launch {
            _events.emit(EdgeWallpaperLibraryUiEvent.ShowLoading)
            val isVideo = item.remoteType == com.example.superlighting.ui.wallpaper.model.WallpaperTabType.LIVE
            downloadAssetHelper.preloadAsset(context, item.imageUrl, isVideo)
            _events.emit(EdgeWallpaperLibraryUiEvent.DismissLoading)

            val selectedStyle = resolveStyle(item.id)

            EdgeLightingLiveConfigBus.publish(
                latestConfig.copy(
                    colorPresetIndex = selectedStyle.preset.id,
                    colors = selectedStyle.preset.colors,
                    borderStyleCategory = selectedStyle.borderStyle.category,
                    borderStyleId = selectedStyle.borderStyle.item.id,
                    borderStyleDrawableResId = selectedStyle.borderStyle.item.iconResId,
                    backgroundId = item.id
                )
            )

            repository.saveColorPreset(selectedStyle.preset.id)
            repository.saveBorderStyleCategory(selectedStyle.borderStyle.category)
            repository.saveBorderStyleId(selectedStyle.borderStyle.item.id)
            repository.saveBackgroundId(item.id)
            _events.emit(EdgeWallpaperLibraryUiEvent.OpenPreviewEdgeWallpaper)
        }
    }

    private fun resolveStyle(backgroundId: Int): SelectedEdgeStyle {
        val colorIndex = deterministicIndex(backgroundId, COLOR_SEED, colorPresetPool.size)
        val borderIndex = deterministicIndex(backgroundId, BORDER_SEED, borderStylePool.size)
        return SelectedEdgeStyle(
            preset = colorPresetPool[colorIndex],
            borderStyle = borderStylePool[borderIndex]
        )
    }

    private fun deterministicIndex(id: Int, seed: Int, size: Int): Int {
        if (size <= 1) return 0
        val mixed = mix32(id xor seed)
        return (mixed.toUInt() % size.toUInt()).toInt()
    }

    private fun mix32(value: Int): Int {
        var x = value
        x = x xor (x ushr 16)
        x *= 0x7FEB352D
        x = x xor (x ushr 15)
        x *= 0x846CA68B.toInt()
        x = x xor (x ushr 16)
        return x
    }
}
