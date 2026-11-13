package com.medassist.ai.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.domain.model.Message
import com.medassist.ai.domain.repository.ChatRepository
import com.medassist.ai.domain.usecase.chat.CreateConversationUseCase
import com.medassist.ai.domain.usecase.chat.GetConversationHistoryUseCase
import com.medassist.ai.domain.usecase.chat.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatContext(
    val type: String,
    val referenceId: String
)

data class ChatUiState(
    val conversationId: String? = null,
    val messages: List<Message> = emptyList(),
    val inputText: String = "",
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val context: ChatContext? = null,
    val isLoading: Boolean = false,
    val isSending: Boolean = false,
    val error: String? = null,
    val isVoiceActive: Boolean = false
)

sealed interface ChatEvent {
    data class InputChanged(val text: String) : ChatEvent
    object SendMessage : ChatEvent
    object VoiceInput : ChatEvent
    object ToggleVoice : ChatEvent
    object ClearContext : ChatEvent
    data class MoreOptions(val option: String) : ChatEvent
    object LoadOlderMessages : ChatEvent
}

sealed interface ChatEffect {
    object ScrollToBottom : ChatEffect
    data class ShowSnackbar(val message: String) : ChatEffect
    object ShowContextDetail : ChatEffect
}

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val chatRepository: ChatRepository,
    private val sendMessageUseCase: SendMessageUseCase,
    private val getConversationHistoryUseCase: GetConversationHistoryUseCase,
    private val createConversationUseCase: CreateConversationUseCase,
    private val userPreferences: UserPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private val _effects = Channel<ChatEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var allMessages: List<Message> = emptyList()
    private var visibleCount = 50
    private var currentContextType: String = "general"
    private var currentReferenceId: String? = null

    fun initializeConversation(
        conversationId: String?,
        contextType: String = "general",
        referenceId: String? = null
    ) {
        currentContextType = contextType
        currentReferenceId = referenceId

        val initialContext = if (referenceId != null) {
            ChatContext(type = contextType, referenceId = referenceId)
        } else null

        if (conversationId == "new" || conversationId.isNullOrEmpty()) {
            _uiState.update {
                it.copy(
                    conversationId = "new",
                    messages = emptyList(),
                    context = initialContext,
                    isLoading = false,
                    error = null
                )
            }
            allMessages = emptyList()
            visibleCount = 50
        } else if (conversationId != _uiState.value.conversationId) {
            _uiState.update {
                it.copy(
                    conversationId = conversationId,
                    context = initialContext
                )
            }
            loadMessages(conversationId)
        }
    }

    fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.InputChanged -> {
                _uiState.update { it.copy(inputText = event.text) }
            }
            is ChatEvent.SendMessage -> {
                sendUserMessage()
            }
            is ChatEvent.VoiceInput -> {
                _uiState.update {
                    it.copy(
                        inputText = "Can you explain this result in simple terms?",
                        isVoiceActive = false
                    )
                }
            }
            is ChatEvent.ToggleVoice -> {
                val nextVoice = !_uiState.value.isVoiceActive
                _uiState.update { it.copy(isVoiceActive = nextVoice) }
                if (nextVoice) {
                    _effects.trySend(ChatEffect.ShowSnackbar("Voice listening activated..."))
                    viewModelScope.launch {
                        delay(1500)
                        if (_uiState.value.isVoiceActive) {
                            onEvent(ChatEvent.VoiceInput)
                            _effects.trySend(ChatEffect.ShowSnackbar("Voice transcription ready."))
                        }
                    }
                } else {
                    _effects.trySend(ChatEffect.ShowSnackbar("Voice listening deactivated."))
                }
            }
            is ChatEvent.ClearContext -> {
                _uiState.update { it.copy(context = null) }
                _effects.trySend(ChatEffect.ShowSnackbar("Linked medical reference context cleared."))
            }
            is ChatEvent.MoreOptions -> {
                val currentConvId = _uiState.value.conversationId
                when (event.option) {
                    "Clear History" -> {
                        if (currentConvId.isNullOrEmpty() || currentConvId == "new") {
                            allMessages = emptyList()
                            _uiState.update { it.copy(messages = emptyList()) }
                            _effects.trySend(ChatEffect.ShowSnackbar("History cleared."))
                        } else {
                            viewModelScope.launch {
                                chatRepository.clearConversationMessages(currentConvId)
                                    .onSuccess {
                                        allMessages = emptyList()
                                        _uiState.update { it.copy(messages = emptyList()) }
                                        _effects.trySend(ChatEffect.ShowSnackbar("History cleared across your devices."))
                                    }
                                    .onFailure { error ->
                                        _effects.trySend(
                                            ChatEffect.ShowSnackbar("Failed to clear history: ${error.localizedMessage}")
                                        )
                                    }
                            }
                        }
                    }
                    "Delete Conversation" -> {
                        if (currentConvId.isNullOrEmpty() || currentConvId == "new") {
                            allMessages = emptyList()
                            _uiState.update { it.copy(messages = emptyList(), conversationId = null) }
                            _effects.trySend(ChatEffect.ShowSnackbar("Conversation discarded."))
                        } else {
                            viewModelScope.launch {
                                chatRepository.deleteConversation(currentConvId)
                                    .onSuccess {
                                        allMessages = emptyList()
                                        _uiState.update { it.copy(messages = emptyList(), conversationId = null) }
                                        _effects.trySend(ChatEffect.ShowSnackbar("Conversation deleted across your devices."))
                                    }
                                    .onFailure { error ->
                                        _effects.trySend(
                                            ChatEffect.ShowSnackbar("Failed to delete conversation: ${error.localizedMessage}")
                                        )
                                    }
                            }
                        }
                    }
                }
            }
            is ChatEvent.LoadOlderMessages -> {
                if (visibleCount < allMessages.size) {
                    visibleCount += 50
                    _uiState.update { it.copy(messages = allMessages.takeLast(visibleCount)) }
                    _effects.trySend(ChatEffect.ShowSnackbar("Loaded older messages."))
                }
            }
        }
    }

    private fun loadMessages(conversationId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = getConversationHistoryUseCase(conversationId)
            result.fold(
                onSuccess = { messagesList ->
                    allMessages = messagesList
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            messages = allMessages.takeLast(visibleCount)
                        )
                    }
                    _effects.send(ChatEffect.ScrollToBottom)
                },
                onFailure = { throwable ->
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            error = throwable.localizedMessage ?: "Failed to load messages."
                        )
                    }
                    _effects.send(ChatEffect.ShowSnackbar("Failed to load history: ${throwable.localizedMessage}"))
                }
            )
        }
    }

    private fun sendUserMessage() {
        val input = _uiState.value.inputText.trim()
        if (input.isEmpty()) return

        viewModelScope.launch {
            val language = userPreferences.selectedLanguage.first()
            val userMsg = Message(
                messageId = java.util.UUID.randomUUID().toString(),
                role = "user",
                content = input,
                language = language,
                createdAt = System.currentTimeMillis()
            )

            allMessages = allMessages + userMsg
            _uiState.update { state ->
                state.copy(
                    messages = allMessages.takeLast(visibleCount),
                    inputText = "",
                    isSending = true,
                    error = null
                )
            }
            _effects.send(ChatEffect.ScrollToBottom)

            val currentConvId = _uiState.value.conversationId
            if (currentConvId == "new" || currentConvId.isNullOrEmpty()) {
                val title = when (currentContextType.lowercase()) {
                    "symptom" -> "Symptom Diagnosis Q&A"
                    "lab" -> "Lab Report Analysis Q&A"
                    else -> "General Chat"
                }
                val creationResult = createConversationUseCase(currentContextType, currentReferenceId, title)
                creationResult.fold(
                    onSuccess = { newId ->
                        _uiState.update { it.copy(conversationId = newId) }
                        sendMessageStream(newId, userMsg.content, language)
                    },
                    onFailure = { throwable ->
                        _uiState.update { it.copy(isSending = false) }
                        _effects.send(ChatEffect.ShowSnackbar("Failed to create conversation: ${throwable.localizedMessage}"))
                    }
                )
            } else {
                sendMessageStream(currentConvId, userMsg.content, language)
            }
        }
    }

    private fun sendMessageStream(convId: String, content: String, language: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStreaming = true, streamingText = "") }
            var accumulatedText = ""
            try {
                sendMessageUseCase.sendStream(convId, content, language).collect { token ->
                    accumulatedText += token
                    _uiState.update { it.copy(streamingText = accumulatedText) }
                    _effects.send(ChatEffect.ScrollToBottom)
                }

                // Fetch the complete message history (including the final fully formatted message) from the backend database
                loadMessages(convId)
                
                _uiState.update { state ->
                    state.copy(
                        isSending = false,
                        isStreaming = false,
                        streamingText = ""
                    )
                }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        isSending = false,
                        isStreaming = false,
                        streamingText = "",
                        error = e.localizedMessage
                    )
                }
                _effects.send(ChatEffect.ShowSnackbar("Failed to receive stream: ${e.localizedMessage}"))
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }
}
