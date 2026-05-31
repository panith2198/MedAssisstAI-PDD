package com.medassist.ai.presentation.symptom

import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicNone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.medassist.ai.R
import com.medassist.ai.presentation.components.LanguageOption
import com.medassist.ai.presentation.components.LoadingOverlay
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedDisclaimer
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.MedPrimaryButton
import com.medassist.ai.presentation.components.MedTextField
import com.medassist.ai.presentation.theme.*
import java.util.Locale

@Composable
fun SymptomInputScreen(
    viewModel: SymptomViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToResult: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.effect) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SymptomEffect.NavigateToResult -> {
                    onNavigateToResult(effect.checkId)
                }
                is SymptomEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is SymptomEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    // ActivityResultLauncher for Speech-to-Text
    val speechRecognizerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (spokenText != null) {
                val currentText = uiState.inputText
                val updatedText = if (currentText.isEmpty()) spokenText else "$currentText $spokenText"
                viewModel.updateInputText(updatedText)
            }
        }
        viewModel.setListeningState(false)
    }

    Scaffold(
        topBar = {
            MedAssistTopBar(
                title = "Symptom Checker",
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            VoiceInputFAB(
                isListening = uiState.isListening,
                selectedLanguage = uiState.selectedLanguage,
                onListeningChanged = { listening ->
                    if (listening) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, uiState.selectedLanguage)
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Describe your symptoms...")
                        }
                        try {
                            viewModel.setListeningState(true)
                            speechRecognizerLauncher.launch(intent)
                        } catch (e: Exception) {
                            viewModel.setListeningState(false)
                        }
                    } else {
                        viewModel.setListeningState(false)
                    }
                }
            )
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Section 1 — Language Selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Response Language",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) MedOnBackgroundDark else MedOnBackground
                    )
                    SymptomLanguagePicker(
                        selectedLanguageCode = uiState.selectedLanguage,
                        detectedLanguage = uiState.detectedLanguage,
                        isDetectingLanguage = uiState.isDetectingLanguage,
                        isAutoDetectEnabled = uiState.isAutoDetectEnabled,
                        onLanguageSelected = { lang -> viewModel.selectManualLanguage(lang) },
                        onAutoDetectSelected = { viewModel.selectAutoDetect() }
                    )
                }

                // Section 2 — Symptom Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Describe your symptoms",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                    Text(
                        text = "Be specific: location, duration, severity",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                    )
                    
                    MedTextField(
                        value = uiState.inputText,
                        onValueChange = { viewModel.updateInputText(it) },
                        label = "Symptom Description",
                        singleLine = false,
                        minLines = 5,
                        maxLines = 10,
                        placeholder = "e.g. Headache on left side for 2 days...",
                        imeAction = ImeAction.Done,
                        modifier = Modifier.fillMaxWidth(),
                        isError = uiState.error != null,
                        errorMessage = uiState.error
                    )

                    // Character Counter: shown at 200+ characters, turns UrgencyHigh at 400+ characters
                    if (uiState.inputText.length >= 200) {
                        val counterColor = if (uiState.inputText.length >= 400) {
                            if (isDark) UrgencyHighDark else UrgencyHigh
                        } else {
                            if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        }
                        Text(
                            text = "${uiState.inputText.length} characters",
                            style = MaterialTheme.typography.labelSmall,
                            color = counterColor,
                            modifier = Modifier
                                .align(Alignment.End)
                                .padding(top = 2.dp)
                        )
                    }
                }

                // Section 3 — Health Context Toggle
                MedCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Include my health profile",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Uses your allergies and conditions for better analysis",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = uiState.includeHealthProfile,
                            onCheckedChange = { viewModel.toggleIncludeHealthProfile() },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = if (isDark) MedOnSurfaceVariantDark else MedOutline,
                                uncheckedTrackColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // CTA Button (Disabled until text.length >= 10)
                val isButtonEnabled = uiState.inputText.length >= 10
                MedPrimaryButton(
                    text = "Analyze Symptoms",
                    onClick = {
                        viewModel.analyzeSymptoms()
                    },
                    enabled = isButtonEnabled,
                    isLoading = uiState.isAnalyzing,
                    leadingIcon = MedIcons.Analyze,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Disclaimer
                MedDisclaimer()
                
                Spacer(modifier = Modifier.height(60.dp)) // Extra padding to not get overlapped by floating FAB
            }

            LoadingOverlay(
                isLoading = uiState.isAnalyzing,
                progressText = "Analyzing symptoms...",
                subText = "Running AI risk analysis on clinical database...",
                lottieResId = R.raw.ai_thinking,
                fallbackIcon = MedIcons.AISparkle
            )
        }
    }
}

