package com.example.superlighting.ui.edgewallpaperlibrary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.superlighting.data.local.BorderStyleData
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.model.EdgePreset
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class EdgeWallpaperLibraryViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    data class EdgeStylePools(
        val colorPools: List<List<Int>>,
        val borderStyleResIds: List<Int>
    )

    val backgroundsPagingFlow: Flow<PagingData<BackgroundItem>> =
        repository.getBackgroundsPagingRandom().cachedIn(viewModelScope)

    val selectedBackgroundId = repository.getEdgeConfig()
        .map { it.backgroundId }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EdgeLightingConfig.BACKGROUND_NONE_ID
        )

    private val colorPresetPool: List<EdgePreset> by lazy {
        repository.getColorPresets()
    }

    private val borderStyleResPool: List<Int> by lazy {
        BorderStyleData.getCategories()
            .flatMap { category -> BorderStyleData.getItemsByCategory(category) }
            .map { it.iconResId }
            .filter { it != 0 }
    }

    val edgeStylePools: EdgeStylePools by lazy {
        EdgeStylePools(
            colorPools = colorPresetPool.map { it.colors }.ifEmpty { listOf(EdgeLightingConfig().colors) },
            borderStyleResIds = borderStyleResPool.ifEmpty { listOf(0) }
        )
    }

    private val _events = MutableSharedFlow<EdgeWallpaperLibraryUiEvent>()
    val events: SharedFlow<EdgeWallpaperLibraryUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.syncBackgrounds()
        }
    }

    fun onBackgroundSelected(item: BackgroundItem) {
        viewModelScope.launch {
            repository.saveBackgroundId(item.id)
            _events.emit(EdgeWallpaperLibraryUiEvent.Close)
        }
    }
}
