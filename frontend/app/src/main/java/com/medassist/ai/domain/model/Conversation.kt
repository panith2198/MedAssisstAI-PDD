package com.medassist.ai.domain.model

data class Conversation(
    val conversationId: String,
    val contextType: String, // "general", "symptom", "lab"
    val referenceId: String?,
    val title: String?,
    val messageCount: Int,
    val isArchived: Boolean,
    val createdAt: String,
    val updatedAt: String
)
