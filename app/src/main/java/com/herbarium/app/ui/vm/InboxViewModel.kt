package com.herbarium.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(private val container: AppContainer) : ViewModel() {
    val items = container.notificationRepository.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unread = container.notificationRepository.unread
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun markAllRead() {
        viewModelScope.launch { container.notificationRepository.markAllRead() }
    }

    fun markRead(id: Long) {
        viewModelScope.launch { container.notificationRepository.markRead(id) }
    }

    fun remove(id: Long) {
        viewModelScope.launch { container.notificationRepository.remove(id) }
    }

    fun clear() {
        viewModelScope.launch { container.notificationRepository.clear() }
    }
}
