package com.medassist.ai.presentation.medication

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.remote.api.DietMedApiService
import com.medassist.ai.data.remote.api.MedicationReminderCreateRequest
import com.medassist.ai.data.remote.api.MedicationReminderDto
import com.medassist.ai.presentation.util.NotificationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MedicationUiState(
    val medications: List<MedicationReminderDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class MedicationReminderViewModel @Inject constructor(
    private val apiService: DietMedApiService,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(MedicationUiState())
    val uiState: StateFlow<MedicationUiState> = _uiState.asStateFlow()

    init {
        loadMedications()
    }

    fun loadMedications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = apiService.getMedications()
                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()
                    _uiState.update { it.copy(medications = list, isLoading = false) }

                    // Schedule local notifications for all active reminders
                    list.filter { it.is_active }.forEach { reminder ->
                        NotificationHelper.scheduleMedicationReminder(context, reminder)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to load medications: ${response.message()}"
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

    fun toggleMedication(uuid: String) {
        viewModelScope.launch {
            try {
                val response = apiService.toggleMedication(uuid)
                if (response.isSuccessful) {
                    loadMedications()
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun addMedication(name: String, dosage: String, frequency: String, time: String, endDate: String?) {
        viewModelScope.launch {
            try {
                val response = apiService.createMedication(
                    MedicationReminderCreateRequest(
                        medication_name = name,
                        dosage = dosage,
                        frequency = frequency,
                        reminder_time = time,
                        end_date = endDate
                    )
                )
                if (response.isSuccessful) {
                    loadMedications()
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
