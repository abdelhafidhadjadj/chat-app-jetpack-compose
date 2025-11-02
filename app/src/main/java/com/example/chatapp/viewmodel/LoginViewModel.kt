package com.example.chatapp.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.data.local.UserPreferences
import com.example.chatapp.data.model.User
import com.example.chatapp.data.repository.ChatRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: User? = null,
    val isCheckingStoredUser: Boolean = true
)

class LoginViewModel(private val context: Context) : ViewModel() {
    private val repository = ChatRepository()
    private val userPreferences = UserPreferences(context)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        checkStoredUser()
    }

    private fun checkStoredUser() {
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingStoredUser = true) }

            val userId = userPreferences.userIdFlow.first()
            val username = userPreferences.usernameFlow.first()

            if (userId != null && username != null) {
                // Utilisateur trouvé dans le cache
                _uiState.update {
                    it.copy(
                        user = User(id = userId, username = username),
                        isCheckingStoredUser = false
                    )
                }
            } else {
                _uiState.update { it.copy(isCheckingStoredUser = false) }
            }
        }
    }

    fun createUser(username: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            repository.createUser(username).fold(
                onSuccess = { user ->
                    // Sauvegarder l'utilisateur localement
                    userPreferences.saveUser(user.id, user.username)

                    _uiState.update {
                        it.copy(
                            user = user,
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

    fun logout() {
        viewModelScope.launch {
            userPreferences.clearUser()
            _uiState.update {
                it.copy(user = null)
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}