package com.medassist.ai.presentation.diet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.remote.api.DietMedApiService
import com.medassist.ai.data.remote.api.DietSuggestionDto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DietSuggestionUiState(
    val recommendedFoods: List<String> = emptyList(),
    val avoidFoods: List<String> = emptyList(),
    val advice: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class DietSuggestionViewModel @Inject constructor(
    private val apiService: DietMedApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(DietSuggestionUiState())
    val uiState: StateFlow<DietSuggestionUiState> = _uiState.asStateFlow()

    init {
        loadSuggestions()
    }

    fun loadSuggestions() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = apiService.getDietSuggestions()
                if (response.isSuccessful && response.body()?.data != null) {
                    val body = response.body()!!.data!!
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            recommendedFoods = body.recommended_foods,
                            avoidFoods = body.avoid_foods,
                            advice = body.advice
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Failed to load suggestions: ${response.message()}"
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
}
