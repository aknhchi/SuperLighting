package com.example.superlighting.ui.backgroundlibrary

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.lifecycle.ViewModel
import com.example.superlighting.domain.model.BackgroundItem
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
class BackgroundLibraryViewModel @Inject constructor(
    private val repository: EdgeConfigRepository
) : ViewModel() {

    companion object {
        private const val REMOTE_TYPE_IMAGE = 1
    }

    val backgroundsPagingFlow: Flow<PagingData<BackgroundItem>> =
        repository.getBackgroundsPagingRandom(
            types = setOf(REMOTE_TYPE_IMAGE)
        ).cachedIn(viewModelScope)

    val selectedBackgroundId = repository.getEdgeConfig()
        .map { it.backgroundId }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = EdgeLightingConfig.BACKGROUND_NONE_ID
        )

    private val _events = MutableSharedFlow<BackgroundLibraryUiEvent>()
    val events: SharedFlow<BackgroundLibraryUiEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.syncBackgrounds()
        }
    }

    fun onBackgroundSelected(item: BackgroundItem) {
        viewModelScope.launch {
            repository.saveBackgroundId(item.id)
            _events.emit(BackgroundLibraryUiEvent.Close)
        }
    }
}
