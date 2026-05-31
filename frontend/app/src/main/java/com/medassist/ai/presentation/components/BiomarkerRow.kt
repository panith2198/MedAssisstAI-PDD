package com.medassist.ai.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medassist.ai.domain.model.Biomarker
import com.medassist.ai.domain.model.BioStatus
import com.medassist.ai.presentation.theme.*

@Composable
fun getThemeAwareBioColors(status: BioStatus): Triple<Color, Color, ImageVector> {
    val isDark = isSystemInDarkTheme()
    return when (status) {
        BioStatus.LOW -> Triple(
            if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB), // BioLow
            if (isDark) Color(0xFF1E3A8A) else Color(0xFFDBEAFE),
            Icons.Rounded.ArrowDownward
        )
        BioStatus.HIGH -> Triple(
            if (isDark) UrgencyMediumDark else UrgencyMedium, // BioHigh
            if (isDark) UrgencyMediumContainerDark else UrgencyMediumContainer,
            Icons.Rounded.ArrowUpward
        )
        BioStatus.CRITICAL -> Triple(
            if (isDark) UrgencyEmergencyDark else UrgencyEmergency, // BioCritical
            if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer,
            Icons.Rounded.PriorityHigh
        )
        BioStatus.NORMAL -> Triple(
            if (isDark) UrgencyLowDark else UrgencyLow, // BioNormal
            if (isDark) UrgencyLowContainerDark else UrgencyLowContainer,
            Icons.Rounded.CheckCircle
        )
    }
}

@Composable
fun BiomarkerRangeBar(
    value: Double?,
    low: Double?,
    high: Double?,
    color: Color,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val trackColor = if (isDark) MedOutlineDark else MedOutlineVariant
    val greenZoneColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A) // BioNormal
    val redZoneColor = if (isDark) Color(0xFFF87171) else Color(0xFFDC2626) // BioCritical

    Canvas(
        modifier = modifier
            .height(16.dp)
    ) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val strokeWidthPx = 6.dp.toPx()

        // 1. Draw the background track (grey)
        drawLine(
            color = trackColor,
            start = Offset(0f, centerY),
            end = Offset(width, centerY),
            strokeWidth = strokeWidthPx,
            cap = StrokeCap.Round
        )

        if (low != null && high != null && high > low) {
            val rangeSpan = high - low
            val padding = rangeSpan * 0.3
            val displayMin = low - padding
            val displayMax = high + padding
            val displaySpan = displayMax - displayMin

            if (displaySpan > 0.0) {
                // Calculate fractions
                val refLowFrac = ((low - displayMin) / displaySpan).toFloat().coerceIn(0f, 1f)
                val refHighFrac = ((high - displayMin) / displaySpan).toFloat().coerceIn(0f, 1f)

                // 2. Draw Left Red Zone (out of range low)
                if (refLowFrac > 0f) {
                    drawLine(
                        color = redZoneColor,
                        start = Offset(0f, centerY),
                        end = Offset(refLowFrac * width, centerY),
                        strokeWidth = strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                }

                // 3. Draw Right Red Zone (out of range high)
                if (refHighFrac < 1f) {
                    drawLine(
                        color = redZoneColor,
                        start = Offset(refHighFrac * width, centerY),
                        end = Offset(width, centerY),
                        strokeWidth = strokeWidthPx,
                        cap = StrokeCap.Round
                    )
                }

                // 4. Draw Green Zone (reference range)
                drawLine(
                    color = greenZoneColor,
                    start = Offset(refLowFrac * width, centerY),
                    end = Offset(refHighFrac * width, centerY),
                    strokeWidth = strokeWidthPx,
                    cap = StrokeCap.Butt
                )

                // 5. Draw Value Pointer Dot
                if (value != null) {
                    val valPosition = ((value - displayMin) / displaySpan).toFloat().coerceIn(0f, 1f)
                    val pointerX = valPosition * width

                    // Draw outer border (surface color for contrast)
                    drawCircle(
                        color = if (isDark) MedSurfaceDark else Color.White,
                        radius = 6.dp.toPx(),
                        center = Offset(pointerX, centerY)
                    )

                    // Draw inner status-colored dot
                    drawCircle(
                        color = color,
                        radius = 4.dp.toPx(),
                        center = Offset(pointerX, centerY)
                    )
                }
            }
        }
    }
}

@Composable
fun BiomarkerRow(
    biomarker: Biomarker,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false
) {
    val (statusColor, statusBg, statusIcon) = getThemeAwareBioColors(biomarker.status)
    val isCritical = biomarker.status == BioStatus.CRITICAL

    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(isCritical) {
        if (isCritical) {
            flashAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = LinearEasing)
            )
            flashAlpha.animateTo(
                targetValue = 0.5f,
                animationSpec = tween(durationMillis = 300, easing = LinearEasing)
            )
        }
    }

    val isDark = isSystemInDarkTheme()
    val containerColor = if (isCritical) {
        val baseColor = if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer
        baseColor.copy(alpha = flashAlpha.value)
    } else {
        Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: name (titleSmall) + reference range (monospace range style)
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .align(Alignment.CenterVertically)
            ) {
                Text(
                    text = biomarker.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
                val lowVal = biomarker.referenceLow ?: 0.0
                val highVal = biomarker.referenceHigh ?: 0.0
                val unitStr = biomarker.unit ?: ""
                Text(
                    text = "$lowVal–$highVal $unitStr",
                    style = BiomarkerRangeStyle,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Center: custom range bar (Canvas)
            BiomarkerRangeBar(
                value = biomarker.value,
                low = biomarker.referenceLow,
                high = biomarker.referenceHigh,
                color = statusColor,
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterVertically)
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Right: value (monospace value style) + status badge
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1.2f)
            ) {
                val valVal = biomarker.value ?: 0.0
                val unitStr = biomarker.unit ?: ""
                Text(
                    text = "$valVal $unitStr",
                    style = BiomarkerValueStyle,
                    color = statusColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = statusBg
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = biomarker.status.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = statusColor
                        )
                    }
                }
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = if (isDark) MedOutlineDark else MedOutlineVariant
            )
        }
    }
}
