package com.medassist.ai.domain.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.gson.annotations.SerializedName

enum class BioStatus {
    @SerializedName("normal", alternate = ["NORMAL"])
    NORMAL,
    @SerializedName("low", alternate = ["LOW"])
    LOW,
    @SerializedName("high", alternate = ["HIGH"])
    HIGH,
    @SerializedName("critical", alternate = ["CRITICAL"])
    CRITICAL
}

data class Biomarker(
    val name: String,
    val value: Double,
    val unit: String,
    val referenceLow: Double,
    val referenceHigh: Double,
    val status: BioStatus,
    val flag: String?
)

fun Biomarker.statusColors(): Triple<Color, Color, ImageVector> {
    return when (status) {
        BioStatus.LOW -> Triple(
            com.medassist.ai.presentation.theme.BioLow,
            Color(0xFFDBEAFE),
            Icons.Rounded.ArrowDownward
        )
        BioStatus.HIGH -> Triple(
            com.medassist.ai.presentation.theme.BioHigh,
            com.medassist.ai.presentation.theme.UrgencyMediumContainer,
            Icons.Rounded.ArrowUpward
        )
        BioStatus.CRITICAL -> Triple(
            com.medassist.ai.presentation.theme.BioCritical,
            com.medassist.ai.presentation.theme.UrgencyEmergencyContainer,
            Icons.Rounded.PriorityHigh
        )
        BioStatus.NORMAL -> Triple(
            com.medassist.ai.presentation.theme.BioNormal,
            com.medassist.ai.presentation.theme.UrgencyLowContainer,
            Icons.Rounded.CheckCircle
        )
    }
}

fun Biomarker.isAbnormal(): Boolean = status != BioStatus.NORMAL
