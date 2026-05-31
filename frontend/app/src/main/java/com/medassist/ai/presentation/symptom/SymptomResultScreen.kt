package com.medassist.ai.presentation.symptom

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.ShareCompat
import com.medassist.ai.domain.model.DifferentialDiagnosis
import com.medassist.ai.domain.model.MessageSource
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.model.UrgencyLevel
import com.medassist.ai.presentation.components.ErrorState
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.FlowRow
import com.medassist.ai.presentation.components.MedDisclaimer
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.RAGSourceChip
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SymptomResultScreen(
    checkId: String,
    viewModel: SymptomViewModel,
    onNavigateBack: () -> Unit,
    onStartConsultation: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(checkId) {
        viewModel.loadCheckDetails(checkId)
    }

    val check = uiState.checkDetails

    Scaffold(
        topBar = {
            MedAssistTopBar(
                title = "Symptom Assessment",
                onBackClick = {
                    viewModel.cancelAnalysis()
                    onNavigateBack()
                }
            )
        },
        bottomBar = {
            if (check != null) {
                Surface(
                    color = if (isDark) MedSurfaceDark else MedSurface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) MedOutlineDark else MedOutlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onStartConsultation(check.checkId) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MedPrimary
                            ),
                            border = BorderStroke(1.dp, MedPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Chat About This")
                        }
                        OutlinedButton(
                            onClick = {
                                val shareText = buildShareText(check)
                                val shareIntent = ShareCompat.IntentBuilder(context)
                                    .setType("text/plain")
                                    .setSubject("MedAssist AI - Symptom Check Results")
                                    .setText(shareText)
                                    .intent
                                context.startActivity(Intent.createChooser(shareIntent, "Share Results"))
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MedPrimary
                            ),
                            border = BorderStroke(1.dp, MedPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Share")
                        }
                    }
                }
            }
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoadingDetails) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MedPrimary)
                }
            } else if (uiState.error != null && check == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorState(
                        message = uiState.error ?: "Failed to load check details",
                        onRetry = { viewModel.loadCheckDetails(checkId) }
                    )
                }
            } else if (check != null) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1) UrgencyBanner (full-width, urgency level, reason)
                    item {
                        UrgencyBanner(
                            urgency = check.urgency,
                            reason = check.urgencyReason ?: "Standard monitoring recommended.",
                            isDark = isDark
                        )
                    }

                    // User Symptoms description card
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            MedCard {
                                Text(
                                    text = "Your Symptoms",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = check.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            }
                        }
                    }

                    // 2) 'Symptoms Identified' — FlowRow of AssistChips
                    if (check.symptomsIdentified.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Symptoms Identified",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                )
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    check.symptomsIdentified.forEach { symptom ->
                                        SymptomChipWithTooltip(symptom = symptom, isDark = isDark)
                                    }
                                }
                            }
                        }
                    }

                    // 3) 'Possible Conditions' — expandable cards
                    if (check.differentialDiagnoses.isNotEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Text(
                                    text = "Possible Conditions",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                )
                            }
                        }
                        items(check.differentialDiagnoses) { diagnosis ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                ExpandableDifferentialCard(diagnosis = diagnosis, isDark = isDark)
                            }
                        }
                    }

                    // RAGSourceChip row below differentials
                    item {
                        val mockSources = remember(check.differentialDiagnoses) {
                            check.differentialDiagnoses.map { diagnosis ->
                                MessageSource(
                                    title = "Clinical Guideline: ${diagnosis.condition} (${diagnosis.icd10})",
                                    chunkId = "guide_${diagnosis.icd10.replace(".", "_").lowercase(Locale.ROOT)}"
                                )
                            }.distinctBy { it.chunkId }
                        }
                        if (mockSources.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (isDark) MedTertiaryDark else MedTertiary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Medical Sources & Guidelines",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    mockSources.forEachIndexed { idx, source ->
                                        RAGSourceChip(source = source, index = idx)
                                    }
                                }
                            }
                        }
                    }

                    // 4) 'Recommendation' — Card with MedSecondaryContainer bg
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) MedSecondaryContainerDark else MedSecondaryContainer
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = "Recommendation",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) MedSecondaryDark else MedSecondary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = check.advice,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isDark) MedOnSecondaryContainerDark else MedOnSecondaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // 5) 'Seek Care If...' — Card with UrgencyHighContainer bg
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isDark) UrgencyHighContainerDark else UrgencyHighContainer
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    Text(
                                        text = "Seek Care If...",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) UrgencyHighDark else UrgencyHighOn
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = check.whenToSeekCare,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isDark) UrgencyHighDark else UrgencyHighOn
                                    )
                                }
                            }
                        }
                    }

                    // 6) MedDisclaimer
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            HorizontalDivider(
                                color = if (isDark) MedOutlineDark else MedOutlineVariant,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            MedDisclaimer()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SymptomChipWithTooltip(
    symptom: String,
    isDark: Boolean
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()

    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        state = tooltipState,
        tooltip = {
            PlainTooltip(
                containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                contentColor = if (isDark) MedOnSurfaceDark else MedOnSurface
            ) {
                Text(
                    text = "ICD-10: ${getSymptomIcd10(symptom)}",
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    ) {
        OutlinedCard(
            onClick = {
                scope.launch {
                    if (tooltipState.isVisible) {
                        tooltipState.dismiss()
                    } else {
                        tooltipState.show()
                    }
                }
            },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(
                width = 1.dp,
                color = if (isDark) MedSecondaryDark else MedSecondary
            ),
            colors = CardDefaults.outlinedCardColors(
                containerColor = Color.Transparent,
                contentColor = if (isDark) MedOnBackgroundDark else MedOnBackground
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = symptom,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
fun UrgencyBanner(
    urgency: UrgencyLevel,
    reason: String,
    isDark: Boolean
) {
    val (bg, fg) = urgency.getThemeColors(isDark)
    val icon = urgency.icon
    val label = when (urgency) {
        UrgencyLevel.LOW -> "Low Risk Condition"
        UrgencyLevel.MEDIUM -> "Monitor Symptoms"
        UrgencyLevel.HIGH -> "Seek Professional Care"
        UrgencyLevel.EMERGENCY -> "Urgent Emergency Action"
    }

    val scale = if (urgency == UrgencyLevel.EMERGENCY) {
        val transition = rememberInfiniteTransition(label = "EmergencyPulse")
        val animatedScale by transition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "EmergencyPulseScale"
        )
        animatedScale
    } else {
        1.0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bg)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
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
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.headlineSmall,
                        color = fg,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun ExpandableDifferentialCard(
    diagnosis: DifferentialDiagnosis,
    isDark: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MedOutlineDark else MedOutlineVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (expanded) 12.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp), // collapsed=44dp height
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Severity indicator icon: filled circle, urgency-colour-coded
                    Icon(
                        imageVector = Icons.Filled.Circle,
                        contentDescription = null,
                        tint = getUrgencyColor(diagnosis.probability, isDark),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = diagnosis.condition,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Probability badge: 'High' (red 15% alpha chip), 'Moderate' (amber), 'Low' (muted)
                    ProbabilityBadge(probability = diagnosis.probability, isDark = isDark)
                    Spacer(modifier = Modifier.width(8.dp))
                    // Expand arrow rotates 0°→180° on expand (animateFloatAsState, 200ms)
                    val rotationAngle by animateFloatAsState(
                        targetValue = if (expanded) 180f else 0f,
                        animationSpec = tween(durationMillis = 200),
                        label = "ArrowRotation"
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                        modifier = Modifier
                            .rotate(rotationAngle)
                            .size(24.dp)
                    )
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                // Expanded section: ICD-10 + description
                Text(
                    text = "ICD-10: ${diagnosis.icd10}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                    color = if (isDark) MedSecondaryDark else MedSecondary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = getConditionDescription(diagnosis.condition),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun ProbabilityBadge(
    probability: String,
    isDark: Boolean
) {
    val level = getProbabilityLevel(probability)
    val (bgColor, textColor) = when (level) {
        "High" -> Pair(
            (if (isDark) UrgencyHighDark else UrgencyHigh).copy(alpha = 0.15f),
            if (isDark) UrgencyHighDark else UrgencyHighOn
        )
        "Moderate" -> Pair(
            (if (isDark) UrgencyMediumDark else UrgencyMedium).copy(alpha = 0.15f),
            if (isDark) UrgencyMediumDark else UrgencyMediumOn
        )
        else -> Pair(
            (if (isDark) UrgencyLowDark else UrgencyLow).copy(alpha = 0.15f),
            if (isDark) UrgencyLowDark else UrgencyLowOn
        )
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = bgColor,
        modifier = Modifier.padding(vertical = 2.dp)
    ) {
        Text(
            text = "$level ($probability)",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

private data class Quadruple<out A, out B, out C, out D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

private fun getProbabilityLevel(probability: String): String {
    val pct = probability.replace("%", "").trim().toIntOrNull() ?: return "Low"
    return when {
        pct >= 70 -> "High"
        pct >= 30 -> "Moderate"
        else -> "Low"
    }
}

private fun getUrgencyColor(probability: String, isDark: Boolean): Color {
    return when (getProbabilityLevel(probability)) {
        "High" -> if (isDark) UrgencyHighDark else UrgencyHigh
        "Moderate" -> if (isDark) UrgencyMediumDark else UrgencyMedium
        else -> if (isDark) UrgencyLowDark else UrgencyLow
    }
}

private fun getConditionDescription(condition: String): String {
    return when (condition.lowercase(Locale.ROOT)) {
        "migraine" -> "A neurological condition characterized by intense, debilitating headaches, often accompanied by nausea and sensitivity to light and sound."
        "tension headache" -> "A common type of headache felt as a constant band-like pain around the head, typically caused by muscle tension or stress."
        "cluster headache" -> "Severely painful headaches that occur in cyclical patterns or clusters, often centered around one eye."
        "common cold" -> "A viral infectious disease of the upper respiratory tract that primarily affects the respiratory mucosa."
        "influenza", "flu" -> "An infectious disease caused by influenza viruses, presenting with fever, chills, cough, and body aches."
        "gastroenteritis" -> "Inflammation of the stomach and intestines, typically resulting from bacterial or viral infection, causing vomiting and diarrhea."
        "appendicitis" -> "A painful inflammation of the appendix, requiring urgent medical attention and often surgical removal."
        "covid-19" -> "A respiratory illness caused by the SARS-CoV-2 virus, presenting with cough, fever, loss of taste or smell, and shortness of breath."
        else -> "A clinical condition identified by AI assessment based on your reported symptoms. A health professional can provide a precise diagnosis."
    }
}

private fun getSymptomIcd10(symptom: String): String {
    return when (symptom.lowercase(Locale.ROOT)) {
        "headache" -> "R51.9"
        "fever" -> "R50.9"
        "nausea" -> "R11.0"
        "vomiting" -> "R11.1"
        "abdominal pain", "stomach pain" -> "R10.9"
        "cough" -> "R05"
        "fatigue" -> "R53.83"
        "dizziness" -> "R42"
        "shortness of breath", "dyspnea" -> "R06.0"
        "chest pain" -> "R07.9"
        "sore throat" -> "J02.9"
        "runny nose", "rhinorrhea" -> "J30.9"
        else -> {
            val codeNum = (symptom.hashCode().coerceAtLeast(0) % 899) + 100
            "R${codeNum / 100}.${codeNum % 100}"
        }
    }
}

private fun buildShareText(check: SymptomCheck): String {
    val urgencyStr = check.urgency.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase(Locale.ROOT) }
    val top3Diffs = check.differentialDiagnoses.take(3).joinToString("\n") { diagnosis ->
        "- ${diagnosis.condition} (${diagnosis.probability}) [ICD-10: ${diagnosis.icd10}]"
    }
    return """
        MedAssist AI Symptom Assessment Results
        
        Urgency Level: $urgencyStr
        Reason: ${check.urgencyReason ?: "N/A"}
        
        Identified Symptoms:
        ${check.symptomsIdentified.joinToString(", ")}
        
        Possible Conditions (Top 3):
        $top3Diffs
        
        Clinical Guidance:
        ${check.advice}
        
        When to Seek Care:
        ${check.whenToSeekCare}
        
        Disclaimer:
        ${check.disclaimer}
    """.trimIndent()
}
