package com.example.aichat.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aichat.data.model.Message
import com.example.aichat.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ChatUiState(
  val messages: List<Message> = emptyList(),
  val isLoading: Boolean = false,
  val error: String? = null
)

class ChatViewModel : ViewModel() {
  private val repository = ChatRepository()

  private val _uiState = MutableStateFlow(ChatUiState())
  val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

  init {
    observeMessages()
  }

  private fun observeMessages() {
    viewModelScope.launch {
      repository.getMessagesFlow().collect { messages ->
        _uiState.value = _uiState.value.copy(
          messages = messages,
          error = null
        )
      }
    }
  }

  fun sendMessage(text: String) {
    if (text.isBlank()) return

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoading = true, error = null)

      try {
        // Save user message
        val userMessage = Message(
          text = text,
          isFromUser = true
        )
        repository.saveMessage(userMessage)

        // Get AI response
        val aiResponse = repository.sendMessageToGemini(text)

        // Save AI message
        val aiMessage = Message(
          text = aiResponse,
          isFromUser = false
        )
        repository.saveMessage(aiMessage)

      } catch (e: Exception) {
        _uiState.value = _uiState.value.copy(
          error = e.message ?: "Unknown error occurred"
        )
      } finally {
        _uiState.value = _uiState.value.copy(isLoading = false)
      }
    }
  }

  fun clearError() {
    _uiState.value = _uiState.value.copy(error = null)
  }
}