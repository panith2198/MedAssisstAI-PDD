package com.medassist.ai.domain.usecase.auth

import com.medassist.ai.domain.repository.AuthRepository
import javax.inject.Inject

class VerifyEmailUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(otpToken: String): Result<Unit> {
        return authRepository.verifyEmail(otpToken)
    }
}
