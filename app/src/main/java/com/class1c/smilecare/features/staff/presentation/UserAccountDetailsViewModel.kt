package com.class1c.smilecare.features.staff.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.repository.UserRepository
import com.class1c.smilecare.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class UserAccountDetailsViewModel @Inject constructor(
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle
): ViewModel() {
    private val _uiState = MutableStateFlow<UserAccountDetailsUIState>(UserAccountDetailsUIState())
    val uiState: StateFlow<UserAccountDetailsUIState> = _uiState.asStateFlow()

    init {
        // Navigation Compose puts the {staffId} route segment in the SavedStateHandle
        // of this destination's ViewModel — that's the ID handed over by the card tap.
        val userId = savedStateHandle.get<String>(Route.UserAccountDetails.ID_ARG).orEmpty()
        _uiState.update { it.copy(userId = userId) }

        if (userId.isBlank()) {
            _uiState.update { it.copy(isLoading = false, error = "No account selected") }
        } else {
            _uiState.update { it.copy(isLoading = true, error = null) }
            viewModelScope.launch {
                runCatching { userRepository.getUserById(userId) }
                    .onSuccess { user ->
                        if (user != null) {
                            _uiState.update { it.copy(user = user, isLoading = false) }
                        } else {
                            _uiState.update { it.copy(isLoading = false, error = "Account not found") }
                        }
                    }
                    .onFailure {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Cannot fetch user. Please check your network connection and try again."
                            )
                        }
                    }
            }
        }
    }
}
