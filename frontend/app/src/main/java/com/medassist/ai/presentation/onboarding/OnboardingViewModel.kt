package com.medassist.ai.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.local.preferences.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val currentPage: Int = 0,
    val selectedLanguage: String = "en"
)

sealed interface OnboardingEffect {
    data object NavigateToLogin : OnboardingEffect
}

sealed interface OnboardingEvent {
    data object NextPage : OnboardingEvent
    data object PreviousPage : OnboardingEvent
    data class LanguageSelected(val lang: String) : OnboardingEvent
    data object GetStarted : OnboardingEvent
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private val _effect = Channel<OnboardingEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    init {
        viewModelScope.launch {
            userPreferences.selectedLanguage.collect { lang ->
                _uiState.update { it.copy(selectedLanguage = lang) }
            }
        }
    }

    fun onEvent(event: OnboardingEvent) {
        when (event) {
            is OnboardingEvent.NextPage -> {
                val nextPage = (_uiState.value.currentPage + 1).coerceAtMost(2)
                _uiState.update { it.copy(currentPage = nextPage) }
            }
            is OnboardingEvent.PreviousPage -> {
                val prevPage = (_uiState.value.currentPage - 1).coerceAtLeast(0)
                _uiState.update { it.copy(currentPage = prevPage) }
            }
            is OnboardingEvent.LanguageSelected -> {
                _uiState.update { it.copy(selectedLanguage = event.lang) }
            }
            is OnboardingEvent.GetStarted -> {
                viewModelScope.launch {
                    userPreferences.setSelectedLanguage(_uiState.value.selectedLanguage)
                    userPreferences.setOnboardingCompleted(true)
                    _effect.send(OnboardingEffect.NavigateToLogin)
                }
            }
        }
    }
}
