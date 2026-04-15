package com.example.superlighting.ui.themeedgelibrary

import androidx.lifecycle.viewModelScope
import androidx.lifecycle.ViewModel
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
    }

    private data class BorderStyleEntry(
        val category: String,
        val item: BorderStyleItem
    )

    private data class ThemeSeed(
        val preset: EdgePreset,
        val borderStyle: BorderStyleEntry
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

        val seenVisualSignatures = HashSet<String>(presets.size * styles.size)
        val allCombinations = ArrayList<ThemeSeed>(presets.size * styles.size)
        presets.forEach { preset ->
            styles.forEach { style ->
                val visualSignature = "${preset.colors.joinToString(",")}|${style.item.id}"
                if (seenVisualSignatures.add(visualSignature)) {
                    allCombinations += ThemeSeed(
                        preset = preset,
                        borderStyle = style
                    )
                }
            }
        }

        return allCombinations
            .shuffled()
            .take(count)
            .map { seed ->
                ThemeEdgeLibraryItemUi(
                    itemId = createItemId(seed.preset.id, seed.borderStyle.item.id),
                    presetId = seed.preset.id,
                    colors = seed.preset.colors,
                    borderStyleId = seed.borderStyle.item.id,
                    borderStyleResId = seed.borderStyle.item.iconResId,
                    borderStyleCategory = seed.borderStyle.category
                )
            }
    }

    private fun createItemId(presetId: Int, borderStyleId: Int): Long {
        return (presetId.toLong() shl 32) or (borderStyleId.toLong() and 0xFFFFFFFFL)
    }
}
