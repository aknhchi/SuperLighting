package com.example.superlighting.ui.home

import androidx.lifecycle.viewModelScope
import com.example.superlighting.base.BaseViewModel
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import com.example.superlighting.ui.home.model.HomePreviewItemUi
import com.example.superlighting.ui.home.model.HomePreviewSectionsUiState
import com.example.superlighting.ui.home.model.HomeSectionType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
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

    companion object {
        private const val HOME_LIST_COUNT = 20
        private const val REMOTE_TYPE_IMAGE = 1
    }

    private val _configState = MutableStateFlow(EdgeLightingConfig())
    val configState: StateFlow<EdgeLightingConfig> = _configState.asStateFlow()

    private val _previewState = MutableStateFlow(HomePreviewSectionsUiState())
    val previewState: StateFlow<HomePreviewSectionsUiState> = _previewState.asStateFlow()

    private val _events = MutableSharedFlow<HomeUiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<HomeUiEvent> = _events.asSharedFlow()

    private val colorPresetPool: List<EdgePreset> by lazy {
        edgeConfigRepository.getColorPresets()
    }
    private val borderStylePool: List<BorderStyleEntry> by lazy {
        BorderStyleData.getCategories()
            .map { it.lowercase() }
            .flatMap { category ->
                BorderStyleData.getItemsByCategory(category)
                    .map { style -> BorderStyleEntry(category = category, item = style) }
            }
    }

    private var lastServiceState: Boolean? = null

    init {
        observeConfig()
        loadPreviewSections()
    }

    fun refreshPreviewSections() {
        loadPreviewSections()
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

    fun onThemeEdgeSelected(item: HomePreviewItemUi) {
        viewModelScope.launch {
            val current = _configState.value
            EdgeLightingLiveConfigBus.publish(
                current.copy(
                    colorPresetIndex = item.presetId,
                    colors = item.presetColors,
                    borderStyleCategory = item.borderStyleCategory,
                    borderStyleId = item.borderStyleId,
                    borderStyleDrawableResId = item.borderStyleResId
                )
            )

            edgeConfigRepository.saveColorPreset(item.presetId)
            edgeConfigRepository.saveBorderStyleCategory(item.borderStyleCategory)
            edgeConfigRepository.saveBorderStyleId(item.borderStyleId)
            _events.emit(HomeUiEvent.OpenPreviewEdge)
        }
    }

    private fun observeConfig() {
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

    private fun loadPreviewSections() {
        viewModelScope.launch {
            _previewState.value = _previewState.value.copy(isLoading = true)

            edgeConfigRepository.syncBackgrounds()

            val imageBackgrounds = edgeConfigRepository.getRandomBackgrounds(
                limit = HOME_LIST_COUNT * 2,
                types = setOf(REMOTE_TYPE_IMAGE)
            )
            val liveBackgrounds = edgeConfigRepository.getRandomBackgrounds(
                limit = HOME_LIST_COUNT * 2,
                types = setOf(REMOTE_TYPE_IMAGE)
            )

            val random = Random(System.currentTimeMillis())
            val themeEdgeItems = buildThemeEdgeItems(HOME_LIST_COUNT, random)
            val edgeWallpaperItems = buildWallpaperItems(
                count = HOME_LIST_COUNT,
                random = random,
                backgrounds = imageBackgrounds,
                sectionType = HomeSectionType.EDGE_LIGHT_WALLPAPER,
                isLive = false
            )
            val liveItems = buildWallpaperItems(
                count = HOME_LIST_COUNT,
                random = random,
                backgrounds = if (liveBackgrounds.isNotEmpty()) liveBackgrounds else imageBackgrounds,
                sectionType = HomeSectionType.LIVE_WALLPAPER,
                isLive = true
            )

            _previewState.value = HomePreviewSectionsUiState(
                isLoading = false,
                themeEdgeItems = themeEdgeItems,
                edgeWallpaperItems = edgeWallpaperItems,
                liveWallpaperItems = liveItems
            )
        }
    }

    private fun buildThemeEdgeItems(count: Int, random: Random): List<HomePreviewItemUi> {
        return List(count) { index ->
            val preset = nextPreset(random)
            val borderStyleEntry = nextBorderStyle(random)
            val borderStyle = borderStyleEntry.item
            HomePreviewItemUi(
                itemId = index.toLong(),
                sectionType = HomeSectionType.THEME_EDGE,
                presetId = preset.id,
                presetColors = preset.colors,
                borderStyleCategory = borderStyleEntry.category,
                borderStyleId = borderStyle.id,
                borderStyleResId = borderStyle.iconResId
            )
        }
    }

    private fun buildWallpaperItems(
        count: Int,
        random: Random,
        backgrounds: List<BackgroundItem>,
        sectionType: HomeSectionType,
        isLive: Boolean
    ): List<HomePreviewItemUi> {
        return List(count) { index ->
            val preset = nextPreset(random)
            val borderStyleEntry = nextBorderStyle(random)
            val borderStyle = borderStyleEntry.item
            val selectedBackground = backgrounds.randomOrNull(random)
            HomePreviewItemUi(
                itemId = index.toLong(),
                sectionType = sectionType,
                presetId = preset.id,
                presetColors = preset.colors,
                borderStyleCategory = borderStyleEntry.category,
                borderStyleId = borderStyle.id,
                borderStyleResId = if (isLive) 0 else borderStyle.iconResId,
                background = selectedBackground,
                isLive = isLive
            )
        }
    }

    private fun nextPreset(random: Random): EdgePreset {
        if (colorPresetPool.isEmpty()) {
            return EdgePreset(id = -1, name = "Fallback", colors = listOf(0xFFFF00FF.toInt(), 0xFF00E5FF.toInt()))
        }
        return colorPresetPool[random.nextInt(colorPresetPool.size)]
    }

    private fun nextBorderStyle(random: Random): BorderStyleEntry {
        if (borderStylePool.isEmpty()) {
            return BorderStyleEntry(
                category = "animal",
                item = BorderStyleItem(id = 0, iconResId = 0, name = "Default")
            )
        }
        return borderStylePool[random.nextInt(borderStylePool.size)]
    }

    private fun List<BackgroundItem>.randomOrNull(random: Random): BackgroundItem? {
        if (isEmpty()) return null
        return this[random.nextInt(size)]
    }

    private data class BorderStyleEntry(
        val category: String,
        val item: BorderStyleItem
    )
}
