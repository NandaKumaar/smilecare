package com.class1c.smilecare.features.services.servicedetail.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.class1c.smilecare.domain.repository.ServiceRepository
import com.class1c.smilecare.navigation.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ServiceDetailViewModel @Inject constructor(
    private val serviceRepository: ServiceRepository,
    private val savedStateHandle: SavedStateHandle
): ViewModel() {

    private val _uiState = MutableStateFlow(ServiceDetailUIState())
    val uiState: StateFlow<ServiceDetailUIState> = _uiState.asStateFlow()

    fun onEvent(event: ServiceDetailEvent) = when (event) {
        ServiceDetailEvent.RequestDelete -> _uiState.update { it.copy(showDeleteDialog = true) }
        ServiceDetailEvent.DismissDelete -> _uiState.update { it.copy(showDeleteDialog = false) }
        ServiceDetailEvent.ConfirmDelete -> {
            val id = _uiState.value.serviceId
            if (id.isBlank() || id == "No service selected.") {
                _uiState.update { it.copy(showDeleteDialog = false, error = "No service selected") }
            } else {
                _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false) }
                viewModelScope.launch {
                    runCatching { serviceRepository.deleteService(id) }
                        .onSuccess { _uiState.update { it.copy(isDeleting = false, deleted = true) } }
                        .onFailure {
                            _uiState.update {
                                it.copy(
                                    isDeleting = false,
                                    error = "Failed to delete service. Check your connection and try again."
                                )
                            }
                        }
                }
            }
        }
    }

    init {
        val serviceId = savedStateHandle.get<String>(Route.ServiceDetail.ID_ARG).orEmpty()

        if (serviceId.isBlank()) {
            _uiState.update { it.copy(serviceId = "No service selected.") }
        } else {
            _uiState.update { it.copy(isLoading = true) }

            viewModelScope.launch {
                runCatching { serviceRepository.getServiceById(serviceId) }
                    .onSuccess { s ->
                        if (s == null) _uiState.update { it.copy(isLoading = false, error = "Service does not exist") }
                        else _uiState.update {
                            it.copy(service = s, serviceId = serviceId, isLoading = false)
                        }
                    }
                    .onFailure {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = "Cannot fetch service. Please check your network connection and try again."
                            )
                        }
                    }
            }
        }
    }
}
