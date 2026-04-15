package com.example.superlighting.ui.themeedgelibrary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BorderStyleItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import com.example.superlighting.engine.EdgeLightingLiveConfigBus
import com.example.superlighting.ui.themeedgelibrary.model.ThemeEdgeLibraryItemUi
import com.example.superlighting.ui.themeedgelibrary.model.ThemeEdgeLibraryUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class ThemeEdgeLibraryViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val ITEM_COUNT = 150
        private const val MAX_RANDOM_TRIES_FACTOR = 6
    }

    private data class BorderStyleEntry(
        val category: String,
        val item: BorderStyleItem
    )

    private val _uiState = MutableStateFlow(ThemeEdgeLibraryUiState())
    val uiState: StateFlow<ThemeEdgeLibraryUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<ThemeEdgeLibraryUiEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<ThemeEdgeLibraryUiEvent> = _events.asSharedFlow()
    private var latestConfig: EdgeLightingConfig = EdgeLightingConfig()

    private val presetPool: List<EdgePreset> by lazy {
        repository.getColorPresets()
    }

    private val borderStylePool: List<BorderStyleEntry> by lazy {
        BorderStyleData.getCategories()
            .map { it.lowercase() }
            .flatMap { category ->
                BorderStyleData.getItemsByCategory(category)
                    .map { style -> BorderStyleEntry(category = category, item = style) }
            }
    }

    init {
        observeSelectedConfig()
        loadItems()
    }

    fun onEdgeSelected(item: ThemeEdgeLibraryItemUi) {
        viewModelScope.launch {
            EdgeLightingLiveConfigBus.publish(
                latestConfig.copy(
                    colorPresetIndex = item.presetId,
                    colors = item.colors,
                    borderStyleCategory = item.borderStyleCategory,
                    borderStyleId = item.borderStyleId,
                    borderStyleDrawableResId = item.borderStyleResId
                )
            )
            repository.saveColorPreset(item.presetId)
            repository.saveBorderStyleCategory(item.borderStyleCategory)
            repository.saveBorderStyleId(item.borderStyleId)
            _events.emit(ThemeEdgeLibraryUiEvent.OpenPreviewEdge)
        }
    }

    private fun observeSelectedConfig() {
        viewModelScope.launch {
            repository.getEdgeConfig().collect { config ->
                latestConfig = config
                _uiState.update { state ->
                    state.copy(
                        selectedItemId = createItemId(
                            presetId = config.colorPresetIndex,
                            borderStyleId = config.borderStyleId
                        )
                    )
                }
            }
        }
    }

    private fun loadItems() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            val generatedItems = withContext(Dispatchers.Default) {
                buildRandomItems(ITEM_COUNT)
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    items = generatedItems
                )
            }
        }
    }

    private fun buildRandomItems(count: Int): List<ThemeEdgeLibraryItemUi> {
        val presets = presetPool.ifEmpty {
            listOf(
                EdgePreset(
                    id = 0,
                    name = "Fallback",
                    colors = listOf(0xFFFF00FF.toInt(), 0xFF00E5FF.toInt())
                )
            )
        }

        val styles = borderStylePool.ifEmpty {
            listOf(
                BorderStyleEntry(
                    category = "animal",
                    item = BorderStyleItem(id = 0, iconResId = 0, name = "Default")
                )
            )
        }

        val random = Random(System.currentTimeMillis())
        val uniqueIds = HashSet<Long>(count * 2)
        val result = ArrayList<ThemeEdgeLibraryItemUi>(count)

        var tries = 0
        val maxTries = (count * MAX_RANDOM_TRIES_FACTOR).coerceAtLeast(count)

        while (result.size < count && tries < maxTries) {
            tries++

            val preset = presets[random.nextInt(presets.size)]
            val styleEntry = styles[random.nextInt(styles.size)]
            val itemId = createItemId(preset.id, styleEntry.item.id)

            if (!uniqueIds.add(itemId)) continue

            result += ThemeEdgeLibraryItemUi(
                itemId = itemId,
                presetId = preset.id,
                colors = preset.colors,
                borderStyleId = styleEntry.item.id,
                borderStyleResId = styleEntry.item.iconResId,
                borderStyleCategory = styleEntry.category
            )
        }

        if (result.size < count) {
            for (preset in presets.shuffled(random)) {
                for (styleEntry in styles.shuffled(random)) {
                    if (result.size >= count) return result

                    val itemId = createItemId(preset.id, styleEntry.item.id)
                    if (!uniqueIds.add(itemId)) continue

                    result += ThemeEdgeLibraryItemUi(
                        itemId = itemId,
                        presetId = preset.id,
                        colors = preset.colors,
                        borderStyleId = styleEntry.item.id,
                        borderStyleResId = styleEntry.item.iconResId,
                        borderStyleCategory = styleEntry.category
                    )
                }
            }
        }

        return result
    }

    private fun createItemId(presetId: Int, borderStyleId: Int): Long {
        return (presetId.toLong() shl 32) or (borderStyleId.toLong() and 0xFFFFFFFFL)
    }
}
