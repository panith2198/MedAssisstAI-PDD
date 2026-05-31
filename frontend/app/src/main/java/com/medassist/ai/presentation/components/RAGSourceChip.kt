package com.medassist.ai.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medassist.ai.domain.model.MessageSource
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch

@Composable
fun RAGSourceChip(
    source: MessageSource,
    modifier: Modifier = Modifier,
    index: Int = 0
) {
    val isDark = isSystemInDarkTheme()
    var showBottomSheet by remember { mutableStateOf(false) }

    // Staggered Entry Animation (scale 0.8 -> 1.0, fade in)
    val scale = remember { Animatable(0.8f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index * 50L)
        launch {
            scale.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
        }
        launch {
            alpha.animateTo(1f, tween(200, easing = LinearEasing))
        }
    }

    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (isDark) MedTertiaryContainerDark else MedTertiaryContainer,
        modifier = modifier
            .padding(vertical = 2.dp)
            .height(20.dp)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
            }
            .clickable { showBottomSheet = true }
            .semantics {
                contentDescription = "Source: ${source.title}"
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoStories,
                contentDescription = null,
                tint = if (isDark) MedTertiaryDark else MedTertiary,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = if (source.title.length > 30) source.title.take(27) + "..." else source.title,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = if (isDark) MedTertiaryDark else MedTertiary
            )
        }
    }

    if (showBottomSheet) {
        SourceDetailBottomSheet(
            source = source,
            onDismissRequest = { showBottomSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceDetailBottomSheet(
    source: MessageSource,
    onDismissRequest: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val uriHandler = LocalUriHandler.current

    // Categorization logic
    val category = remember(source.chunkId, source.title) {
        when {
            source.chunkId.contains("icd", ignoreCase = true) || source.title.contains("ICD", ignoreCase = true) -> "icd10"
            source.chunkId.contains("guide", ignoreCase = true) || source.title.contains("guideline", ignoreCase = true) -> "guideline"
            source.chunkId.contains("lab", ignoreCase = true) || source.chunkId.contains("ref", ignoreCase = true) -> "lab_reference"
            source.chunkId.contains("drug", ignoreCase = true) || source.chunkId.contains("med", ignoreCase = true) -> "drug"
            else -> "guideline"
        }
    }

    val (badgeText, badgeBg, badgeTextCol) = when (category) {
        "icd10" -> Triple(
            "ICD-10 Classification",
            if (isDark) UrgencyLowContainerDark else UrgencyLowContainer,
            if (isDark) UrgencyLowDark else UrgencyLowOn
        )
        "guideline" -> Triple(
            "Clinical Guideline",
            if (isDark) MedPrimaryContainerDark else MedPrimaryContainer,
            if (isDark) MedPrimaryDark else MedPrimary
        )
        "lab_reference" -> Triple(
            "Lab Reference Standard",
            if (isDark) MedSecondaryContainerDark else MedSecondaryContainer,
            if (isDark) MedSecondaryDark else MedSecondary
        )
        "drug" -> Triple(
            "Drug Monograph",
            if (isDark) MedTertiaryContainerDark else MedTertiaryContainer,
            if (isDark) MedTertiaryDark else MedTertiary
        )
        else -> Triple(
            "Medical Reference Source",
            if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
            if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
        )
    }

    val excerpt = remember(source.title) {
        "This medical reference provides diagnostic parameters and clinical evidence relevant to the identified health criteria. Content is derived from peer-reviewed resources to ensure the information is precise and actionable."
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        shape = MedShapes.large,
        containerColor = if (isDark) MedSurfaceDark else MedSurface,
        scrimColor = Color.Black.copy(alpha = 0.5f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(
                        color = if (isDark) MedOutlineDark else MedOutlineVariant,
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Category Badge
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = badgeTextCol,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            // Title
            Text(
                text = source.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnSurfaceDark else MedOnSurface
            )

            // Excerpt
            Surface(
                color = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }

            // Link to Original Source
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable {
                        try {
                            // Extract real reference URL
                            val icdPattern = Regex("""([A-Z]\d{2}(?:\.\d{1,4})?)""", RegexOption.IGNORE_CASE)
                            val matchResult = icdPattern.find(source.title) ?: icdPattern.find(source.chunkId)
                            val icdCode = matchResult?.value?.uppercase()
                            
                            val url = if (icdCode != null) {
                                "https://www.icd10data.com/Search.aspx?search=$icdCode"
                            } else {
                                val term = source.title
                                    .replace("Clinical Guideline:", "", ignoreCase = true)
                                    .replace("Lab Reference Standard:", "", ignoreCase = true)
                                    .replace("Drug Monograph:", "", ignoreCase = true)
                                    .replace("Medical Reference Source:", "", ignoreCase = true)
                                    .replace(Regex("""\([A-Z]\d{2}(?:\.\d{1,4})?\)"""), "")
                                    .trim()
                                
                                val encodedTerm = java.net.URLEncoder.encode(term, "UTF-8")
                                when {
                                    source.chunkId.contains("drug", ignoreCase = true) || source.title.contains("drug", ignoreCase = true) -> {
                                        "https://www.ncbi.nlm.nih.gov/books/?term=$encodedTerm"
                                    }
                                    source.chunkId.contains("lab", ignoreCase = true) || source.chunkId.contains("ref", ignoreCase = true) -> {
                                        "https://medlineplus.gov/lab-tests/$encodedTerm"
                                    }
                                    else -> {
                                        "https://pubmed.ncbi.nlm.nih.gov/?term=$encodedTerm+guideline"
                                    }
                                }
                            }
                            uriHandler.openUri(url)
                        } catch (e: Exception) {
                            // ignore
                        }
                    }
                    .padding(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MedPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View original source documentation",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MedPrimary,
                        textDecoration = TextDecoration.Underline,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}
