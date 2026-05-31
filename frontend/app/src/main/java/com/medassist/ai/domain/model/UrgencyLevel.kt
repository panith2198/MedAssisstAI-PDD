package com.medassist.ai.domain.model

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Emergency
import com.medassist.ai.presentation.theme.*

enum class UrgencyLevel(
    val label: String,
    val colour: Color,
    val icon: ImageVector,
    val description: String
) {
    LOW(
        label = "Low Risk",
        colour = UrgencyLow,
        icon = Icons.Rounded.CheckCircle,
        description = "Symptoms suggest a low risk condition. Keep monitoring."
    ),
    MEDIUM(
        label = "Monitor",
        colour = UrgencyMedium,
        icon = Icons.Rounded.Info,
        description = "Symptoms should be monitored. Check if they persist or worsen."
    ),
    HIGH(
        label = "Seek Care",
        colour = UrgencyHigh,
        icon = Icons.Rounded.Warning,
        description = "Symptoms suggest you should seek professional care soon."
    ),
    EMERGENCY(
        label = "Emergency",
        colour = UrgencyEmergency,
        icon = Icons.Rounded.Emergency,
        description = "Seek emergency medical care immediately."
    );

    fun getThemeColors(isDark: Boolean): Pair<Color, Color> {
        return when (this) {
            LOW -> if (isDark) Pair(UrgencyLowContainerDark, UrgencyLowDark) else Pair(UrgencyLowContainer, UrgencyLowOn)
            MEDIUM -> if (isDark) Pair(UrgencyMediumContainerDark, UrgencyMediumDark) else Pair(UrgencyMediumContainer, UrgencyMediumOn)
            HIGH -> if (isDark) Pair(UrgencyHighContainerDark, UrgencyHighDark) else Pair(UrgencyHighContainer, UrgencyHighOn)
            EMERGENCY -> if (isDark) Pair(UrgencyEmergencyContainerDark, UrgencyEmergencyDark) else Pair(UrgencyEmergencyContainer, UrgencyEmergencyOn)
        }
    }

    companion object {
        fun fromString(apiValue: String): UrgencyLevel {
            return when (apiValue.lowercase().trim()) {
                "low" -> LOW
                "medium" -> MEDIUM
                "high" -> HIGH
                "emergency" -> EMERGENCY
                else -> MEDIUM
            }
        }
    }
}
