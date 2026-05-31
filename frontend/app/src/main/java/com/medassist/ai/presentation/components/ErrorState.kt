package com.medassist.ai.presentation.components

import androidx.annotation.RawRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieConstants
import com.medassist.ai.R
import com.medassist.ai.presentation.theme.*

enum class ErrorType {
    NetworkError,
    ServerError,
    EmptyState
}

@Composable
fun ErrorState(
    message: String,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
    type: ErrorType = ErrorType.ServerError,
    title: String? = null,
    actionLabel: String = "Try Again",
    emptyFeature: String? = null
) {
    val isDark = isSystemInDarkTheme()
    
    val finalTitle = title ?: when (type) {
        ErrorType.NetworkError -> "Connection Failed"
        ErrorType.ServerError -> "Something went wrong"
        ErrorType.EmptyState -> when (emptyFeature?.lowercase()) {
            "symptoms" -> "No Symptoms Recorded"
            "lab" -> "No Lab Reports"
            "chat" -> "No Active Chats"
            "history" -> "No Logs Found"
            else -> "No Data Found"
        }
    }

    val lottieResId = when (type) {
        ErrorType.NetworkError -> R.raw.error_network
        ErrorType.ServerError -> R.raw.error_server
        ErrorType.EmptyState -> when (emptyFeature?.lowercase()) {
            "symptoms" -> R.raw.empty_symptoms
            "lab" -> R.raw.empty_lab
            "chat" -> R.raw.empty_chat
            "history" -> R.raw.empty_history
            else -> R.raw.empty_history
        }
    }

    val fallbackIcon = when (type) {
        ErrorType.NetworkError -> Icons.Rounded.WifiOff
        ErrorType.ServerError -> Icons.Rounded.CloudOff
        ErrorType.EmptyState -> when (emptyFeature?.lowercase()) {
            "symptoms" -> MedIcons.Symptoms
            "lab" -> MedIcons.LabReport
            "chat" -> MedIcons.Chat
            "history" -> MedIcons.History
            else -> MedIcons.History
        }
    }

    val scale = if (type == ErrorType.EmptyState) {
        val infiniteTransition = rememberInfiniteTransition(label = "floating")
        val animScale by infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.02f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "floatingScale"
        )
        animScale
    } else {
        1.0f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (type == ErrorType.EmptyState) {
            ThemedEmptyStateIllustration(
                feature = emptyFeature ?: "history",
                modifier = Modifier
                    .size(160.dp)
                    .scale(scale)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .background(
                        color = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedLottie(
                    resId = lottieResId,
                    fallbackIcon = fallbackIcon,
                    modifier = Modifier
                        .size(96.dp)
                        .scale(scale),
                    iterations = 1
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = finalTitle,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnBackgroundDark else MedOnBackground,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            }
        )
        
        if (onRetry != null) {
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedButton(
                onClick = onRetry,
                border = BorderStroke(1.dp, MedPrimary),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MedPrimary
                ),
                modifier = Modifier.semantics {
                    contentDescription = "Retry loading ${emptyFeature ?: "data"}"
                }
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
fun ThemedEmptyStateIllustration(
    feature: String,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val infiniteTransition = rememberInfiniteTransition(label = "emptyIllustration")

    // Breathing pulse scale
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Floating translation Y
    val floatTranslationY by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )

    // Sparkle alpha pulsing
    val sparkleAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle"
    )

    val primaryColor = if (isDark) MedPrimaryDark else MedPrimary
    val secondaryColor = if (isDark) MedSecondaryDark else MedSecondary

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Glowing background rings
        Box(
            modifier = Modifier
                .size(140.dp)
                .scale(pulseScale)
                .background(
                    color = primaryColor.copy(alpha = 0.05f),
                    shape = CircleShape
                )
        )
        Box(
            modifier = Modifier
                .size(105.dp)
                .scale(pulseScale * 0.9f)
                .background(
                    color = secondaryColor.copy(alpha = 0.07f),
                    shape = CircleShape
                )
        )

        // Floating icon container
        Box(
            modifier = Modifier
                .offset(y = floatTranslationY.dp)
                .size(80.dp),
            contentAlignment = Alignment.Center
        ) {
            when (feature.lowercase()) {
                "symptoms" -> {
                    Icon(
                        imageVector = MedIcons.Symptoms,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier
                            .size(56.dp)
                            .scale(pulseScale)
                    )
                }
                "lab" -> {
                    Icon(
                        imageVector = MedIcons.LabReport,
                        contentDescription = null,
                        tint = secondaryColor,
                        modifier = Modifier.size(56.dp)
                    )
                    Icon(
                        imageVector = MedIcons.AISparkle,
                        contentDescription = null,
                        tint = primaryColor.copy(alpha = sparkleAlpha),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.TopEnd)
                            .offset(x = (-4).dp, y = 4.dp)
                    )
                }
                "chat" -> {
                    Icon(
                        imageVector = MedIcons.Chat,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier
                            .size(56.dp)
                            .rotate(-5f)
                    )
                    Icon(
                        imageVector = MedIcons.AISparkle,
                        contentDescription = null,
                        tint = secondaryColor.copy(alpha = sparkleAlpha),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.TopStart)
                            .offset(x = 6.dp, y = (-2).dp)
                    )
                }
                else -> {
                    Icon(
                        imageVector = MedIcons.History,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }
    }
}
