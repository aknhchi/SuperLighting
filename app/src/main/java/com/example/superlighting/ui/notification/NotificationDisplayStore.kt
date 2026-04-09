package com.example.superlighting.ui.notification

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationDisplayStore {

    private val _currentItem = MutableStateFlow<NotificationDisplayItem?>(null)
    val currentItem: StateFlow<NotificationDisplayItem?> = _currentItem.asStateFlow()

    fun update(item: NotificationDisplayItem) {
        _currentItem.value = item
    }

    fun clear() {
        _currentItem.value = null
    }

    fun clearIfMatches(notificationKey: String) {
        if (_currentItem.value?.notificationKey == notificationKey) {
            _currentItem.value = null
        }
    }
}
