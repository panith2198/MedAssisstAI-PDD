package com.medassist.ai.domain.usecase.auth

import com.medassist.ai.domain.model.User
import com.medassist.ai.domain.repository.AuthRepository
import javax.inject.Inject

class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String,
        fullName: String,
        preferredLang: String,
        phone: String?,
        dateOfBirth: String?,
        gender: String
    ): Result<User> {
        return authRepository.register(
            email = email,
            password = password,
            fullName = fullName,
            preferredLang = preferredLang,
            phone = phone,
            dateOfBirth = dateOfBirth,
            gender = gender
        )
    }
}
