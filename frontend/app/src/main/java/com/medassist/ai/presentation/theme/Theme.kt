package com.medassist.ai.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// ─── Custom Spacing Tokens (Base unit: 4dp) ──────────────────────────────────
data class MedSpacing(
    val sp2: Dp = 2.dp,   // Icon internal padding
    val sp4: Dp = 4.dp,   // Chip internal gap, badge padding
    val sp6: Dp = 6.dp,   // Dense list item gaps
    val sp8: Dp = 8.dp,   // Icon-to-label gap, tight padding
    val sp12: Dp = 12.dp, // Compact card padding
    val sp16: Dp = 16.dp, // Standard horizontal screen margin
    val sp20: Dp = 20.dp, // Card internal padding (comfortable)
    val sp24: Dp = 24.dp, // Section spacing
    val sp32: Dp = 32.dp, // Large section spacing
    val sp40: Dp = 40.dp, // Hero element vertical spacing
    val sp48: Dp = 48.dp, // Minimum touch target height
    val sp56: Dp = 56.dp, // FAB size, large button height
    val sp64: Dp = 64.dp, // Bottom nav height
    val sp80: Dp = 80.dp  // Top app bar height (extended)
)

val LocalMedSpacing = staticCompositionLocalOf { MedSpacing() }

// Extension property to access spacing on MaterialTheme
val MaterialTheme.spacing: MedSpacing
    @Composable
    @ReadOnlyComposable
    get() = LocalMedSpacing.current

private val DarkColorScheme = darkColorScheme(
    primary = MedPrimaryDark,
    onPrimary = MedOnPrimaryDark,
    primaryContainer = MedPrimaryContainerDark,
    onPrimaryContainer = MedOnPrimaryContainerDark,
    secondary = MedSecondaryDark,
    onSecondary = MedOnSecondaryDark,
    secondaryContainer = MedSecondaryContainerDark,
    onSecondaryContainer = MedOnSecondaryContainerDark,
    tertiary = MedTertiaryDark,
    onTertiary = MedOnTertiaryDark,
    tertiaryContainer = MedTertiaryContainerDark,
    onTertiaryContainer = MedOnTertiaryContainerDark,
    background = MedBackgroundDark,
    onBackground = MedOnBackgroundDark,
    surface = MedSurfaceDark,
    onSurface = MedOnSurfaceDark,
    surfaceVariant = MedSurfaceVariantDark,
    onSurfaceVariant = MedOnSurfaceVariantDark,
    outline = MedOutlineDark,
    outlineVariant = MedOutlineVariantDark,
    error = UrgencyEmergencyDark,
    onError = Color(0xFF680003)
)

private val LightColorScheme = lightColorScheme(
    primary = MedPrimary,
    onPrimary = MedOnPrimary,
    primaryContainer = MedPrimaryContainer,
    onPrimaryContainer = MedOnPrimaryContainer,
    secondary = MedSecondary,
    onSecondary = MedOnSecondary,
    secondaryContainer = MedSecondaryContainer,
    onSecondaryContainer = MedOnSecondaryContainer,
    tertiary = MedTertiary,
    onTertiary = MedOnTertiary,
    tertiaryContainer = MedTertiaryContainer,
    onTertiaryContainer = MedOnTertiaryContainer,
    background = MedBackground,
    onBackground = MedOnBackground,
    surface = MedSurface,
    onSurface = MedOnSurface,
    surfaceVariant = MedSurfaceVariant,
    onSurfaceVariant = MedOnSurfaceVariant,
    outline = MedOutline,
    outlineVariant = MedOutlineVariant,
    error = UrgencyEmergency,
    onError = Color(0xFFFFFFFF)
)

@Composable
fun MedAssistTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Preserve brand identity and urgency color integrity
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val insetsController = WindowCompat.getInsetsController(window, view)
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val currentConfig = androidx.compose.ui.platform.LocalConfiguration.current
    val overriddenConfig = remember(currentConfig, darkTheme) {
        android.content.res.Configuration(currentConfig).apply {
            uiMode = (uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    if (darkTheme) android.content.res.Configuration.UI_MODE_NIGHT_YES else android.content.res.Configuration.UI_MODE_NIGHT_NO
        }
    }

    CompositionLocalProvider(
        androidx.compose.ui.platform.LocalConfiguration provides overriddenConfig,
        LocalMedSpacing provides MedSpacing()
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MedTypography,
            shapes = MedShapes,
            content = content
        )
    }
}
