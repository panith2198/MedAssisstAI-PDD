package com.medassist.ai.presentation.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.remote.api.DietLogCreateRequest
import com.medassist.ai.data.remote.api.DietLogDto
import com.medassist.ai.data.remote.api.DietMedApiService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DietTrackerUiState(
    val dietLogs: List<DietLogDto> = emptyList(),
    val totalCalories: Int = 0,
    val totalWaterMl: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class DietTrackerViewModel @Inject constructor(
    private val apiService: DietMedApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(DietTrackerUiState())
    val uiState: StateFlow<DietTrackerUiState> = _uiState.asStateFlow()

    init {
        loadDietLogs()
    }

    fun loadDietLogs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = apiService.getDietLogs()
                if (response.isSuccessful) {
                    val logs = response.body()?.data ?: emptyList()
                    val cal = logs.sumOf { it.calories }
                    val water = logs.sumOf { it.water_ml }
                    _uiState.update {
                        it.copy(
                            dietLogs = logs,
                            totalCalories = cal,
                            totalWaterMl = water,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to load logs: ${response.message()}"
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

    fun logWater(ml: Int) {
        viewModelScope.launch {
            try {
                val response = apiService.createDietLog(
                    DietLogCreateRequest(
                        meal_type = "Water",
                        food_name = "Water",
                        calories = 0,
                        water_ml = ml
                    )
                )
                if (response.isSuccessful) {
                    loadDietLogs()
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }

    fun logMeal(mealType: String, foodName: String, calories: Int) {
        viewModelScope.launch {
            try {
                val response = apiService.createDietLog(
                    DietLogCreateRequest(
                        meal_type = mealType,
                        food_name = foodName,
                        calories = calories,
                        water_ml = 0
                    )
                )
                if (response.isSuccessful) {
                    loadDietLogs()
                }
            } catch (e: Exception) {
                // handle error
            }
        }
    }
}
