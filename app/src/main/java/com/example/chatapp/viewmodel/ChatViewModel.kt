package com.example.chatapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.data.model.EncryptionType
import com.example.chatapp.data.model.Message
import com.example.chatapp.data.repository.ChatRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val currentUserId: String = "",
    val currentUsername: String = "",
    val currentRoomId: String = "",
    val selectedEncryption: EncryptionType = EncryptionType.NONE,
    val encryptionKey: String = "",
    //val usernames: Map<String, String> = emptyMap(),
    val typingUsers: Set<String> = emptySet(),
    val messageReads: Map<String, Set<String>> = emptyMap()

)

class ChatViewModel : ViewModel() {
    private val repository = ChatRepository()

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var typingJob: Job? = null

    fun setUser(userId: String, username: String, roomId: String) {
        _uiState.update {
            it.copy(
                currentUserId = userId,
                currentUsername = username,
                currentRoomId = roomId,
            )
        }
        joinRoom(roomId, userId)
        loadMessages(roomId)
        startStreamingMessages(roomId)
        startStreamingTyping(roomId)
        startStreamingReadReceipts(roomId)
    }

    private fun joinRoom(roomId: String, userId: String) {
        viewModelScope.launch {
            repository.joinRoom(roomId, userId)
        }
    }

    private fun loadMessages(roomId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            repository.getMessages(roomId).fold(
                onSuccess = { messages ->
                    _uiState.update { state ->
                        state.copy(
                            messages = messages.map { msg ->
                                msg.copy(isOwn = msg.sender == state.currentUserId)
                                // senderName est déjà correct dans msg
                            },
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { it.copy(error = error.message, isLoading = false) }
                }
            )
        }
    }

    private fun startStreamingMessages(roomId: String) {
        viewModelScope.launch {
            try {
                repository.streamMessages(roomId).collect { message ->
                    _uiState.update { state ->

                        val updatedMessages = state.messages + message.copy(
                            isOwn = message.sender == state.currentUserId
                        )
                        state.copy(messages = updatedMessages)
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    private fun startStreamingTyping(roomId: String) {
        viewModelScope.launch {
            try {
                repository.streamTyping(roomId).collect { event ->
                    // Ignore our own typing events
                    if (event.userId != _uiState.value.currentUserId) {
                        _uiState.update { state ->
                            val updatedTyping = if (event.isTyping) {
                                state.typingUsers + event.username
                            } else {
                                state.typingUsers - event.username
                            }
                            state.copy(typingUsers = updatedTyping)
                        }
                    }
                }
            } catch (e: Exception) {
                // Silent fail for typing - not critical
            }
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank()) return

        viewModelScope.launch {
            val state = _uiState.value
            repository.sendMessage(
                roomId = state.currentRoomId,
                sender = state.currentUserId,
                senderName = state.currentUsername,
                content = content,
                encryptionType = state.selectedEncryption,
                encryptionKey = state.encryptionKey
            ).fold(
                onSuccess = {
                    // Message will be received via stream
                },
                onFailure = { error ->
                    _uiState.update { it.copy(error = error.message) }
                }
            )
        }
    }

    fun onTypingChanged(isTyping: Boolean) {
        typingJob?.cancel()

        val state = _uiState.value
        viewModelScope.launch {
            repository.sendTyping(
                roomId = state.currentRoomId,
                userId = state.currentUserId,
                username = state.currentUsername,
                isTyping = isTyping
            )
        }

        // Auto-stop typing after 3 seconds
        if (isTyping) {
            typingJob = viewModelScope.launch {
                delay(3000)
                repository.sendTyping(
                    roomId = state.currentRoomId,
                    userId = state.currentUserId,
                    username = state.currentUsername,
                    isTyping = false
                )
            }
        }
    }

    fun setEncryption(type: EncryptionType, key: String) {
        _uiState.update { it.copy(selectedEncryption = type, encryptionKey = key) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun startStreamingReadReceipts(roomId: String) {
        viewModelScope.launch {
            try {
                repository.streamReadReceipts(roomId).collect { event ->
                    _uiState.update { state ->
                        val updatedReads = state.messageReads.toMutableMap()
                        val currentReaders = updatedReads[event.messageId] ?: emptySet()
                        updatedReads[event.messageId] = currentReaders + event.userId

                        // Update messages with read status
                        val updatedMessages = state.messages.map { msg ->
                            if (msg.id == event.messageId) {
                                msg.copy(
                                    readBy = updatedReads[msg.id] ?: emptySet(),
                                    isRead = (updatedReads[msg.id]?.size ?: 0) > 0
                                )
                            } else {
                                msg
                            }
                        }

                        state.copy(
                            messageReads = updatedReads,
                            messages = updatedMessages
                        )
                    }
                }
            } catch (e: Exception) {
                // Silent fail for read receipts
            }
        }
    }

    // NOUVEAU: Mark message as read
    fun markMessageAsRead(messageId: String) {
        viewModelScope.launch {
            val state = _uiState.value
            // Don't mark own messages as read
            val message = state.messages.find { it.id == messageId }
            if (message?.isOwn == true) return@launch

            repository.markAsRead(messageId, state.currentUserId)
        }
    }

    // NOUVEAU: Mark multiple messages as read
    fun markMessagesAsRead(messageIds: List<String>) {
        messageIds.forEach { markMessageAsRead(it) }
    }


}