package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.getAccountNumber
import com.example.data.database.ChatMessageEntity
import com.example.data.database.SystemConfigEntity
import com.example.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    // Dynamic UI states
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _showPlanDetailsDialog = MutableStateFlow(false)
    val showPlanDetailsDialog: StateFlow<Boolean> = _showPlanDetailsDialog.asStateFlow()

    // Observe room streams reactively as state in ViewModel scope
    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.allMessagesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val sessionState = repository.sessionStateFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val serverConfig = repository.configFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SystemConfigEntity()
        )

    /**
     * Issue User prompt asynchronously
     */
    fun sendMessage(messageText: String) {
        if (messageText.isBlank()) return
        
        viewModelScope.launch {
            _isLoading.value = true
            
            // Send the statement through repository pipeline
            val response = repository.sendMessage(messageText)
            
            // Check if active session context is received but has an empty/blank account identifier
            // (e.g. Anonymous lead status registration phase)
            val ctx = response.session_context
            if (ctx != null && ctx.getAccountNumber().isNullOrBlank()) {
                _showPlanDetailsDialog.value = true
            }
            
            _isLoading.value = false
        }
    }

    /**
     * Save dynamic FastAPI credentials
     */
    fun updateServerConfig(ip: String, port: String) {
        viewModelScope.launch {
            repository.saveConfig(ip.trim(), port.trim())
        }
    }

    /**
     * Reset database records
     */
    fun clearConversation() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun dismissPlanDetailsDialog() {
        _showPlanDetailsDialog.value = false
    }

    fun triggerPlanDetailsManual() {
        _showPlanDetailsDialog.value = true
    }
}
