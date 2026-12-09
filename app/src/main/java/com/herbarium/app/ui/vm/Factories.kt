package com.herbarium.app.ui.vm

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.herbarium.app.di.AppContainer

fun homeViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { HomeViewModel(container) }
}

fun addViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { AddViewModel(container) }
}

fun historyViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { HistoryViewModel(container) }
}

fun rewardsViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { RewardsViewModel(container) }
}

fun budgetViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { BudgetViewModel(container) }
}

fun settingsViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { SettingsViewModel(container) }
}

fun accountsViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { AccountsViewModel(container) }
}

fun recurringViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { RecurringViewModel(container) }
}

fun scribbleViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { ScribbleViewModel(container) }
}

fun inboxViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { InboxViewModel(container) }
}