@Composable
fun SymptomLanguagePicker(
    selectedLanguageCode: String,
    detectedLanguage: String?,
    isDetectingLanguage: Boolean,
    isAutoDetectEnabled: Boolean,
    onLanguageSelected: (String) -> Unit,
    onAutoDetectSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Auto-detect chip
        val isAutoSelected = isAutoDetectEnabled
        val autoDetectBg = if (isAutoSelected) MaterialTheme.colorScheme.primaryContainer else (if (isDark) MedSurfaceVariantDark else MedSurfaceVariant)
        val autoDetectBorder = if (isAutoSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
        val autoDetectText = when {
            isDetectingLanguage -> "Detecting..."
            detectedLanguage != null -> "Auto-detected: ${detectedLanguage.uppercase()}"
            else -> "Auto-detect"
        }
        val autoDetectColor = if (isAutoSelected) MaterialTheme.colorScheme.primary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)

        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onAutoDetectSelected()
            },
            shape = RoundedCornerShape(100.dp),
            color = autoDetectBg,
            border = autoDetectBorder
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                if (isDetectingLanguage) {
                    CircularProgressIndicator(
                        color = autoDetectColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = autoDetectColor,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(16.dp)
                    )
                }
                Text(
                    text = autoDetectText,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = autoDetectColor
                )
            }
        }

        // 7 Languages: EN, HI, TE, AR, ES, FR, DE
        val languages = listOf(
            LanguageOption("en", "English", "English", "🇺🇸"),
            LanguageOption("hi", "Hindi", "हिन्दी", "🇮🇳"),
            LanguageOption("te", "Telugu", "తెలుగు", "🇮🇳"),
            LanguageOption("ar", "Arabic", "العربية", "🇸🇦"),
            LanguageOption("es", "Spanish", "Español", "🇪🇸"),
            LanguageOption("fr", "French", "Français", "🇫🇷"),
            LanguageOption("de", "German", "Deutsch", "🇩🇪")
        )

        languages.forEach { option ->
            val isManualSelected = !isAutoDetectEnabled && option.code.equals(selectedLanguageCode, ignoreCase = true)
            val isAutoHighlighted = isAutoDetectEnabled && option.code.equals(detectedLanguage, ignoreCase = true)
            val isSelected = isManualSelected || isAutoHighlighted

            val chipBg = if (isSelected) MaterialTheme.colorScheme.primaryContainer else (if (isDark) MedSurfaceVariantDark else MedSurfaceVariant)
            val chipBorder = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
            val chipColor = if (isSelected) MaterialTheme.colorScheme.primary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)

            val labelText = if (isAutoHighlighted) {
                "${option.code.uppercase()} (Auto-detected)"
            } else {
                option.code.uppercase()
            }

            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLanguageSelected(option.code)
                },
                shape = RoundedCornerShape(100.dp),
                color = chipBg,
                border = chipBorder
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = option.flagEmoji,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = chipColor
                    )
                }
            }
        }
    }
}

@Composable
fun VoiceInputFAB(
    isListening: Boolean,
    selectedLanguage: String,
    onListeningChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulsing")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                        alpha = pulseAlpha
                    }
                    .background(Color.Red.copy(alpha = 0.4f), CircleShape)
            )
        }

        Surface(
            onClick = { onListeningChanged(!isListening) },
            shape = CircleShape,
            color = if (isListening) Color.White else MedSecondary,
            modifier = Modifier
                .size(if (isListening) 48.dp else BoxSizeObserver) // collapses to 48dp circle when listening
                .shadow(4.dp, CircleShape)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(
                    horizontal = if (isListening) 0.dp else 16.dp,
                    vertical = 12.dp
                )
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.MicNone else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Listening..." else "Voice Input",
                    tint = if (isListening) Color.Red else Color.White,
                    modifier = Modifier.size(24.dp)
                )
                if (!isListening) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Voice Input",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

private val BoxSizeObserver = androidx.compose.ui.unit.Dp.Unspecified
