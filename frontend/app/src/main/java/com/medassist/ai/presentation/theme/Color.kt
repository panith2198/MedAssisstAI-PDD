package com.medassist.ai.presentation.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ─── Primary Brand ────────────────────────────────────────────────────────────
val MedPrimary          = Color(0xFF0C6CF2)  // Vibrant medical blue — CTAs, active states
val MedPrimaryVariant   = Color(0xFF0A55C4)  // Pressed/dark state of primary
val MedPrimaryContainer = Color(0xFFDCEAFF)  // Chip backgrounds, selected states
val MedOnPrimary        = Color(0xFFFFFFFF)  // Text/icons on primary
val MedOnPrimaryContainer = Color(0xFF001D47) // Text on primary container

// ─── Secondary Brand (Teal) ───────────────────────────────────────────────────
val MedSecondary          = Color(0xFF009688)  // Accent teal — highlights, tags, progress
val MedSecondaryVariant   = Color(0xFF007166)  // Pressed state
val MedSecondaryContainer = Color(0xFFBCECE6)  // Light teal backgrounds
val MedOnSecondary        = Color(0xFFFFFFFF)
val MedOnSecondaryContainer = Color(0xFF00201D)

// ─── Tertiary (Violet) — AI/RAG features ─────────────────────────────────────
val MedTertiary           = Color(0xFF6C3DD9)  // AI badge, RAG source chips
val MedTertiaryContainer  = Color(0xFFEDE7FF)
val MedOnTertiary         = Color(0xFFFFFFFF)
val MedOnTertiaryContainer = Color(0xFF210066)

// ─── Urgency Semantic Colours ─────────────────────────────────────────────────
val UrgencyLow       = Color(0xFF16A34A)  // Green  — low risk
val UrgencyMedium    = Color(0xFFD97706)  // Amber  — monitor
val UrgencyHigh      = Color(0xFFEA580C)  // Orange — seek care soon
val UrgencyEmergency = Color(0xFFDC2626)  // Red    — seek care NOW

val UrgencyLowContainer       = Color(0xFFDCFCE7)
val UrgencyMediumContainer    = Color(0xFFFEF3C7)
val UrgencyHighContainer      = Color(0xFFFFEDD5)
val UrgencyEmergencyContainer = Color(0xFFFEE2E2)

val UrgencyLowOn       = Color(0xFF14532D)
val UrgencyMediumOn    = Color(0xFF78350F)
val UrgencyHighOn      = Color(0xFF7C2D12)
val UrgencyEmergencyOn = Color(0xFF7F1D1D)

// ─── Biomarker Status Colours ─────────────────────────────────────────────────
val BioNormal   = Color(0xFF16A34A)  // Normal range
val BioLow      = Color(0xFF2563EB)  // Below range
val BioHigh     = Color(0xFFD97706)  // Above range
val BioCritical = Color(0xFFDC2626)  // Critical

// ─── Neutral Surface Palette ──────────────────────────────────────────────────
val MedBackground     = Color(0xFFF8FAFF)  // App background — very slight blue tint
val MedSurface        = Color(0xFFFFFFFF)  // Cards, sheets
val MedSurfaceVariant = Color(0xFFEEF2FB)  // Alternate rows, input fills
val MedOutline        = Color(0xFFB8C7E0)  // Dividers, borders
val MedOutlineVariant = Color(0xFFDDE5F4)  // Subtle dividers

// ─── Text Colours ─────────────────────────────────────────────────────────────
val MedOnBackground   = Color(0xFF0D1B2E)  // Primary text
val MedOnSurface      = Color(0xFF0D1B2E)  // Primary text on cards
val MedOnSurfaceVariant = Color(0xFF4D6080) // Secondary/muted text
val MedPlaceholder    = Color(0xFF8FA3BF)  // Input placeholder text

// ─── Gradient Definitions ─────────────────────────────────────────────────────
val GradientHero = Brush.linearGradient(
    colors = listOf(Color(0xFF0A55C4), Color(0xFF009688)),
    start = Offset(0f, 0f),
    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

val GradientSymptom = Brush.linearGradient(
    colors = listOf(Color(0xFF0C6CF2), Color(0xFF3B82F6)),
    start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, 0f)
)

val GradientLab = Brush.linearGradient(
    colors = listOf(Color(0xFF009688), Color(0xFF26C6B0)),
    start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, 0f)
)

val GradientChat = Brush.linearGradient(
    colors = listOf(Color(0xFF6C3DD9), Color(0xFF9B72EF)),
    start = Offset(0f, 0f), end = Offset(Float.POSITIVE_INFINITY, 0f)
)

val GradientShimmer = Brush.linearGradient(
    colors = listOf(
        Color(0xFFEEF2FB),
        Color(0xFFF8FAFF),
        Color(0xFFEEF2FB)
    )
)

// ─── Dark Theme Primary Brand ─────────────────────────────────────────────────
val MedPrimaryDark          = Color(0xFF90C4FF)
val MedPrimaryContainerDark = Color(0xFF0046A8)
val MedOnPrimaryDark        = Color(0xFF00285E)
val MedOnPrimaryContainerDark = Color(0xFFD6E4FF)

// ─── Dark Theme Secondary Brand (Teal) ──────────────────────────────────────────
val MedSecondaryDark          = Color(0xFF5ADFD4)
val MedSecondaryContainerDark = Color(0xFF00504A)
val MedOnSecondaryDark        = Color(0xFF003731)
val MedOnSecondaryContainerDark = Color(0xFF7CF7EC)

// ─── Dark Theme Tertiary (Violet) ─────────────────────────────────────────────
val MedTertiaryDark           = Color(0xFFB49DFF)
val MedTertiaryContainerDark  = Color(0xFF381E72)
val MedOnTertiaryDark         = Color(0xFF380099)
val MedOnTertiaryContainerDark = Color(0xFFEDE7FF)

// ─── Dark Theme Neutral Surface Palette ─────────────────────────────────────────
val MedBackgroundDark     = Color(0xFF0D1117)
val MedSurfaceDark        = Color(0xFF161D27)
val MedSurfaceVariantDark = Color(0xFF1E2A38)
val MedOutlineDark        = Color(0xFF2E3F55)
val MedOutlineVariantDark = Color(0xFF1A2840)

// ─── Dark Theme Text Colours ──────────────────────────────────────────────────
val MedOnBackgroundDark     = Color(0xFFE2EBF7)
val MedOnSurfaceDark        = Color(0xFFE2EBF7)
val MedOnSurfaceVariantDark = Color(0xFF8FA3BF)
val MedPlaceholderDark      = Color(0xFF4D6080)

// ─── Dark Theme Urgency Semantic Colours ───────────────────────────────────────
val UrgencyLowDark       = Color(0xFF4ADE80)
val UrgencyMediumDark    = Color(0xFFFBBF24)
val UrgencyHighDark      = Color(0xFFFB923C)
val UrgencyEmergencyDark = Color(0xFFF87171)

val UrgencyLowContainerDark       = Color(0xFF052E16)
val UrgencyMediumContainerDark    = Color(0xFF1C1008)
val UrgencyHighContainerDark      = Color(0xFF1C0B00)
val UrgencyEmergencyContainerDark = Color(0xFF1C0A0A)

// ─── Dark Theme Gradient Definitions ───────────────────────────────────────────
val GradientHeroDark = Brush.linearGradient(
    colors = listOf(Color(0xFF003285), Color(0xFF004D45))
)

