package com.medassist.ai.data.remote.dto.auth

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class TokenRefreshRequestDto(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class TokenRefreshResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("expires_in") val expiresIn: Int
)

typealias TokenRefreshDto = TokenRefreshRequestDto
