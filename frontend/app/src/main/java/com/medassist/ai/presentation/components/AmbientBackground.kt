package com.medassist.ai.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.medassist.ai.presentation.theme.*

@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val infiniteTransition = rememberInfiniteTransition(label = "ambient")
    
    // Slow organic floating positions
    val blob1X by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 600f,
        animationSpec = infiniteRepeatable(
            animation = tween(15000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob1X"
    )
    val blob1Y by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 400f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob1Y"
    )

    val blob2X by infiniteTransition.animateFloat(
        initialValue = 800f,
        targetValue = 200f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob2X"
    )
    val blob2Y by infiniteTransition.animateFloat(
        initialValue = 800f,
        targetValue = 300f,
        animationSpec = infiniteRepeatable(
            animation = tween(14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blob2Y"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isDark) MedBackgroundDark else MedBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val color1 = if (isDark) MedSecondaryDark.copy(alpha = 0.08f) else MedSecondary.copy(alpha = 0.06f)
            val color2 = if (isDark) MedPrimaryDark.copy(alpha = 0.08f) else MedPrimary.copy(alpha = 0.06f)
            
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color1, Color.Transparent),
                    center = Offset(blob1X, blob1Y),
                    radius = 500f
                ),
                radius = 500f,
                center = Offset(blob1X, blob1Y)
            )
            
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color2, Color.Transparent),
                    center = Offset(blob2X, blob2Y),
                    radius = 600f
                ),
                radius = 600f,
                center = Offset(blob2X, blob2Y)
            )
        }
        
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}
