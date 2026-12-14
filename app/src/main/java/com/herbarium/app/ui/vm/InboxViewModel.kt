package com.herbarium.app.ui.vm

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herbarium.app.di.AppContainer
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class InboxViewModel(private val container: AppContainer) : ViewModel() {
    val items = container.notificationDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val unread = container.notificationDao.observeUnread()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun markAllRead() {
        viewModelScope.launch { container.notificationDao.markAllRead(System.currentTimeMillis()) }
    }

    fun markRead(id: Long) {
        viewModelScope.launch { container.notificationDao.markRead(id, System.currentTimeMillis()) }
    }

    fun remove(id: Long) {
        viewModelScope.launch { container.notificationDao.deleteById(id) }
    }

    fun clear() {
        viewModelScope.launch { container.notificationDao.clear() }
    }
}
