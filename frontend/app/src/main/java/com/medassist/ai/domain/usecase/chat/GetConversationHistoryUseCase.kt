package com.medassist.ai.domain.usecase.chat

import com.medassist.ai.domain.model.Message
import com.medassist.ai.domain.repository.ChatRepository
import javax.inject.Inject

class GetConversationHistoryUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(conversationId: String): Result<List<Message>> {
        return chatRepository.getMessages(conversationId)
    }
}
