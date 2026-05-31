package com.medassist.ai.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.model.BioStatus
import com.medassist.ai.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.material3.IconButton

@Composable
fun LabHistoryCard(
    report: LabReport,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteClick: (() -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    MedCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = (if (isDark) MedSecondaryDark else MedSecondary).copy(alpha = 0.15f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MedIcons.LabReport,
                    contentDescription = null,
                    tint = if (isDark) MedSecondaryDark else MedSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = report.fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${report.labName ?: "Unknown Lab"} • ${formatTimestamp(report.timestamp)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            val criticalCount = report.biomarkers.count { it.status == BioStatus.CRITICAL || it.status == BioStatus.HIGH }
            ProcessingStatusBadge(
                status = report.status,
                isDark = isDark,
                alertsCount = criticalCount
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            if (onDeleteClick != null) {
                IconButton(onClick = onDeleteClick) {
                    Icon(
                        imageVector = MedIcons.Delete,
                        contentDescription = "Delete Report",
                        tint = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }
            
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "View report",
                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ProcessingStatusBadge(status: String, isDark: Boolean, alertsCount: Int) {
    val (bg, fg, label) = when (status.lowercase()) {
        "processing" -> Triple(
            if (isDark) Color(0xFF3B2E00) else Color(0xFFFFF3CD),
            if (isDark) Color(0xFFFFCC00) else Color(0xFF856404),
            "Analyzing"
        )
        "failed" -> Triple(
            if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer,
            if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
            "Failed"
        )
        else -> {
            if (alertsCount > 0) {
                Triple(
                    if (isDark) UrgencyHighContainerDark else UrgencyHighContainer,
                    if (isDark) UrgencyHighDark else UrgencyHigh,
                    "$alertsCount Alerts"
                )
            } else {
                Triple(
                    if (isDark) UrgencyLowContainerDark else UrgencyLowContainer,
                    if (isDark) UrgencyLowDark else UrgencyLow,
                    "Completed"
                )
            }
        }
    }
    
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val date = Date(timestamp)
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(date)
}
