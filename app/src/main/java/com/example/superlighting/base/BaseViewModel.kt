package com.example.superlighting.base

import androidx.lifecycle.ViewModel

/**
 * Sealed class quản lý UI State cho toàn bộ ViewModel.
 * Dùng StateFlow<UiState<T>> thay cho LiveData theo chuẩn android-kotlin-expert.
 */
sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

/**
 * BaseViewModel cung cấp nền tảng chung cho tất cả ViewModel trong app.
 */
abstract class BaseViewModel : ViewModel()
