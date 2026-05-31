package com.medassist.ai.presentation.components

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.*

@Composable
fun LoadingOverlay(
    isLoading: Boolean,
    progressText: String,
    subText: String? = null,
    @RawRes lottieResId: Int,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier
) {
    // Intercept hardware back button press to prevent cancellation of the loading process
    BackHandler(enabled = isLoading) {
        // Intercepted and consumed
    }

    AnimatedVisibility(
        visible = isLoading,
        enter = fadeIn(animationSpec = tween(durationMillis = 200)),
        exit = fadeOut(animationSpec = tween(durationMillis = 150))
    ) {
        val isDark = isSystemInDarkTheme()
        val scrimColor = if (isDark) Color.Black.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.15f)

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Block interaction with elements underneath the overlay
                )
                .semantics {
                    contentDescription = "Loading overlay. $progressText"
                },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) MedSurfaceDark else MedSurface,
                tonalElevation = 4.dp,
                shadowElevation = 12.dp // Emulates premium ShadowLarge for floating modals
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .semantics { isTraversalGroup = true },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    AnimatedLottie(
                        resId = lottieResId,
                        fallbackIcon = fallbackIcon,
                        modifier = Modifier.size(64.dp),
                        speed = 0.8f
                    )
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                        textAlign = TextAlign.Center
                    )
                    if (subText != null) {
                        Text(
                            text = subText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
