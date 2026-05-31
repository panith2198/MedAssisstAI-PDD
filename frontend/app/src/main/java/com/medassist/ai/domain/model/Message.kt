package com.medassist.ai.domain.model

data class Message(
    val messageId: String,
    val role: String, // "user", "assistant", "system"
    val content: String,
    val language: String,
    val createdAt: Long,
    val sources: List<MessageSource> = emptyList()
)

data class MessageSource(
    val title: String,
    val chunkId: String
)
