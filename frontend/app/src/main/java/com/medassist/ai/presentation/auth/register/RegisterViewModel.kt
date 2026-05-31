package com.medassist.ai.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.domain.model.User
import com.medassist.ai.domain.usecase.auth.RegisterUseCase
import com.medassist.ai.domain.usecase.auth.VerifyEmailUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RegisterFormState(
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val phone: String = "",
    val dob: String = "",
    val gender: String = "Male",
    val preferredLang: String = "en"
)

data class RegisterFieldErrors(
    val fullName: String? = null,
    val email: String? = null,
    val password: String? = null,
    val confirmPassword: String? = null,
    val dob: String? = null,
    val otp: String? = null
)

data class RegisterUiState(
    val formState: RegisterFormState = RegisterFormState(),
    val currentStep: Int = 0,
    val fieldErrors: RegisterFieldErrors = RegisterFieldErrors(),
    val isLoading: Boolean = false,
    val isOtpLoading: Boolean = false,
    val showOtpDialog: Boolean = false,
    val otpCode: String = "",
    val isSuccess: Boolean = false,
    val error: String? = null,
    val shakeTrigger: Int = 0
) {
    val isLengthSatisfied: Boolean get() = formState.password.length >= 8
    val isUppercaseSatisfied: Boolean get() = formState.password.any { it.isUpperCase() }
    val isNumberSatisfied: Boolean get() = formState.password.any { it.isDigit() }
    val isSpecialSatisfied: Boolean get() = formState.password.any { !it.isLetterOrDigit() && !it.isWhitespace() }

    val passwordStrength: Int get() {
        val password = formState.password
        if (password.isEmpty()) return 0
        var strength = 0
        if (isLengthSatisfied) strength++
        if (isUppercaseSatisfied) strength++
        if (isNumberSatisfied) strength++
        if (isSpecialSatisfied) strength++
        return strength
    }
}

sealed interface RegisterEffect {
    data object NavigateToHome : RegisterEffect
    data object ShowOtpDialog : RegisterEffect
    data class ShowSnackbar(val message: String) : RegisterEffect
}

