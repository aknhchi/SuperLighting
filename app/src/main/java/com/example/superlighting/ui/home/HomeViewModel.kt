package com.example.superlighting.ui.home

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

import android.content.Context
import com.example.superlighting.util.DownloadAssetHelper
import dagger.hilt.android.qualifiers.ApplicationContext

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val downloadAssetHelper: DownloadAssetHelper,
    private val edgeConfigRepository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val HOME_LIST_COUNT = 20
        private const val REMOTE_TYPE_IMAGE = 1
        private const val REMOTE_TYPE_LIVE = 3
        private val FALLBACK_PRESET = EdgePreset(
            id = -1,
            name = "Fallback",
            colors = listOf(0xFFFF00FF.toInt(), 0xFF00E5FF.toInt())
        )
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
    private var loadPreviewJob: Job? = null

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

    fun onEdgeWallpaperSelected(item: HomePreviewItemUi) {
        viewModelScope.launch {
            _events.emit(HomeUiEvent.ShowLoading)
            val selectedBackground = item.background
            if (selectedBackground != null) {
                 val isVideo = selectedBackground.remoteType == 3
                 downloadAssetHelper.preloadAsset(context, selectedBackground.imageUrl, isVideo)
            }
            _events.emit(HomeUiEvent.DismissLoading)

            val current = _configState.value

            EdgeLightingLiveConfigBus.publish(
                current.copy(
                    colorPresetIndex = item.presetId,
                    colors = item.presetColors,
                    borderStyleCategory = item.borderStyleCategory,
                    borderStyleId = item.borderStyleId,
                    borderStyleDrawableResId = item.borderStyleResId,
                    backgroundId = selectedBackground?.id ?: current.backgroundId
                )
            )

            edgeConfigRepository.saveColorPreset(item.presetId)
            edgeConfigRepository.saveBorderStyleCategory(item.borderStyleCategory)
            edgeConfigRepository.saveBorderStyleId(item.borderStyleId)
            selectedBackground?.let { edgeConfigRepository.saveBackgroundId(it.id) }

            _events.emit(HomeUiEvent.OpenPreviewEdgeWallpaper)
        }
    }

    fun onLiveWallpaperSelected(item: HomePreviewItemUi) {
        val background = item.background ?: return
        viewModelScope.launch {
            _events.emit(HomeUiEvent.ShowLoading)
            val isVideo = background.remoteType == 3
            val localPathOrUrl = downloadAssetHelper.preloadAsset(context, background.imageUrl, isVideo)
            _events.emit(HomeUiEvent.DismissLoading)

            _events.emit(HomeUiEvent.NavigateToPreviewWallpaper(
                wallpaperId = background.id,
                wallpaperSource = localPathOrUrl ?: background.imageUrl,
                wallpaperThumb = background.displayThumb,
                wallpaperType = background.remoteType
            ))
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
        loadPreviewJob?.cancel()
        loadPreviewJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            _previewState.value = _previewState.value.copy(isLoading = true)

            edgeConfigRepository.syncBackgrounds()

            val imageBackgrounds = edgeConfigRepository.getRandomBackgrounds(
                limit = HOME_LIST_COUNT * 2,
                types = setOf(REMOTE_TYPE_IMAGE)
            )
            val liveBackgrounds = edgeConfigRepository.getRandomBackgrounds(
                limit = HOME_LIST_COUNT * 2,
                types = setOf(REMOTE_TYPE_LIVE)
            )

            val themeEdgeSeeds = buildUniqueThemeSeeds(HOME_LIST_COUNT)
            val edgeWallpaperSeeds = buildUniqueThemeSeeds(HOME_LIST_COUNT)
            val liveWallpaperSeeds = buildUniqueThemeSeeds(HOME_LIST_COUNT)

            val themeEdgeItems = buildThemeEdgeItems(themeEdgeSeeds)
            val edgeWallpaperItems = buildWallpaperItems(
                themeSeeds = edgeWallpaperSeeds,
                backgrounds = imageBackgrounds,
                sectionType = HomeSectionType.EDGE_LIGHT_WALLPAPER,
                isLive = false
            )
            val liveItems = buildWallpaperItems(
                themeSeeds = liveWallpaperSeeds,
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

    private fun buildThemeEdgeItems(themeSeeds: List<ThemeSeed>): List<HomePreviewItemUi> {
        return themeSeeds.mapIndexed { index, seed ->
            val borderStyle = seed.borderStyle.item
            HomePreviewItemUi(
                itemId = index.toLong(),
                sectionType = HomeSectionType.THEME_EDGE,
                presetId = seed.preset.id,
                presetColors = seed.preset.colors,
                borderStyleCategory = seed.borderStyle.category,
                borderStyleId = borderStyle.id,
                borderStyleResId = borderStyle.iconResId
            )
        }
    }

    private fun buildWallpaperItems(
        themeSeeds: List<ThemeSeed>,
        backgrounds: List<BackgroundItem>,
        sectionType: HomeSectionType,
        isLive: Boolean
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
            val selectedBackground = if (hasBackgrounds) {
                shuffledBackgrounds[index]
            } else {
                null
            }
            HomePreviewItemUi(
                itemId = index.toLong(),
                sectionType = sectionType,
                presetId = seed.preset.id,
                presetColors = seed.preset.colors,
                borderStyleCategory = seed.borderStyle.category,
                borderStyleId = borderStyle.id,
                borderStyleResId = if (isLive) 0 else borderStyle.iconResId,
                background = selectedBackground,
                isLive = isLive
            )
        }
    }

    private fun buildUniqueThemeSeeds(count: Int): List<ThemeSeed> {
        if (count <= 0) return emptyList()

        val presets = colorPresetPool.ifEmpty { listOf(FALLBACK_PRESET) }
        val styles = borderStylePool.ifEmpty { listOf(FALLBACK_BORDER_STYLE) }

        val allCombinations = ArrayList<ThemeSeed>(presets.size * styles.size)
        val seenVisualSignatures = HashSet<String>(presets.size * styles.size)
        presets.forEach { preset ->
            styles.forEach { style ->
                val visualSignature = "${preset.colors.joinToString(",")}|${style.item.id}"
                if (seenVisualSignatures.add(visualSignature)) {
                    allCombinations += ThemeSeed(preset = preset, borderStyle = style)
                }
            }
        }

        return allCombinations
            .shuffled()
            .take(count)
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
