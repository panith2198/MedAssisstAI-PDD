package com.medassist.ai.presentation.symptom

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.model.SymptomResult
import com.medassist.ai.domain.repository.SymptomRepository
import com.medassist.ai.domain.usecase.symptom.AnalyzeSymptomsUseCase
import com.medassist.ai.domain.usecase.symptom.Resource
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.db.entity.toDomain
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class SymptomUiState(
    val text: String = "",
    val language: String = "en",
    val charCount: Int = 0,
    val isVoiceListening: Boolean = false,
    val detectedLanguage: String? = null,
    val isDetectingLanguage: Boolean = false,
    val isAutoDetectEnabled: Boolean = true,
    val includeHealthProfile: Boolean = true,
    val isLoading: Boolean = false,
    val result: SymptomResult? = null,
    val checkDetails: SymptomCheck? = null,
    val isLoadingDetails: Boolean = false,
    val error: String? = null,
    val loadingStatusText: String = "Analyzing symptoms...",
    // Compatibility properties to support existing code
    val inputText: String = "",
    val selectedLanguage: String = "en",
    val isListening: Boolean = false,
    val isAnalyzing: Boolean = false,
    val analysisResult: SymptomResult? = null
)

sealed interface SymptomEvent {
    data class TextChanged(val text: String) : SymptomEvent
    data class LanguageSelected(val lang: String) : SymptomEvent
    object ToggleVoice : SymptomEvent
    object Analyze : SymptomEvent
    object ToggleHealthContext : SymptomEvent
}

sealed interface SymptomEffect {
    data class NavigateToResult(val checkId: String) : SymptomEffect
    data class ShowError(val message: String) : SymptomEffect
    data class ShowSnackbar(val message: String) : SymptomEffect
}

