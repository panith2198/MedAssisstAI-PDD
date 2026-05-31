package com.medassist.ai.presentation.auth.login

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.medassist.ai.R
import com.medassist.ai.presentation.components.*
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onNavigateToHome: () -> Unit,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    // Animation state for invalid attempts
    val shakeOffset = remember { Animatable(0f) }

    // Shake whenever an error is received (either local validation or backend response)
    LaunchedEffect(uiState.emailError, uiState.passwordError, uiState.error) {
        if (uiState.emailError != null || uiState.passwordError != null || uiState.error != null) {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 300
                    0f at 0
                    -8f at 50
                    8f at 100
                    -8f at 150
                    8f at 200
                    -8f at 250
                    0f at 300
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is LoginEffect.NavigateToHome -> onNavigateToHome()
                is LoginEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (isDark) MedBackgroundDark else MedBackground,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Center stethoscope logo (MedPrimary, 48dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_med_logo),
                    contentDescription = "App Logo",
                    tint = if (isDark) MedPrimaryDark else MedPrimary,
                    modifier = Modifier.size(48.dp)
                )
            }

            Text(
                text = "Welcome Back",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnBackgroundDark else MedOnBackground
            )

            Text(
                text = "Sign in to MedAssist AI",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Form Fields directly on background with 16dp horizontal padding
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = shakeOffset.value.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Email field
                MedTextField(
                    value = uiState.email,
                    onValueChange = { viewModel.onEmailChanged(it) },
                    label = "Email Address",
                    leadingIcon = Icons.Rounded.Email,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    isError = uiState.emailError != null,
                    errorMessage = uiState.emailError
                )

                // Password field with Custom Accessibility Announcement semantics
                MedTextField(
                    value = uiState.password,
                    onValueChange = { viewModel.onPasswordChanged(it) },
                    label = "Password",
                    leadingIcon = Icons.Rounded.Lock,
                    trailingIcon = {
                        val icon = if (uiState.isPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility
                        IconButton(onClick = { viewModel.togglePasswordVisibility() }) {
                            Icon(icon, contentDescription = "Toggle password visibility")
                        }
                    },
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(
                        onDone = { viewModel.login() }
                    ),
                    visualTransformation = if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = uiState.passwordError != null,
                    errorMessage = uiState.passwordError,
                    modifier = Modifier.semantics {
                        contentDescription = "Password, double-tap to edit"
                    }
                )

                // Forgot Password text button
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    TextButton(
                        onClick = { viewModel.forgotPassword() },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MedPrimaryDark else MedPrimary
                        )
                    }
                }

                // Primary CTA (Loading collapses to spinner automatically)
                MedPrimaryButton(
                    text = if (uiState.isLoading) "Signing in" else "Sign In",
                    onClick = { viewModel.login() },
                    isLoading = uiState.isLoading,
                    enabled = uiState.email.isNotEmpty() && uiState.password.isNotEmpty()
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Register Footer
            Row(
                modifier = Modifier.padding(bottom = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Don't have an account? ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
                TextButton(onClick = onNavigateToRegister) {
                    Text(
                        text = "Register",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDark) MedPrimaryDark else MedPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
