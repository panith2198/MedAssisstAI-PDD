package com.medassist.ai.domain.model

data class User(
    val id: Int,
    val uuid: String,
    val email: String,
    val fullName: String,
    val phone: String?,
    val dateOfBirth: String?,
    val gender: String,
    val preferredLang: String,
    val isActive: Boolean,
    val isVerified: Boolean,
    val role: String,
    val healthProfile: HealthProfile?
)
