package com.example.superlighting.ui.gallerypicker

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.superlighting.domain.repository.EdgeConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class GalleryPickerViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repository: EdgeConfigRepository
) : ViewModel() {

    private val _images = MutableStateFlow<List<Uri>>(emptyList())
    val images: StateFlow<List<Uri>> = _images.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _events = MutableSharedFlow<GalleryPickerUiEvent>()
    val events: SharedFlow<GalleryPickerUiEvent> = _events.asSharedFlow()

    fun fetchImages() {
        viewModelScope.launch {
            _isLoading.value = true
            _images.value = withContext(Dispatchers.IO) {
                queryImages(appContext)
            }
            _isLoading.value = false
        }
    }

    fun onImageSelected(uri: Uri) {
        viewModelScope.launch {
            repository.saveCustomBackground(uri.toString())
            _events.emit(GalleryPickerUiEvent.Close)
        }
    }

    private fun queryImages(context: Context): List<Uri> {
        val imageList = mutableListOf<Uri>()
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DATE_ADDED
        )
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                imageList.add(
                    Uri.withAppendedPath(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        id.toString()
                    )
                )
            }
        }
        return imageList
    }
}
