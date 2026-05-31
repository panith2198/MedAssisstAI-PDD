package com.medassist.ai.presentation.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medassist.ai.domain.model.UrgencyLevel
import com.medassist.ai.presentation.theme.*

enum class UrgencyBadgeSize {
    SMALL,
    MEDIUM,
    LARGE
}

private data class UrgencyData(
    val bg: Color,
    val fg: Color,
    val icon: ImageVector,
    val label: String
)

@Composable
fun animateUrgencyPulse(enabled: Boolean): State<Float> {
    if (!enabled) return rememberUpdatedState(1.0f)

    val transition = rememberInfiniteTransition(label = "UrgencyPulse")
    return transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "UrgencyPulseScale"
    )
}

@Composable
fun UrgencyBadge(
    level: UrgencyLevel,
    modifier: Modifier = Modifier,
    size: UrgencyBadgeSize = UrgencyBadgeSize.MEDIUM,
    showLabel: Boolean = true,
    reasonText: String? = null
) {
    val isDark = isSystemInDarkTheme()
    val (bg, fg) = level.getThemeColors(isDark)
    val icon = level.icon
    val label = level.label

    // Emergency badge pulses, others do a one-time entry scale from 0.8 to 1.0
    val scale = if (level == UrgencyLevel.EMERGENCY) {
        val pulseScale by animateUrgencyPulse(enabled = true)
        pulseScale
    } else {
        val entryScale = remember { Animatable(0.8f) }
        LaunchedEffect(Unit) {
            entryScale.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
            )
        }
        entryScale.value
    }

    val contentDescriptionText = "Urgency level: ${level.name.lowercase().replaceFirstChar { it.uppercase() }}"
    
    val accessibilityModifier = Modifier.semantics {
        contentDescription = contentDescriptionText
        when (level) {
            UrgencyLevel.MEDIUM, UrgencyLevel.HIGH -> liveRegion = LiveRegionMode.Polite
            UrgencyLevel.EMERGENCY -> liveRegion = LiveRegionMode.Assertive
            else -> {}
        }
    }

    when (size) {
        UrgencyBadgeSize.SMALL -> {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = bg,
                modifier = modifier
                    .scale(scale)
                    .height(28.dp)
                    .then(accessibilityModifier)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        UrgencyBadgeSize.MEDIUM -> {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = bg,
                modifier = modifier
                    .scale(scale)
                    .animateContentSize()
                    .then(accessibilityModifier)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(16.dp)
                    )
                    if (showLabel) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = fg
                        )
                    }
                }
            }
        }
        UrgencyBadgeSize.LARGE -> {
            Surface(
                shape = UrgencyBannerShape,
                color = bg,
                modifier = modifier
                    .scale(scale)
                    .fillMaxWidth()
                    .animateContentSize()
                    .then(accessibilityModifier)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left border indicator: 4dp solid urgency color
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(fg)
                    )
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            val titleText = when (level) {
                                UrgencyLevel.LOW -> "Low Risk Condition"
                                UrgencyLevel.MEDIUM -> "Monitor Symptoms"
                                UrgencyLevel.HIGH -> "Seek Professional Care"
                                UrgencyLevel.EMERGENCY -> "Urgent Emergency Action"
                            }
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                color = fg,
                                fontWeight = FontWeight.Bold
                            )
                            val finalReasonText = reasonText ?: when (level) {
                                UrgencyLevel.LOW -> "Symptoms suggest a low risk condition. Keep monitoring."
                                UrgencyLevel.MEDIUM -> "Symptoms should be monitored. Check if they persist or worsen."
                                UrgencyLevel.HIGH -> "Symptoms suggest you should seek professional care soon."
                                UrgencyLevel.EMERGENCY -> "Seek emergency medical care immediately."
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = finalReasonText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = fg.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }
}
