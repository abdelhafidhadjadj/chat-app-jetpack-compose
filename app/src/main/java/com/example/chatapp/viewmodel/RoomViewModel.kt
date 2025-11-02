package com.example.chatapp.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.data.model.Room
import com.example.chatapp.data.model.User
import com.example.chatapp.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RoomUiState(
    val rooms: List<Room> = emptyList(),
    val currentUser: User? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class RoomViewModel : ViewModel() {
    private val repository = ChatRepository()

    private val _uiState = MutableStateFlow(RoomUiState())
    val uiState: StateFlow<RoomUiState> = _uiState.asStateFlow()

    init {
        loadRooms()
    }

    fun setUser(user: User) {
        _uiState.update { it.copy(currentUser = user) }
    }

    fun loadRooms() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.getAllRooms().fold(
                onSuccess = { rooms ->
                    _uiState.update {
                        it.copy(
                            rooms = rooms,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    // Si l'API échoue, utiliser les rooms par défaut
                    val defaultRooms = listOf(
                        Room(id = "default-room", name = "Général"),
                        Room(id = "tech-room", name = "Tech"),
                        Room(id = "random-room", name = "Random")
                    )
                    _uiState.update {
                        it.copy(
                            rooms = defaultRooms,
                            error = "Utilisation des salons par défaut",
                            isLoading = false
                        )
                    }
                }
            )
        }
    }

    fun createRoom(roomName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }

            repository.createRoom(roomName).fold(
                onSuccess = { newRoom ->
                    _uiState.update { state ->
                        state.copy(
                            rooms = state.rooms + newRoom,
                            isLoading = false
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            error = "Erreur: ${error.message}",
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