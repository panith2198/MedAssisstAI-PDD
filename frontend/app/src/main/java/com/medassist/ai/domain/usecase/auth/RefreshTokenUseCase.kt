package com.medassist.ai.domain.usecase.auth

import com.medassist.ai.domain.repository.AuthRepository
import javax.inject.Inject

class RefreshTokenUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(token: String): Result<String> {
        return authRepository.refreshToken(token)
    }
}
