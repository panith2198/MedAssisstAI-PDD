package com.medassist.ai.domain.usecase.chat

import com.medassist.ai.domain.repository.ChatRepository
import javax.inject.Inject

class CreateConversationUseCase @Inject constructor(
    private val chatRepository: ChatRepository
) {
    suspend operator fun invoke(
        contextType: String,
        referenceId: String?,
        title: String?
    ): Result<String> {
        return chatRepository.createConversation(contextType, referenceId, title)
    }
}