sealed interface RegisterEvent {
    data class FullNameChanged(val name: String) : RegisterEvent
    data class EmailChanged(val email: String) : RegisterEvent
    data class PasswordChanged(val password: String) : RegisterEvent
    data class ConfirmPasswordChanged(val confirmPassword: String) : RegisterEvent
    data class PhoneChanged(val phone: String) : RegisterEvent
    data class DobChanged(val dob: String) : RegisterEvent
    data class GenderChanged(val gender: String) : RegisterEvent
    data class PreferredLangChanged(val lang: String) : RegisterEvent
    data class OtpChanged(val otp: String) : RegisterEvent
    data object NextStep : RegisterEvent
    data object PreviousStep : RegisterEvent
    data object Register : RegisterEvent
    data object VerifyOtp : RegisterEvent
    data object DismissOtpDialog : RegisterEvent
}

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase,
    private val verifyEmailUseCase: VerifyEmailUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _effect = Channel<RegisterEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private val emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\$".toRegex()

    fun onEvent(event: RegisterEvent) {
        when (event) {
            is RegisterEvent.FullNameChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(fullName = event.name),
                        fieldErrors = it.fieldErrors.copy(fullName = null),
                        error = null
                    )
                }
            }
            is RegisterEvent.EmailChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(email = event.email),
                        fieldErrors = it.fieldErrors.copy(email = null),
                        error = null
                    )
                }
            }
            is RegisterEvent.PasswordChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(password = event.password),
                        fieldErrors = it.fieldErrors.copy(password = null),
                        error = null
                    )
                }
            }
            is RegisterEvent.ConfirmPasswordChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(confirmPassword = event.confirmPassword),
                        fieldErrors = it.fieldErrors.copy(confirmPassword = null),
                        error = null
                    )
                }
            }
            is RegisterEvent.PhoneChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(phone = event.phone),
                        error = null
                    )
                }
            }
            is RegisterEvent.DobChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(dob = event.dob),
                        fieldErrors = it.fieldErrors.copy(dob = null),
                        error = null
                    )
                }
            }
            is RegisterEvent.GenderChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(gender = event.gender),
                        error = null
                    )
                }
            }
            is RegisterEvent.PreferredLangChanged -> {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(preferredLang = event.lang),
                        error = null
                    )
                }
            }
            is RegisterEvent.OtpChanged -> {
                _uiState.update {
                    it.copy(
                        otpCode = event.otp,
                        fieldErrors = it.fieldErrors.copy(otp = null)
                    )
                }
            }
            is RegisterEvent.NextStep -> {
                if (validateStep1()) {
                    _uiState.update { it.copy(currentStep = 1) }
                }
            }
            is RegisterEvent.PreviousStep -> {
                _uiState.update { it.copy(currentStep = 0) }
            }
            is RegisterEvent.DismissOtpDialog -> {
                _uiState.update {
                    it.copy(
                        showOtpDialog = false,
                        otpCode = "",
                        fieldErrors = it.fieldErrors.copy(otp = null)
                    )
                }
            }
            is RegisterEvent.Register -> {
                register()
            }
            is RegisterEvent.VerifyOtp -> {
                verifyOtp()
            }
        }
    }

    private fun validateStep1(): Boolean {
        var isValid = true
        val state = _uiState.value
        val form = state.formState

        val nameErr = if (form.fullName.trim().isEmpty()) {
            isValid = false
            "Name cannot be empty"
        } else if (form.fullName.trim().length < 2) {
            isValid = false
            "Name must be at least 2 characters"
        } else null

        val emailErr = if (form.email.trim().isEmpty()) {
            isValid = false
            "Email cannot be empty"
        } else if (!emailRegex.matches(form.email.trim())) {
            isValid = false
            "Invalid email format"
        } else null

        val passErr = if (form.password.isEmpty()) {
            isValid = false
            "Password cannot be empty"
        } else if (state.passwordStrength < 4) {
            isValid = false
            "Password must satisfy all rules below"
        } else null

        val confirmErr = if (form.confirmPassword.isEmpty()) {
            isValid = false
            "Please confirm your password"
        } else if (form.password != form.confirmPassword) {
            isValid = false
            "Passwords do not match"
        } else null

        _uiState.update {
            it.copy(
                fieldErrors = it.fieldErrors.copy(
                    fullName = nameErr,
                    email = emailErr,
                    password = passErr,
                    confirmPassword = confirmErr
                ),
                shakeTrigger = if (!isValid) it.shakeTrigger + 1 else it.shakeTrigger
            )
        }
        return isValid
    }

    private fun register() {
        val state = _uiState.value
        val form = state.formState

        if (form.dob.isEmpty()) {
            _uiState.update {
                it.copy(
                    fieldErrors = it.fieldErrors.copy(dob = "Please select your date of birth"),
                    shakeTrigger = it.shakeTrigger + 1
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                fieldErrors = it.fieldErrors.copy(dob = null),
                isLoading = true,
                error = null
            )
        }

        viewModelScope.launch {
            registerUseCase(
                email = form.email.trim(),
                password = form.password,
                fullName = form.fullName.trim(),
                preferredLang = form.preferredLang,
                phone = form.phone.trim().takeIf { it.isNotEmpty() },
                dateOfBirth = form.dob,
                gender = when (form.gender) {
                    "Male" -> "M"
                    "Female" -> "F"
                    else -> "O"
                }
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        showOtpDialog = true,
                        fieldErrors = it.fieldErrors.copy(otp = null)
                    )
                }
                _effect.send(RegisterEffect.ShowOtpDialog)
            }.onFailure { exception ->
                val errorMsg = exception.message ?: "Registration failed. Please try again."
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = errorMsg
                    )
                }
                _effect.send(RegisterEffect.ShowSnackbar(errorMsg))
            }
        }
    }

    private fun verifyOtp() {
        val state = _uiState.value
        val otpCode = state.otpCode.trim()
        if (otpCode.length < 6) {
            _uiState.update {
                it.copy(fieldErrors = it.fieldErrors.copy(otp = "Please enter 6-digit OTP code"))
            }
            return
        }

        _uiState.update {
            it.copy(isOtpLoading = true, fieldErrors = it.fieldErrors.copy(otp = null))
        }
        viewModelScope.launch {
            verifyEmailUseCase(otpCode)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isOtpLoading = false,
                            showOtpDialog = false,
                            isSuccess = true
                        )
                    }
                    _effect.send(RegisterEffect.NavigateToHome)
                }
                .onFailure { exception ->
                    val errorMsg = exception.message ?: "Incorrect OTP. Please try again."
                    _uiState.update {
                        it.copy(
                            isOtpLoading = false,
                            fieldErrors = it.fieldErrors.copy(otp = errorMsg)
                        )
                    }
                }
        }
    }
}
