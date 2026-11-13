package com.medassist.ai.data.remote.dto.chat

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class ConversationCreateRequestDto(
    @SerialName("context_type") val contextType: String,
    @SerialName("reference_id") val referenceId: String? = null,
    val title: String? = null
)

@Serializable
data class ConversationCreateResponseDto(
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("created_at") val createdAt: String
)

@Serializable
data class ConversationListItemDto(
    @SerialName("conversation_id") val conversationId: String,
    val title: String?,
    @SerialName("context_type") val contextType: String,
    @SerialName("reference_id") val referenceId: Int?,
    @SerialName("message_count") val messageCount: Int,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class ConversationListResponseDto(
    val conversations: List<ConversationListItemDto>
)

@Serializable
data class ConversationDto(
    val id: Int,
    val uuid: String,
    @SerialName("user_id") val userId: Int,
    val title: String?,
    @SerialName("context_type") val contextType: String,
    @SerialName("reference_id") val referenceId: Int?,
    @SerialName("message_count") val messageCount: Int,
    @SerialName("is_archived") val isArchived: Boolean,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)
