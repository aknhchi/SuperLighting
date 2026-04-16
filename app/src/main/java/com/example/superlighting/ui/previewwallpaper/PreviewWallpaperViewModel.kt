package com.example.superlighting.ui.previewwallpaper

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.data.preferences.VideoWallpaperDataStore
import com.example.superlighting.domain.repository.DeviceWallpaperManager
import com.example.superlighting.domain.repository.WallpaperTarget
import com.example.superlighting.ui.wallpaper.model.WallpaperTabType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber

data class PreviewWallpaperUiState(
    val wallpaperId: Int = -1,
    val wallpaperType: Int = WallpaperTabType.IMAGE,
    val wallpaperSource: String = "",
    val wallpaperThumb: String = ""
) {
    val isLiveWallpaper: Boolean
        get() = wallpaperType == WallpaperTabType.LIVE

    val imagePreviewSource: String
        get() = if (isLiveWallpaper) {
            wallpaperThumb.ifBlank { wallpaperSource }
        } else {
            wallpaperSource.ifBlank { wallpaperThumb }
        }
}

sealed interface PreviewWallpaperEvent {
    data object LaunchLiveWallpaperPicker : PreviewWallpaperEvent
    data object ApplySuccess : PreviewWallpaperEvent
    data object ApplyFailed : PreviewWallpaperEvent
}

@HiltViewModel
class PreviewWallpaperViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val deviceWallpaperManager: DeviceWallpaperManager,
    private val videoWallpaperDataStore: VideoWallpaperDataStore,
    @ApplicationContext private val appContext: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PreviewWallpaperUiState(
            wallpaperId = savedStateHandle.get<Int>(PreviewWallpaperNav.ARG_WALLPAPER_ID) ?: -1,
            wallpaperType = PreviewWallpaperNav.resolveType(
                savedStateHandle.get<Int>(PreviewWallpaperNav.ARG_WALLPAPER_TYPE)
                    ?: WallpaperTabType.IMAGE
            ),
            wallpaperSource = savedStateHandle
                .get<String>(PreviewWallpaperNav.ARG_WALLPAPER_SOURCE)
                .orEmpty(),
            wallpaperThumb = savedStateHandle
                .get<String>(PreviewWallpaperNav.ARG_WALLPAPER_THUMB)
                .orEmpty()
        )
    )
    val uiState: StateFlow<PreviewWallpaperUiState> = _uiState.asStateFlow()

    private val _isApplying = MutableStateFlow(false)
    val isApplying: StateFlow<Boolean> = _isApplying.asStateFlow()

    private val _events = Channel<PreviewWallpaperEvent>()
    val events: Flow<PreviewWallpaperEvent> = _events.receiveAsFlow()

    fun applyImageWallpaper(target: WallpaperTarget) {
        if (_isApplying.value) return

        val source = _uiState.value.imagePreviewSource
        if (source.isBlank()) {
            emitEvent(PreviewWallpaperEvent.ApplyFailed)
            return
        }

        viewModelScope.launch {
            _isApplying.value = true
            try {
                val success = deviceWallpaperManager.setWallpaper(source, target)
                emitEvent(
                    if (success) PreviewWallpaperEvent.ApplySuccess
                    else PreviewWallpaperEvent.ApplyFailed
                )
            } catch (throwable: Throwable) {
                Timber.e(throwable, "Failed to apply image wallpaper")
                emitEvent(PreviewWallpaperEvent.ApplyFailed)
            } finally {
                _isApplying.value = false
            }
        }
    }

    fun applyVideoWallpaper() {
        if (_isApplying.value) return

        val source = _uiState.value.wallpaperSource
        if (source.isBlank()) {
            emitEvent(PreviewWallpaperEvent.ApplyFailed)
            return
        }

        viewModelScope.launch {
            _isApplying.value = true
            try {
                val localVideoPath = resolveVideoPath(source)
                if (localVideoPath.isNullOrBlank()) {
                    emitEvent(PreviewWallpaperEvent.ApplyFailed)
                    return@launch
                }

                videoWallpaperDataStore.saveVideoPath(localVideoPath)
                emitEvent(PreviewWallpaperEvent.LaunchLiveWallpaperPicker)
            } catch (throwable: Throwable) {
                Timber.e(throwable, "Failed to prepare live wallpaper video")
                emitEvent(PreviewWallpaperEvent.ApplyFailed)
            } finally {
                _isApplying.value = false
            }
        }
    }

    fun onLiveWallpaperPickerResult(resultCode: Int) {
        val wallpaperInfo = android.app.WallpaperManager.getInstance(appContext).wallpaperInfo
        val isOurLiveWallpaper = wallpaperInfo != null && wallpaperInfo.packageName == appContext.packageName

        // Some OEM devices return RESULT_CANCELED instead of RESULT_OK even when successful.
        // So we check if our live wallpaper service is currently active.
        if (isOurLiveWallpaper || resultCode == android.app.Activity.RESULT_OK) {
            emitEvent(PreviewWallpaperEvent.ApplySuccess)
        }
    }

    fun onLiveWallpaperPickerLaunchFailed() {
        emitEvent(PreviewWallpaperEvent.ApplyFailed)
    }

    private suspend fun resolveVideoPath(source: String): String? = withContext(Dispatchers.IO) {
        val uri = Uri.parse(source)
        return@withContext when {
            source.startsWith("http://", ignoreCase = true) ||
                source.startsWith("https://", ignoreCase = true) -> {
                downloadRemoteVideo(source)
            }

            uri.scheme.equals("content", ignoreCase = true) -> {
                copyContentUriToLocal(uri)
            }

            uri.scheme.equals("file", ignoreCase = true) -> {
                uri.path
                    ?.let(::File)
                    ?.takeIf(File::exists)
                    ?.absolutePath
            }

            else -> {
                File(source)
                    .takeIf(File::exists)
                    ?.absolutePath
            }
        }
    }

    private fun downloadRemoteVideo(url: String): String? {
        val file = File(appContext.filesDir, buildVideoFileName())
        if (file.exists() && file.length() > 0L) {
            return file.absolutePath
        }

        return runCatching {
            URL(url).openStream().use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            file.absolutePath
        }.onFailure { throwable ->
            Timber.e(throwable, "Failed to download video wallpaper")
        }.getOrNull()
    }

    private fun copyContentUriToLocal(uri: Uri): String? {
        val file = File(appContext.filesDir, buildVideoFileName())
        val copied = runCatching {
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
                true
            } ?: false
        }.onFailure { throwable ->
            Timber.e(throwable, "Failed to copy video uri: %s", uri)
        }.getOrDefault(false)

        return if (copied) file.absolutePath else null
    }

    private fun buildVideoFileName(): String {
        val id = _uiState.value.wallpaperId
        return if (id > 0) {
            "live_wallpaper_$id.mp4"
        } else {
            "live_wallpaper_${System.currentTimeMillis()}.mp4"
        }
    }

    private fun emitEvent(event: PreviewWallpaperEvent) {
        viewModelScope.launch {
            _events.send(event)
        }
    }
}
