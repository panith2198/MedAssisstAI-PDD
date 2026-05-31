package com.medassist.ai.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val error: String? = null,
    val isSuccess: Boolean = false
)

sealed interface LoginEffect {
    data object NavigateToHome : LoginEffect
    data class ShowSnackbar(val message: String) : LoginEffect
}

sealed interface LoginEvent {
    data class EmailChanged(val email: String) : LoginEvent
    data class PasswordChanged(val password: String) : LoginEvent
    data object TogglePasswordVisibility : LoginEvent
    data object Login : LoginEvent
    data object ForgotPassword : LoginEvent
    data object NavigateToRegister : LoginEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _effect = Channel<LoginEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    fun onEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.EmailChanged -> onEmailChanged(event.email)
            is LoginEvent.PasswordChanged -> onPasswordChanged(event.password)
            is LoginEvent.TogglePasswordVisibility -> togglePasswordVisibility()
            is LoginEvent.Login -> login()
            is LoginEvent.ForgotPassword -> forgotPassword()
            is LoginEvent.NavigateToRegister -> { /* Handled in UI navigation */ }
        }
    }

    fun onEmailChanged(email: String) {
        _uiState.value = _uiState.value.copy(
            email = email,
            emailError = null,
            error = null
        )
    }

    fun onPasswordChanged(password: String) {
        _uiState.value = _uiState.value.copy(
            password = password,
            passwordError = null,
            error = null
        )
    }

    fun togglePasswordVisibility() {
        _uiState.value = _uiState.value.copy(
            isPasswordVisible = !_uiState.value.isPasswordVisible
        )
    }

    fun forgotPassword() {
        val email = _uiState.value.email.trim()
        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = _uiState.value.copy(emailError = "Please enter a valid email address to reset password")
            return
        }
        // Proceed with reset flow (mocked or delegated)
        viewModelScope.launch {
            _effect.send(LoginEffect.ShowSnackbar("Password reset link sent to $email"))
        }
    }

    fun login() {
        val email = _uiState.value.email.trim()
        val password = _uiState.value.password

        val isEmailValid = android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
        val isPasswordValid = password.isNotEmpty()

        if (!isEmailValid || !isPasswordValid) {
            _uiState.value = _uiState.value.copy(
                emailError = if (!isEmailValid) "Please enter a valid email address" else null,
                passwordError = if (!isPasswordValid) "Password cannot be empty" else null
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            emailError = null,
            passwordError = null,
            error = null
        )

        viewModelScope.launch {
            loginUseCase(email, password)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        isSuccess = true
                    )
                    _effect.send(LoginEffect.NavigateToHome)
                }
                .onFailure { exception ->
                    val errorMsg = when (exception) {
                        is HttpException -> {
                            when (exception.code()) {
                                401 -> "Invalid email or password"
                                429 -> {
                                    val retryAfter = exception.response()?.headers()?.get("Retry-After")
                                    if (retryAfter != null) {
                                        "Too many attempts. Please wait $retryAfter seconds."
                                    } else {
                                        "Too many attempts. Please wait 60 seconds."
                                    }
                                }
                                else -> exception.message() ?: "Authentication failed."
                            }
                        }
                        is IOException -> "Check your internet connection."
                        else -> exception.message ?: "Authentication failed."
                    }
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = errorMsg
                    )
                    _effect.send(LoginEffect.ShowSnackbar(errorMsg))
                }
        }
    }
}
