package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.OperationStatus
import com.example.data.RechargeHistoryItem
import com.example.data.RechargeHistoryRepository
import com.example.domain.Carrier
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RechargeHistoryRepository(
        AppDatabase.getInstance(application).rechargeHistoryDao()
    )

    val historyItems: StateFlow<List<RechargeHistoryItem>> = repository.historyItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun recordOperation(carrier: Carrier, status: OperationStatus) {
        viewModelScope.launch {
            repository.recordOperation(carrier = carrier, status = status)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }
}
