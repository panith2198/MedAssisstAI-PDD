package com.medassist.ai.domain.repository

import com.medassist.ai.domain.model.Conversation
import com.medassist.ai.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    suspend fun createConversation(
        contextType: String,
        referenceId: String?,
        title: String?
    ): Result<String>

    suspend fun sendMessage(
        conversationId: String,
        content: String,
        language: String
    ): Result<Message>

    fun sendMessageStream(
        conversationId: String,
        content: String,
        language: String
    ): Flow<String>

    suspend fun getMessages(conversationId: String): Result<List<Message>>
    
    suspend fun getConversations(page: Int, pageSize: Int): Result<List<Conversation>>

    suspend fun deleteConversation(conversationId: String): Result<Unit>

    suspend fun clearConversationMessages(conversationId: String): Result<Unit>

    fun getConversationsFlow(): kotlinx.coroutines.flow.Flow<List<Conversation>>

    suspend fun restoreConversation(conversation: Conversation): Result<Unit>
}

