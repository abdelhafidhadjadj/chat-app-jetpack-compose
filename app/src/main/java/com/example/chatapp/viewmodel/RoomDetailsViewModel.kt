package com.example.chatapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoomDetailsUiState(
    val members: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isJoined: Boolean = false
)

class RoomDetailsViewModel : ViewModel() {
    private val repository = ChatRepository()

    private val _uiState = MutableStateFlow(RoomDetailsUiState())
    val uiState: StateFlow<RoomDetailsUiState> = _uiState.asStateFlow()

    fun loadRoomMembers(roomId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.getRoomMembers(roomId).fold(
                onSuccess = { members ->
                    _uiState.update {
                        it.copy(
                            members = members,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            error = error.message,
                            isLoading = false
                        )
                    }
                }
            )
        }
    }

    fun joinRoom(roomId: String, userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            // Join via REST
            repository.joinRoomRest(roomId, userId).fold(
                onSuccess = {
                    // Then join via gRPC
                    repository.joinRoom(roomId, userId).fold(
                        onSuccess = {
                            _uiState.update {
                                it.copy(
                                    isJoined = true,
                                    isLoading = false
                                )
                            }
                            // Reload members
                            loadRoomMembers(roomId)
                        },
                        onFailure = { error ->
                            _uiState.update {
                                it.copy(
                                    error = error.message,
                                    isLoading = false
                                )
                            }
                        }
                    )
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            error = error.message,
                            isLoading = false
                        )
                    }
                }
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}