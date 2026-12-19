package com.example.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.BankAccountEntity
import com.example.data.BankCatalog
import com.example.data.BankInfo
import com.example.data.QrDisplayMode
import com.example.data.QrHistoryEntity
import com.example.data.QrNhanhRepository
import com.example.data.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val accounts: List<BankAccountEntity> = emptyList(),
    val allBanks: List<BankInfo> = BankCatalog.banks,
    val defaultAccount: BankAccountEntity? = null,
    val recentHistory: List<QrHistoryEntity> = emptyList(),
    val allHistory: List<QrHistoryEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val isSyncingBanks: Boolean = false,
    val isLoaded: Boolean = false
)

class MainViewModel(
    private val repository: QrNhanhRepository
) : ViewModel() {

    private val isSyncingBanks = MutableStateFlow(false)

    val uiState: StateFlow<MainUiState> = combine(
        repository.accounts,
        repository.history,
        repository.userPreferences,
        repository.allBanks,
        isSyncingBanks
    ) { accounts, history, prefs, banks, syncing ->
        val primary = accounts.firstOrNull { it.isDefault } ?: accounts.firstOrNull()
        MainUiState(
            accounts = accounts,
            allBanks = banks,
            defaultAccount = primary,
            recentHistory = history.take(5),
            allHistory = history,
            preferences = prefs,
            isSyncingBanks = syncing,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.syncBanksIfNeeded(force = false)
        }
    }

    fun syncBanksNow(onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            isSyncingBanks.value = true
            val success = try {
                repository.syncBanksIfNeeded(force = true)
            } finally {
                isSyncingBanks.value = false
            }
            onComplete(success)
        }
    }

    fun saveAccount(account: BankAccountEntity) {
        viewModelScope.launch {
            repository.saveAccount(account)
        }
    }

    fun setDefaultAccount(accountId: Long) {
        viewModelScope.launch {
            repository.setDefaultAccount(accountId)
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            repository.deleteAccount(accountId)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun setAutoMaxBrightness(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoMaxBrightness(enabled)
        }
    }

    fun setClipboardSuggestionsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setClipboardSuggestionsEnabled(enabled)
        }
    }

    fun setDefaultTransferNote(note: String) {
        viewModelScope.launch {
            repository.setDefaultTransferNote(note)
        }
    }

    fun setQrDisplayMode(mode: QrDisplayMode) {
        viewModelScope.launch {
            repository.setQrDisplayMode(mode)
        }
    }

    companion object {
        fun factory(repository: QrNhanhRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository) as T
                }
            }
    }
}
