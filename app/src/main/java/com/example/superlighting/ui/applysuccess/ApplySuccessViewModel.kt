package com.example.superlighting.ui.applysuccess

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import com.example.superlighting.ui.home.model.HomePreviewItemUi
import com.example.superlighting.ui.home.model.HomeSectionType
import com.example.superlighting.util.DownloadAssetHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class ApplySuccessUiState(
    val edgeConfig: EdgeLightingConfig? = null,
    val recommendedEdgeItems: List<HomePreviewItemUi> = emptyList(),
    val previewSource: String = "",
    val isEdgeMode: Boolean = false
)

sealed interface ApplySuccessUiEvent {
    data object ShowLoading : ApplySuccessUiEvent
    data object DismissLoading : ApplySuccessUiEvent
    data object OpenPreviewEdgeWallpaper : ApplySuccessUiEvent
}

@HiltViewModel
class ApplySuccessViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    @ApplicationContext private val context: Context,
    private val downloadAssetHelper: DownloadAssetHelper,
    private val edgeConfigRepository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val RECOMMENDED_EDGE_COUNT = 10
        private const val REMOTE_TYPE_IMAGE = 1
        private const val REMOTE_TYPE_LIVE = 3
        private val FALLBACK_PRESET = EdgePreset(
            id = 0,
            name = "Fallback",
            colors = EdgeLightingConfig.DEFAULT_COLORS
        )
    }

    private val _uiState = MutableStateFlow(
        ApplySuccessUiState(
            previewSource = savedStateHandle.get<String>("preview_source").orEmpty(),
            isEdgeMode = savedStateHandle.get<Boolean>("is_edge_mode") ?: false
        )
    )
    val uiState: StateFlow<ApplySuccessUiState> = _uiState.asStateFlow()
    private val _events = MutableSharedFlow<ApplySuccessUiEvent>()
    val events: SharedFlow<ApplySuccessUiEvent> = _events.asSharedFlow()

    private val colorPresetPool: List<EdgePreset> by lazy {
        edgeConfigRepository.getColorPresets().ifEmpty { listOf(FALLBACK_PRESET) }
    }
    private val borderStylePool: List<BorderStyleEntry> by lazy {
        BorderStyleData.getCategories()
            .map { it.lowercase() }
            .flatMap { category ->
                BorderStyleData.getItemsByCategory(category)
                    .map { style -> BorderStyleEntry(category = category, item = style) }
            }
            .ifEmpty { listOf(FALLBACK_BORDER_STYLE) }
    }

    init {
        loadConfig()
        loadRecommended()
    }

    private fun loadConfig() {
        viewModelScope.launch {
            try {
                edgeConfigRepository.getEdgeConfig().collect { config ->
                    _uiState.update { it.copy(edgeConfig = config) }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error loading edge config in ApplySuccessViewModel")
            }
        }
    }

    private fun loadRecommended() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                edgeConfigRepository.syncBackgrounds()
                val backgrounds = edgeConfigRepository.getRandomBackgrounds(
                    limit = RECOMMENDED_EDGE_COUNT * 2,
                    types = setOf(REMOTE_TYPE_IMAGE)
                )
                val themeSeeds = buildUniqueThemeSeeds(RECOMMENDED_EDGE_COUNT)
                val recommendedItems = buildRecommendedItems(themeSeeds, backgrounds)
                _uiState.update { it.copy(recommendedEdgeItems = recommendedItems) }
            } catch (e: Exception) {
                Timber.e(e, "Error loading recommended backgrounds")
            }
        }
    }

    fun onRecommendedSelected(item: HomePreviewItemUi) {
        viewModelScope.launch {
            val selectedBackground = item.background
            try {
                _events.emit(ApplySuccessUiEvent.ShowLoading)
                if (selectedBackground != null) {
                    val isVideo = selectedBackground.remoteType == REMOTE_TYPE_LIVE
                    downloadAssetHelper.preloadAsset(context, selectedBackground.imageUrl, isVideo)
                }
            } catch (e: Exception) {
                Timber.e(e, "Error preloading recommended edge wallpaper")
            } finally {
                _events.emit(ApplySuccessUiEvent.DismissLoading)
            }

            val currentConfig = _uiState.value.edgeConfig ?: EdgeLightingConfig()
            EdgeLightingLiveConfigBus.publish(
                currentConfig.copy(
                    colorPresetIndex = item.presetId,
                    colors = item.presetColors,
                    borderStyleCategory = item.borderStyleCategory,
                    borderStyleId = item.borderStyleId,
                    borderStyleDrawableResId = item.borderStyleResId,
                    backgroundId = selectedBackground?.id ?: currentConfig.backgroundId
                )
            )

            edgeConfigRepository.saveColorPreset(item.presetId)
            edgeConfigRepository.saveBorderStyleCategory(item.borderStyleCategory)
            edgeConfigRepository.saveBorderStyleId(item.borderStyleId)
            selectedBackground?.let { edgeConfigRepository.saveBackgroundId(it.id) }

            _events.emit(ApplySuccessUiEvent.OpenPreviewEdgeWallpaper)
        }
    }

    private fun buildRecommendedItems(
        themeSeeds: List<ThemeSeed>,
        backgrounds: List<BackgroundItem>
    ): List<HomePreviewItemUi> {
        val shuffledBackgrounds = backgrounds.distinctBy { it.id }.shuffled()
        val hasBackgrounds = shuffledBackgrounds.isNotEmpty()
        val seedsToUse = if (hasBackgrounds) {
            themeSeeds.take(shuffledBackgrounds.size)
        } else {
            themeSeeds
        }

        return seedsToUse.mapIndexed { index, seed ->
            val borderStyle = seed.borderStyle.item
            val selectedBackground = if (hasBackgrounds) shuffledBackgrounds[index] else null
            HomePreviewItemUi(
                itemId = index.toLong(),
                sectionType = HomeSectionType.EDGE_LIGHT_WALLPAPER,
                presetId = seed.preset.id,
                presetColors = seed.preset.colors,
                borderStyleCategory = seed.borderStyle.category,
                borderStyleId = borderStyle.id,
                borderStyleResId = borderStyle.iconResId,
                background = selectedBackground
            )
        }
    }

    private fun buildUniqueThemeSeeds(count: Int): List<ThemeSeed> {
        if (count <= 0) return emptyList()

        val allCombinations = ArrayList<ThemeSeed>(colorPresetPool.size * borderStylePool.size)
        val seenVisualSignatures = HashSet<String>(colorPresetPool.size * borderStylePool.size)

        colorPresetPool.forEach { preset ->
            borderStylePool.forEach { style ->
                val visualSignature = "${preset.colors.joinToString(",")}|${style.item.id}"
                if (seenVisualSignatures.add(visualSignature)) {
                    allCombinations += ThemeSeed(preset = preset, borderStyle = style)
                }
            }
        }

        return allCombinations.shuffled().take(count)
    }

    private data class ThemeSeed(
        val preset: EdgePreset,
        val borderStyle: BorderStyleEntry
    )

    private data class BorderStyleEntry(
        val category: String,
        val item: BorderStyleItem
    )

    private val FALLBACK_BORDER_STYLE = BorderStyleEntry(
        category = "animal",
        item = BorderStyleItem(id = 0, iconResId = 0, name = "Default")
    )
}
