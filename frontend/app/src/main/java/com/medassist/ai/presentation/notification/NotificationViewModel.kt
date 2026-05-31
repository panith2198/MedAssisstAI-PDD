package com.medassist.ai.presentation.notification

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.remote.api.DietMedApiService
import com.medassist.ai.data.remote.api.NotificationDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NotificationUiState(
    val notifications: List<NotificationDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class NotificationViewModel @Inject constructor(
    private val apiService: DietMedApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(NotificationUiState())
    val uiState: StateFlow<NotificationUiState> = _uiState.asStateFlow()

    init {
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = apiService.getNotifications()
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _uiState.update { it.copy(notifications = list, isLoading = false) }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to load notifications: ${response.message()}"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Connection error"
                    )
                }
            }
        }
    }

    fun markAllAsRead() {
        viewModelScope.launch {
            try {
                val response = apiService.markNotificationsRead()
                if (response.isSuccessful) {
                    _uiState.update { state ->
                        state.copy(
                            notifications = state.notifications.map { it.copy(is_read = true) }
                        )
                    }
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
