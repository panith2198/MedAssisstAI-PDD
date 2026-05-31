package com.medassist.ai.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.*

@Composable
fun MedDisclaimer(
    modifier: Modifier = Modifier,
    showLearnMore: Boolean = true
) {
    val isDark = isSystemInDarkTheme()
    val uriHandler = LocalUriHandler.current

    val disclaimerText = "MedAssist AI provides information only. Always consult a qualified healthcare professional for medical advice, diagnosis, or treatment."
    
    val annotatedString = buildAnnotatedString {
        append(disclaimerText)
        if (showLearnMore) {
            append(" ")
            pushStringAnnotation(tag = "URL", annotation = "https://medassist.ai/disclaimer")
            withStyle(
                style = SpanStyle(
                    color = MedPrimary,
                    textDecoration = TextDecoration.Underline,
                    fontWeight = FontWeight.Bold
                )
            ) {
                append("Learn more")
            }
            pop()
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                shape = RoundedCornerShape(8.dp)
            )
            .padding(12.dp)
            .semantics {
                heading()
                contentDescription = "Medical disclaimer: $disclaimerText"
            },
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
            modifier = Modifier
                .size(16.dp)
                .padding(top = 1.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        
        ClickableText(
            text = annotatedString,
            style = MaterialTheme.typography.bodySmall.copy(
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                fontStyle = FontStyle.Italic
            ),
            onClick = { offset ->
                if (showLearnMore) {
                    annotatedString.getStringAnnotations(tag = "URL", start = offset, end = offset)
                        .firstOrNull()?.let { annotation ->
                            try {
                                uriHandler.openUri(annotation.item)
                            } catch (e: Exception) {
                                // Fallback
                            }
                        }
                }
            }
        )
    }
}
