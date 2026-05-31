package com.medassist.ai.presentation.auth.register

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.components.*
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch

fun Modifier.shake(trigger: Int): Modifier = composed {
    val translationX = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            val shakeDuration = 40
            val shakeOffset = 16f
            for (i in 0..2) {
                translationX.animateTo(
                    targetValue = -shakeOffset,
                    animationSpec = tween(durationMillis = shakeDuration, easing = LinearEasing)
                )
                translationX.animateTo(
                    targetValue = shakeOffset,
                    animationSpec = tween(durationMillis = shakeDuration, easing = LinearEasing)
                )
            }
            translationX.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = shakeDuration, easing = LinearEasing)
            )
        }
    }

    this.graphicsLayer {
        this.translationX = translationX.value
    }
}

private fun formatMillisToDate(millis: Long): String {
    val formatter = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    return formatter.format(java.util.Date(millis))
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RegisterScreen(
    viewModel: RegisterViewModel,
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }

    val pagerState = rememberPagerState(pageCount = { 2 })

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    val currentStep = uiState.currentStep

    LaunchedEffect(currentStep) {
        if (currentStep != pagerState.currentPage) {
            pagerState.animateScrollToPage(
                page = currentStep,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        }
    }

    val onBackPressed = {
        if (pagerState.currentPage == 1) {
            viewModel.onEvent(RegisterEvent.PreviousStep)
        } else {
            onNavigateToLogin()
        }
    }

    BackHandler(enabled = true) {
        onBackPressed()
    }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is RegisterEffect.NavigateToHome -> onNavigateToHome()
                is RegisterEffect.ShowOtpDialog -> { /* Controlled via uiState.showOtpDialog */ }
                is RegisterEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let {
                            viewModel.onEvent(RegisterEvent.DobChanged(formatMillisToDate(it)))
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm", color = MedPrimary)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = if (isDark) MedSurfaceDark else MedSurface
            )
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (uiState.showOtpDialog) {
        OtpDialog(
            otpValue = uiState.otpCode,
            onOtpChange = { viewModel.onEvent(RegisterEvent.OtpChanged(it)) },
            onConfirm = { viewModel.onEvent(RegisterEvent.VerifyOtp) },
            onDismiss = { viewModel.onEvent(RegisterEvent.DismissOtpDialog) },
            isLoading = uiState.isOtpLoading,
            error = uiState.fieldErrors.otp
        )
    }

    Scaffold(
        topBar = {
            MedAssistTopBar(
                title = "Create Account",
                onBackClick = { onBackPressed() }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = if (isDark) MedBackgroundDark else MedBackground,
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val targetProgress = if (pagerState.currentPage == 0) 0.5f else 1.0f
            val animatedProgress by animateFloatAsState(
                targetValue = targetProgress,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = MedSecondary,
                trackColor = if (isDark) MedOutlineVariantDark else MedOutlineVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Step ${pagerState.currentPage + 1} of 2",
                style = MaterialTheme.typography.labelMedium,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                when (page) {
                    0 -> Step1Personal(
                        uiState = uiState,
                        viewModel = viewModel,
                        passwordVisible = passwordVisible,
                        onPasswordVisibleChange = { passwordVisible = it },
                        confirmPasswordVisible = confirmPasswordVisible,
                        onConfirmPasswordVisibleChange = { confirmPasswordVisible = it }
                    )
                    1 -> Step2HealthProfile(
                        uiState = uiState,
                        viewModel = viewModel,
                        showDatePicker = { showDatePicker = true }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MedPrimaryButton(
                    text = if (pagerState.currentPage == 0) "Next" else "Register",
                    onClick = {
                        if (pagerState.currentPage == 0) {
                            focusManager.clearFocus()
                            viewModel.onEvent(RegisterEvent.NextStep)
                        } else {
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            viewModel.onEvent(RegisterEvent.Register)
                        }
                    },
                    isLoading = uiState.isLoading
                )

                if (pagerState.currentPage == 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Already have an account? ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                        TextButton(onClick = onNavigateToLogin) {
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelLarge,
                                color = MedPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    TextButton(onClick = { onBackPressed() }) {
                        Text(
                            text = "Back to Personal Info",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Step1Personal(
    uiState: RegisterUiState,
    viewModel: RegisterViewModel,
    passwordVisible: Boolean,
    onPasswordVisibleChange: (Boolean) -> Unit,
    confirmPasswordVisible: Boolean,
    onConfirmPasswordVisibleChange: (Boolean) -> Unit
) {
    val isDark = isSystemInDarkTheme()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .shake(uiState.shakeTrigger)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Personal Information",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnBackgroundDark else MedOnBackground
        )

        MedTextField(
            value = uiState.formState.fullName,
            onValueChange = { viewModel.onEvent(RegisterEvent.FullNameChanged(it)) },
            label = "Full Name",
            leadingIcon = Icons.Rounded.Person,
            isError = uiState.fieldErrors.fullName != null,
            errorMessage = uiState.fieldErrors.fullName,
            imeAction = ImeAction.Next
        )

        MedTextField(
            value = uiState.formState.email,
            onValueChange = { viewModel.onEvent(RegisterEvent.EmailChanged(it)) },
            label = "Email Address",
            leadingIcon = Icons.Rounded.Email,
            isError = uiState.fieldErrors.email != null,
            errorMessage = uiState.fieldErrors.email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        )

        val isSecure = uiState.passwordStrength == 4
        val lockScale by animateFloatAsState(
            targetValue = if (isSecure) 1.2f else 1.0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )
        val lockRotation by animateFloatAsState(
            targetValue = if (isSecure) -10f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        )

        MedTextField(
            value = uiState.formState.password,
            onValueChange = { viewModel.onEvent(RegisterEvent.PasswordChanged(it)) },
            label = "Password",
            leading = {
                Icon(
                    imageVector = if (isSecure) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isSecure) UrgencyLow else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant),
                    modifier = Modifier
                        .scale(lockScale)
                        .rotate(lockRotation)
                )
            },
            trailingIcon = {
                IconButton(onClick = { onPasswordVisibleChange(!passwordVisible) }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility"
                    )
                }
            },
            isError = uiState.fieldErrors.password != null,
            errorMessage = uiState.fieldErrors.password,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Next,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
        )

        PasswordStrengthBar(strength = uiState.passwordStrength)

        MedTextField(
            value = uiState.formState.confirmPassword,
            onValueChange = { viewModel.onEvent(RegisterEvent.ConfirmPasswordChanged(it)) },
            label = "Confirm Password",
            leadingIcon = Icons.Rounded.Lock,
            trailingIcon = {
                IconButton(onClick = { onConfirmPasswordVisibleChange(!confirmPasswordVisible) }) {
                    Icon(
                        imageVector = if (confirmPasswordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility"
                    )
                }
            },
            isError = uiState.fieldErrors.confirmPassword != null,
            errorMessage = uiState.fieldErrors.confirmPassword,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
            visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation()
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isDark) MedSurfaceDark else MedSurface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Password Rules",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
                PasswordRuleRow(text = "At least 8 characters", isSatisfied = uiState.isLengthSatisfied)
                PasswordRuleRow(text = "At least 1 uppercase letter", isSatisfied = uiState.isUppercaseSatisfied)
                PasswordRuleRow(text = "At least 1 number", isSatisfied = uiState.isNumberSatisfied)
                PasswordRuleRow(text = "At least 1 special character", isSatisfied = uiState.isSpecialSatisfied)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Step2HealthProfile(
    uiState: RegisterUiState,
    viewModel: RegisterViewModel,
    showDatePicker: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val dobInteractionSource = remember { MutableInteractionSource() }
    val isDobPressed by dobInteractionSource.collectIsPressedAsState()

    LaunchedEffect(isDobPressed) {
        if (isDobPressed) {
            showDatePicker()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .shake(uiState.shakeTrigger)
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Health Profile",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnBackgroundDark else MedOnBackground
        )

        MedTextField(
            value = uiState.formState.phone,
            onValueChange = { viewModel.onEvent(RegisterEvent.PhoneChanged(it)) },
            label = "Phone Number (Optional)",
            leadingIcon = Icons.Rounded.Phone,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done
        )

        MedTextField(
            value = uiState.formState.dob,
            onValueChange = {},
            label = "Date of Birth",
            leadingIcon = Icons.Rounded.CalendarMonth,
            isError = uiState.fieldErrors.dob != null,
            errorMessage = uiState.fieldErrors.dob,
            readOnly = true,
            interactionSource = dobInteractionSource
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Preferred Language",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnBackgroundDark else MedOnBackground
            )
            LanguagePicker(
                selectedLanguageCode = uiState.formState.preferredLang,
                onLanguageSelected = { viewModel.onEvent(RegisterEvent.PreferredLangChanged(it)) },
                variant = LanguagePickerVariant.ChipRow
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Gender",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnBackgroundDark else MedOnBackground
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val genders = listOf("Male", "Female", "Other")
                genders.forEach { gender ->
                    val isSelected = uiState.formState.gender == gender
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.onEvent(RegisterEvent.GenderChanged(gender)) },
                        label = { Text(gender) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MedPrimaryContainer,
                            selectedLabelColor = MedPrimary,
                            containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                            labelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PasswordRuleRow(
    text: String,
    isSatisfied: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val checkScale by animateFloatAsState(
        targetValue = if (isSatisfied) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = null,
                tint = if (isDark) MedOutlineDark else MedOutline,
                modifier = Modifier
                    .size(16.dp)
                    .alpha(if (isSatisfied) 0f else 0.5f)
            )
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Satisfied",
                tint = UrgencyLow,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = checkScale
                        scaleY = checkScale
                    }
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isSatisfied) {
                if (isDark) MedOnBackgroundDark else MedOnBackground
            } else {
                if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
            },
            fontWeight = if (isSatisfied) FontWeight.Medium else FontWeight.Normal
        )
    }
}

@Composable
fun PasswordStrengthBar(
    strength: Int,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val (label, color) = when (strength) {
        1 -> "Weak" to UrgencyEmergency
        2 -> "Fair" to UrgencyHigh
        3 -> "Good" to UrgencyMedium
        4 -> "Strong" to UrgencyLow
        else -> "Very Weak" to (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Password Strength",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = color
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (i in 0 until 4) {
                val isActive = i < strength
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .background(
                            color = if (isActive) color else (if (isDark) MedOutlineDark else MedOutlineVariant),
                            shape = RoundedCornerShape(3.dp)
                        )
                )
            }
        }
    }
}

@Composable
fun OtpTextField(
    otpText: String,
    onOtpTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val focusRequesters = remember { List(6) { FocusRequester() } }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until 6) {
            val char = otpText.getOrNull(i)?.toString() ?: ""

            OutlinedTextField(
                value = char,
                onValueChange = { value ->
                    if (value.length <= 1) {
                        val newOtp = buildString {
                            for (j in 0 until 6) {
                                if (j == i) {
                                    append(value.filter { it.isDigit() })
                                } else {
                                    append(otpText.getOrNull(j) ?: ' ')
                                }
                            }
                        }.trimEnd()

                        val sanitizedOtp = newOtp.replace(" ", "")
                        onOtpTextChange(sanitizedOtp)

                        if (value.isNotEmpty() && i < 5) {
                            focusRequesters[i + 1].requestFocus()
                        }
                    }
                },
                modifier = Modifier
                    .width(44.dp)
                    .height(56.dp)
                    .focusRequester(focusRequesters[i])
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Backspace) {
                            if (char.isEmpty() && i > 0) {
                                val newOtp = buildString {
                                    for (j in 0 until 6) {
                                        if (j == i - 1) {
                                            append("")
                                        } else {
                                            append(otpText.getOrNull(j) ?: ' ')
                                        }
                                    }
                                }.trimEnd().replace(" ", "")
                                onOtpTextChange(newOtp)
                                focusRequesters[i - 1].requestFocus()
                                true
                            } else {
                                false
                            }
                        } else {
                            false
                        }
                    },
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFont
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = if (i == 5) ImeAction.Done else ImeAction.Next
                ),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MedPrimary,
                    unfocusedBorderColor = if (isError) UrgencyEmergency else (if (isDark) MedOutlineDark else MedOutline),
                    errorBorderColor = UrgencyEmergency,
                    focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    focusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                    unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
                )
            )
        }
    }

    LaunchedEffect(Unit) {
        focusRequesters[0].requestFocus()
    }
}

@Composable
fun OtpDialog(
    otpValue: String,
    onOtpChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isLoading: Boolean,
    error: String?
) {
    val isDark = isSystemInDarkTheme()
    AlertDialog(
        onDismissRequest = { if (!isLoading) onDismiss() },
        title = {
            Text(
                text = "Verify Email",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnSurfaceDark else MedOnSurface
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "We have sent a 6-digit verification code to your email. Please enter it below.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                OtpTextField(
                    otpText = otpValue,
                    onOtpTextChange = onOtpChange,
                    isError = error != null
                )

                if (error != null) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Assertive
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = otpValue.length == 6 && !isLoading,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MedPrimary,
                    disabledContainerColor = if (isDark) MedOutlineDark else MedOutline
                )
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = MedOnPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Text("Verify")
                }
            }
        },
        dismissButton = {
            if (!isLoading) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
                }
            }
        },
        containerColor = if (isDark) MedSurfaceDark else MedSurface,
        shape = RoundedCornerShape(24.dp)
    )
}
