package com.medassist.ai.presentation.components

import android.content.Context
import androidx.annotation.RawRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.*
import com.medassist.ai.presentation.theme.MedPrimary

@Composable
fun AnimatedLottie(
    @RawRes resId: Int,
    fallbackIcon: ImageVector,
    modifier: Modifier = Modifier,
    iterations: Int = LottieConstants.IterateForever,
    speed: Float = Float.NaN, // Sentinel to detect if speed was explicitly provided
    isPlaying: Boolean = true,
    onComplete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    var isFailed by remember { mutableStateOf(false) }

    // System-wide Reduced Motion Check
    val isReducedMotion = remember(context, configuration) {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }

    // Determine final speed using MedAssist guidelines: 0.8f for loops, 1.0f for one-shot
    val finalSpeed = if (speed.isNaN()) {
        if (iterations == LottieConstants.IterateForever) 0.8f else 1.0f
    } else {
        speed
    }

    val compositionResult = rememberLottieComposition(
        spec = LottieCompositionSpec.RawRes(resId)
    )

    LaunchedEffect(compositionResult.isFailure) {
        if (compositionResult.isFailure) {
            isFailed = true
        }
    }

    val composition = compositionResult.value

    if (isFailed || composition == null) {
        val infiniteTransition = rememberInfiniteTransition(label = "breathing")
        val scale by infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "breathingScale"
        )
        val rotation by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(8000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rotatingIcon"
        )

        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = MedPrimary,
                modifier = Modifier
                    .size(64.dp)
                    .scale(scale)
                    .rotate(if (fallbackIcon == MedIcons.AISparkle || fallbackIcon == MedIcons.Analyze) rotation else 0f)
            )
        }
    } else {
        if (isReducedMotion) {
            // Respect reduced motion: Show static first frame
            LottieAnimation(
                composition = composition,
                progress = { 0f },
                modifier = modifier
            )
        } else {
            val progress by animateLottieCompositionAsState(
                composition = composition,
                iterations = iterations,
                speed = finalSpeed,
                isPlaying = isPlaying
            )

            // Trigger completion callback for one-shot animations
            LaunchedEffect(progress) {
                if (progress >= 1f && iterations == 1) {
                    onComplete?.invoke()
                }
            }

            LottieAnimation(
                composition = composition,
                progress = { progress },
                modifier = modifier
            )
        }
    }
}
