package com.medassist.ai.presentation.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SymptomHistoryCard(
    check: SymptomCheck,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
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
            UrgencyBadge(
                level = check.urgency,
                size = UrgencyBadgeSize.SMALL,
                showLabel = false
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = check.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                val dateStr = formatTimestamp(check.timestamp)
                val flag = getLanguageFlagEmoji(check.responseLanguage)
                Text(
                    text = "$dateStr • $flag",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "View details",
                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val date = Date(timestamp)
    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return sdf.format(date)
}

private fun getLanguageFlagEmoji(code: String): String {
    return when (code.lowercase()) {
        "en" -> "🇬🇧"
        "hi" -> "🇮🇳"
        "te" -> "🇮🇳"
        "ar" -> "🇸🇦"
        "es" -> "🇪🇸"
        "fr" -> "🇫🇷"
        "de" -> "🇩🇪"
        else -> "🌐"
    }
}
