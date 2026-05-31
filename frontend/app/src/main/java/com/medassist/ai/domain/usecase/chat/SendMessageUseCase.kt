package com.medassist.ai.domain.usecase.chat

import com.medassist.ai.domain.model.Message
import com.medassist.ai.domain.repository.ChatRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend fun sendSync(conversationId: String, content: String, language: String): Result<Message> {
        return chatRepository.sendMessage(conversationId, content, language)
    }

    fun sendStream(conversationId: String, content: String, language: String): Flow<String> {
        return chatRepository.sendMessageStream(conversationId, content, language)
    }
}
