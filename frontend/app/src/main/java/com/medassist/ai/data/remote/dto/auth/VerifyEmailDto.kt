package com.medassist.ai.data.remote.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class VerifyEmailRequestDto(
    val token: String
)

@Serializable
data class ForgotPasswordRequestDto(
    val email: String
)

@Serializable
data class MessageResponseDto(
    val message: String
)

typealias VerifyEmailDto = VerifyEmailRequestDto
typealias ForgotPasswordDto = ForgotPasswordRequestDto
