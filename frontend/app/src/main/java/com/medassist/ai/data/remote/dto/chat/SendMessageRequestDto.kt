package com.medassist.ai.data.remote.dto.chat

import kotlinx.serialization.Serializable

@Serializable
data class SendMessageRequestDto(
    val content: String,
    val language: String? = "en"
)
