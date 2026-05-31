package com.medassist.ai.data.remote.dto.auth

import kotlinx.serialization.Serializable

@Serializable
data class ResetPasswordDto(
    val email: String,
    val otpToken: String,
    val newPassword: String
)
