package com.medassist.ai.data.remote.dto.chat

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class MessageDto(
    @SerialName("message_id") val messageId: String,
    val role: String,
    val content: String,
    val language: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ChatMessageSourceDto(
    val title: String,
    @SerialName("chunk_id") val chunkId: String
)

@Serializable
data class ChatMessageResponseV2Dto(
    @SerialName("message_id") val messageId: String,
    val role: String,
    val content: String,
    val sources: List<ChatMessageSourceDto> = emptyList()
)

@Serializable
data class ConversationMessageHistoryResponseDto(
    val messages: List<MessageDto>,
    val total: Int
)
