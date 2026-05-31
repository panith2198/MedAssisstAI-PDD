package com.medassist.ai.presentation.splash

import android.app.Activity
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.medassist.ai.R
import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.presentation.navigation.NavRoutes
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashScreen(
    userPreferences: UserPreferences,
    tokenManager: TokenManager,
    onNavigateNext: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    // Animation States
    val bgAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.3f) }
    val logoAlpha = remember { Animatable(0f) }
    val logoRotation = remember { Animatable(-15f) }
    val taglineAlpha = remember { Animatable(0f) }
    val taglineTranslationY = remember { Animatable(30f) }
    val subtitleAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0f) }
    val ringAlpha = remember { Animatable(0f) }
    val ring2Scale = remember { Animatable(0f) }
    val ring2Alpha = remember { Animatable(0f) }
    val particleAlpha = remember { Animatable(0f) }

    // Pulsing glow animation
    val infiniteTransition = rememberInfiniteTransition(label = "splashPulse")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    // Floating particles rotation
    val particleRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particleRotation"
    )

    val EaseEmphasized = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    val isDebug = remember(context) {
        (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val minShowTime = if (isDebug) 600L else 1200L
    val targetTotalTime = if (isDebug) 600L else 2200L

    // Configure Fullscreen
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.hide(WindowInsetsCompat.Type.navigationBars())
            insetsController.isAppearanceLightStatusBars = !isDark
        }
        onDispose {
            val window = (context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.navigationBars())
            }
        }
    }

    LaunchedEffect(Unit) {
        val startTime = System.currentTimeMillis()

        // 1. Background fade in (250ms)
        bgAlpha.animateTo(1f, animationSpec = tween(250))

        // 2. Expanding ring animations
        launch {
            delay(100)
            ringScale.animateTo(1.0f, animationSpec = tween(600, easing = EaseEmphasized))
        }
        launch {
            delay(100)
            ringAlpha.animateTo(0.6f, animationSpec = tween(300))
            ringAlpha.animateTo(0.0f, animationSpec = tween(400))
        }
        launch {
            delay(250)
            ring2Scale.animateTo(1.0f, animationSpec = tween(600, easing = EaseEmphasized))
        }
        launch {
            delay(250)
            ring2Alpha.animateTo(0.4f, animationSpec = tween(300))
            ring2Alpha.animateTo(0.0f, animationSpec = tween(400))
        }

        // 3. Logo entrance: scale 0.3→1.0, rotate -15→0, fade in
        launch {
            delay(150)
            logoScale.animateTo(1.0f, animationSpec = tween(500, easing = EaseEmphasized))
        }
        launch {
            delay(150)
            logoRotation.animateTo(0f, animationSpec = tween(500, easing = EaseEmphasized))
        }
        launch {
            delay(150)
            logoAlpha.animateTo(1.0f, animationSpec = tween(400))
        }

        // 4. Particles fade in
        launch {
            delay(400)
            particleAlpha.animateTo(1f, animationSpec = tween(400))
        }

        // 5. App name slide up
        launch {
            delay(550)
            taglineTranslationY.animateTo(0f, animationSpec = tween(350, easing = EaseEmphasized))
        }
        launch {
            delay(550)
            taglineAlpha.animateTo(1.0f, animationSpec = tween(350))
        }

        // 6. Subtitle slide
        launch {
            delay(750)
            subtitleAlpha.animateTo(1.0f, animationSpec = tween(300))
        }

        // Wait for minimum show time
        val elapsed = System.currentTimeMillis() - startTime
        val remaining = minShowTime - elapsed
        if (remaining > 0) delay(remaining)

        // Read user state for routing
        val onboardingCompleted = userPreferences.isOnboardingCompleted.first()
        val isLoggedIn = tokenManager.isLoggedIn.value
        val nextRoute = when {
            !onboardingCompleted -> NavRoutes.Onboarding.route
            !isLoggedIn -> NavRoutes.Login.route
            else -> NavRoutes.Home.route
        }

        // Premium minimum show time enforcement
        val totalElapsed = System.currentTimeMillis() - startTime
        val delayRemaining = targetTotalTime - totalElapsed
        if (delayRemaining > 0) delay(delayRemaining)

        // Exit animation
        launch { logoScale.animateTo(1.3f, animationSpec = tween(300, easing = EaseEmphasized)) }
        launch { logoAlpha.animateTo(0f, animationSpec = tween(300)) }
        launch { taglineAlpha.animateTo(0f, animationSpec = tween(250)) }
        launch { subtitleAlpha.animateTo(0f, animationSpec = tween(250)) }
        launch { particleAlpha.animateTo(0f, animationSpec = tween(250)) }
        launch { bgAlpha.animateTo(0f, animationSpec = tween(300)) }

        delay(300)
        onNavigateNext(nextRoute)
    }

    val bgGradient = if (isDark) {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF0A2A5E),
                Color(0xFF061428),
                MedBackgroundDark
            ),
            radius = 1200f
        )
    } else {
        Brush.radialGradient(
            colors = listOf(
                Color(0xFF1A73E8),
                Color(0xFF0A55C4),
                Color(0xFF073B8C)
            ),
            radius = 1200f
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(bgAlpha.value)
            .background(bgGradient),
        contentAlignment = Alignment.Center
    ) {
        // Ambient glow behind logo
        Box(
            modifier = Modifier
                .size(200.dp)
                .scale(glowScale)
                .alpha(glowAlpha * logoAlpha.value)
                .blur(40.dp)
                .clip(CircleShape)
                .background(
                    if (isDark) MedPrimaryDark.copy(alpha = 0.3f)
                    else Color.White.copy(alpha = 0.2f)
                )
        )

        // Expanding ring 1
        Canvas(
            modifier = Modifier
                .size(180.dp)
                .scale(ringScale.value)
                .alpha(ringAlpha.value)
        ) {
            drawCircle(
                color = if (isDark) MedPrimaryDark else Color.White,
                radius = size.minDimension / 2f,
                style = Stroke(width = 3f)
            )
        }

        // Expanding ring 2
        Canvas(
            modifier = Modifier
                .size(240.dp)
                .scale(ring2Scale.value)
                .alpha(ring2Alpha.value)
        ) {
            drawCircle(
                color = if (isDark) MedSecondaryDark else MedSecondary,
                radius = size.minDimension / 2f,
                style = Stroke(width = 2f)
            )
        }

        // Floating orbital particles
        Canvas(
            modifier = Modifier
                .size(260.dp)
                .alpha(particleAlpha.value)
        ) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val radius = size.minDimension / 2f * 0.85f
            val particleColor = if (isDark) MedPrimaryDark.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.5f)

            for (i in 0 until 6) {
                val angle = Math.toRadians((particleRotation + i * 60f).toDouble())
                val px = centerX + radius * cos(angle).toFloat()
                val py = centerY + radius * sin(angle).toFloat()
                val dotSize = if (i % 2 == 0) 4f else 3f
                drawCircle(
                    color = particleColor,
                    radius = dotSize,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            // Logo container with glow ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .scale(logoScale.value)
                    .alpha(logoAlpha.value)
            ) {
                // Inner glow circle
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = if (isDark) listOf(
                                    MedPrimaryDark.copy(alpha = 0.15f),
                                    Color.Transparent
                                ) else listOf(
                                    Color.White.copy(alpha = 0.15f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // App icon logo (same as launcher foreground)
                Icon(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "MedAssist AI Logo",
                    tint = if (isDark) MedPrimaryDark else Color.White,
                    modifier = Modifier.size(88.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // App Name
            Text(
                text = "MedAssist AI",
                style = MaterialTheme.typography.displayMedium.copy(
                    color = if (isDark) MedOnBackgroundDark else Color.White,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ),
                modifier = Modifier
                    .offset(y = taglineTranslationY.value.dp)
                    .alpha(taglineAlpha.value)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Tagline
            Text(
                text = "Your Multilingual Health Assistant",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isDark) MedOnSurfaceVariantDark.copy(alpha = 0.8f)
                    else Color.White.copy(alpha = 0.75f),
                    fontSize = 14.sp,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier.alpha(subtitleAlpha.value)
            )
        }
    }
}
