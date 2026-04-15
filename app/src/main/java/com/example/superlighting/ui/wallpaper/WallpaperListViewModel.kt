package com.example.superlighting.ui.wallpaper

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.ui.wallpaper.model.WallpaperTabType
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.example.superlighting.domain.model.BackgroundItem
import com.example.superlighting.domain.repository.EdgeConfigRepository
import com.example.superlighting.engine.EdgeLightingConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class WallpaperListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val ARG_REMOTE_TYPE = "arg_remote_type"
    }

    private val remoteType: Int = savedStateHandle.get<Int>(ARG_REMOTE_TYPE)
        ?.takeIf { it > 0 }
        ?: WallpaperTabType.IMAGE

    val backgroundsPagingFlow: Flow<PagingData<BackgroundItem>> =
        repository.getBackgroundsPagingRandom(types = setOf(remoteType)).cachedIn(viewModelScope)

    val selectedBackgroundId = repository.getEdgeConfig()
        .map { it.backgroundId }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EdgeLightingConfig.BACKGROUND_NONE_ID
        )

    init {
        viewModelScope.launch {
            repository.syncBackgrounds()
        }
    }

    fun onWallpaperSelected(item: BackgroundItem) {
        viewModelScope.launch {
            repository.saveBackgroundId(item.id)
        }
    }
}
