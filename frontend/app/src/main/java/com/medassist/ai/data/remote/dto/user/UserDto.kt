package com.medassist.ai.data.remote.dto.user

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class UserDto(
    val id: Int,
    val uuid: String,
    val email: String,
    @SerialName("full_name") val fullName: String,
    val phone: String?,
    @SerialName("date_of_birth") val dateOfBirth: String?,
    val gender: String,
    @SerialName("preferred_lang") val preferredLang: String,
    @SerialName("is_active") val isActive: Boolean,
    @SerialName("is_verified") val isVerified: Boolean,
    val role: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String,
    @SerialName("health_profile") val healthProfile: HealthProfileDto?
)