@OptIn(FlowPreview::class)
@HiltViewModel
class SymptomViewModel @Inject constructor(
    private val analyzeSymptomsUseCase: AnalyzeSymptomsUseCase,
    private val symptomRepository: SymptomRepository,
    private val userPreferences: UserPreferences,
    private val symptomCheckDao: SymptomCheckDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(SymptomUiState())
    val uiState: StateFlow<SymptomUiState> = _uiState.asStateFlow()

    private val _effect = Channel<SymptomEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val _inputTextFlow = MutableSharedFlow<String>(replay = 0)

    private var analysisJob: Job? = null
    private var loadingStatusJob: Job? = null

    init {
        viewModelScope.launch {
            val lang = userPreferences.selectedLanguage.first()
            _uiState.update {
                it.copy(
                    language = lang,
                    selectedLanguage = lang
                )
            }
        }

        // Language Debounce: uses debounce(800) operator on text flow
        viewModelScope.launch {
            _inputTextFlow
                .debounce(800)
                .filter { it.trim().length >= 5 }
                .collect { text ->
                    _uiState.update { it.copy(isDetectingLanguage = true) }
                    val detected = localLangDetect(text)
                    _uiState.update {
                        it.copy(
                            detectedLanguage = detected,
                            isDetectingLanguage = false
                        )
                    }
                    if (_uiState.value.isAutoDetectEnabled) {
                        _uiState.update {
                            it.copy(
                                language = detected,
                                selectedLanguage = detected
                            )
                        }
                    }
                }
        }
    }

    fun onEvent(event: SymptomEvent) {
        when (event) {
            is SymptomEvent.TextChanged -> updateInputText(event.text)
            is SymptomEvent.LanguageSelected -> {
                if (event.lang == "auto") {
                    selectAutoDetect()
                } else {
                    selectManualLanguage(event.lang)
                }
            }
            is SymptomEvent.ToggleVoice -> toggleListening()
            is SymptomEvent.Analyze -> analyzeSymptoms()
            is SymptomEvent.ToggleHealthContext -> toggleIncludeHealthProfile()
        }
    }

    fun updateInputText(text: String) {
        _uiState.update {
            it.copy(
                text = text,
                inputText = text,
                charCount = text.length,
                error = null
            )
        }
        viewModelScope.launch {
            _inputTextFlow.emit(text)
        }
    }

    fun selectManualLanguage(lang: String) {
        _uiState.update {
            it.copy(
                language = lang,
                selectedLanguage = lang,
                isAutoDetectEnabled = false
            )
        }
    }

    fun selectAutoDetect() {
        _uiState.update {
            val detected = it.detectedLanguage ?: "en"
            it.copy(
                isAutoDetectEnabled = true,
                language = detected,
                selectedLanguage = detected
            )
        }
    }

    fun toggleIncludeHealthProfile() {
        _uiState.update {
            it.copy(
                includeHealthProfile = !it.includeHealthProfile
            )
        }
    }

    fun setListeningState(listening: Boolean) {
        _uiState.update {
            it.copy(
                isListening = listening,
                isVoiceListening = listening
            )
        }
    }

    fun toggleListening() {
        val nextListening = !_uiState.value.isVoiceListening
        setListeningState(nextListening)
        if (nextListening) {
            viewModelScope.launch {
                delay(2000)
                if (_uiState.value.isVoiceListening) {
                    val currentText = _uiState.value.text
                    val voiceSample = if (currentText.isEmpty()) {
                        "I have a sharp pain in my lower right abdomen and nausea"
                    } else {
                        " and feeling feverish"
                    }
                    updateInputText(currentText + voiceSample)
                    setListeningState(false)
                }
            }
        }
    }

    fun analyzeSymptoms() {
        val textVal = _uiState.value.text.trim()
        if (textVal.isEmpty()) {
            _uiState.update { it.copy(error = "Please describe your symptoms first.") }
            return
        }

        analysisJob?.cancel()
        loadingStatusJob?.cancel()

        analysisJob = viewModelScope.launch {
            val statusMessages = listOf(
                "Analyzing symptoms...",
                "Checking medical database...",
                "Generating response..."
            )
            var statusIndex = 0
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isAnalyzing = true,
                    error = null,
                    loadingStatusText = statusMessages[0]
                )
            }

            loadingStatusJob = launch {
                while (true) {
                    delay(2000)
                    statusIndex = (statusIndex + 1) % statusMessages.size
                    _uiState.update { it.copy(loadingStatusText = statusMessages[statusIndex]) }
                }
            }

            analyzeSymptomsUseCase(
                text = textVal,
                language = if (_uiState.value.isAutoDetectEnabled) "auto" else _uiState.value.language
            ).collect { resource ->
                when (resource) {
                    is Resource.Loading -> {
                        // Already handled
                    }
                    is Resource.Success -> {
                        loadingStatusJob?.cancel()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isAnalyzing = false,
                                result = resource.data,
                                analysisResult = resource.data
                            )
                        }
                        _effect.send(SymptomEffect.NavigateToResult(resource.data.checkId))
                    }
                    is Resource.Error -> {
                        loadingStatusJob?.cancel()
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isAnalyzing = false,
                                error = resource.message
                            )
                        }
                        _effect.send(SymptomEffect.ShowError(resource.message))
                    }
                }
            }
        }
    }

    fun cancelAnalysis() {
        analysisJob?.cancel()
        loadingStatusJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = false,
                isAnalyzing = false
            )
        }
    }

    fun loadCheckDetails(checkId: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingDetails = true,
                    isLoading = true,
                    error = null
                )
            }
            val entity = symptomCheckDao.getCheckById(checkId)
            if (entity != null) {
                _uiState.update {
                    it.copy(
                        isLoadingDetails = false,
                        isLoading = false,
                        checkDetails = entity.toDomain()
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingDetails = false,
                        isLoading = false,
                        error = "Check details not found locally"
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun localLangDetect(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return "en"

        // Arabic range: \u0600..\u06FF
        if (trimmed.any { it in '\u0600'..'\u06FF' }) return "ar"

        // Devanagari range (Hindi): \u0900..\u097F
        if (trimmed.any { it in '\u0900'..'\u097F' }) return "hi"

        // Telugu range: \u0C00..\u0C7F
        if (trimmed.any { it in '\u0C00'..'\u0C7F' }) return "te"

        // Tokenise and find common stopwords for European languages
        val words = trimmed.lowercase(Locale.ROOT).split(Regex("\\s+")).toSet()

        val esKeywords = setOf("dolor", "cabeza", "tengo", "fiebre", "y", "en", "el", "la", "los", "las", "un", "una", "con", "por", "para")
        val frKeywords = setOf("mal", "tête", "fièvre", "je", "ai", "et", "de", "le", "la", "les", "un", "une", "dans", "pour", "avec")
        val deKeywords = setOf("kopfschmerz", "fieber", "ich", "habe", "und", "der", "die", "das", "ein", "eine", "in", "mit", "fuer", "für", "schmerz")

        val esCount = words.count { it in esKeywords }
        val frCount = words.count { it in frKeywords }
        val deCount = words.count { it in deKeywords }

        return when {
            esCount > frCount && esCount > deCount -> "es"
            frCount > esCount && frCount > deCount -> "fr"
            deCount > esCount && deCount > frCount -> "de"
            else -> "en"
        }
    }
}
