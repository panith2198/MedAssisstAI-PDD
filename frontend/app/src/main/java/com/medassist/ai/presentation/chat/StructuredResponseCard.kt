package com.medassist.ai.presentation.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ─────────────────────────────────────────────────────────────────────────────
// Top-level composable — renders a complete AI response card
// ─────────────────────────────────────────────────────────────────────────────

/**
 * Renders a [ResponseCard] as a rich, structured message card inside the chat.
 * This replaces the plain text bubble for structured AI responses.
 *
 * Usage in ChatScreen / ChatBubble:
 * ```
 * when (val parsed = ChatResponseParser.parse(message.content)) {
 *     is ParsedResponse.PlainText    -> PlainTextBubble(parsed.text)
 *     is ParsedResponse.Structured  -> StructuredResponseCard(parsed.card)
 * }
 * ```
 */
@Composable
fun StructuredResponseCard(
    card: ResponseCard,
    isDark: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MedCardColors(isDark)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(colors.cardBg)
            .border(
                width = 1.dp,
                color = colors.cardBorder,
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
            )
            .padding(0.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ── Urgency Banner ────────────────────────────────────────────────────
        card.urgency?.let { urgency ->
            UrgencyBanner(urgency, colors)
        }

        // ── Sections ──────────────────────────────────────────────────────────
        Column(
            modifier = Modifier.padding(
                start = 16.dp, end = 16.dp,
                top = if (card.urgency != null) 14.dp else 16.dp,
                bottom = if (card.disclaimer != null) 8.dp else 16.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            card.sections.forEach { section ->
                SectionRenderer(section = section, colors = colors, isDark = isDark)
            }
        }

        // ── Disclaimer ────────────────────────────────────────────────────────
        card.disclaimer?.let { disclaimer ->
            DisclaimerFooter(disclaimer, colors)
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Section router
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionRenderer(section: Section, colors: MedCardColors, isDark: Boolean) {
    when (section) {
        is Section.MessageBlock  -> MessageBlockView(section, colors, isDark)
        is Section.BulletList    -> BulletListView(section, colors)
        is Section.KeyValueList  -> KeyValueListView(section, colors)
        is Section.DiagnosisList -> DiagnosisListView(section, colors)
        is Section.CalloutBlock  -> CalloutBlockView(section, colors, isDark)
        is Section.Divider       -> HorizontalDivider(color = colors.divider, thickness = 1.dp)
        is Section.CodeBlock     -> CodeBlockView(section, colors)
        is Section.TableBlock    -> TableBlockView(section, colors)
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Urgency Banner
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun UrgencyBanner(urgency: UrgencyInfo, colors: MedCardColors) {
    val (bgBrush, icon, label) = urgencyStyle(urgency.level)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgBrush)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Urgency: $label",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            if (urgency.reason.isNotBlank()) {
                Text(
                    text = urgency.reason,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class UrgencyStyle(
    val brush: Brush,
    val icon: ImageVector,
    val label: String
)

private fun urgencyStyle(level: UrgencyLevel): UrgencyStyle = when (level) {
    UrgencyLevel.LOW ->
        UrgencyStyle(
            Brush.horizontalGradient(listOf(Color(0xFF2E7D32), Color(0xFF388E3C))),
            Icons.Filled.CheckCircle, "Low — Routine"
        )
    UrgencyLevel.MEDIUM ->
        UrgencyStyle(
            Brush.horizontalGradient(listOf(Color(0xFFF57F17), Color(0xFFFB8C00))),
            Icons.Filled.Warning, "Moderate — Monitor"
        )
    UrgencyLevel.HIGH ->
        UrgencyStyle(
            Brush.horizontalGradient(listOf(Color(0xFFBF360C), Color(0xFFE64A19))),
            Icons.Filled.Error, "High — Seek Care"
        )
    UrgencyLevel.EMERGENCY ->
        UrgencyStyle(
            Brush.horizontalGradient(listOf(Color(0xFFB71C1C), Color(0xFFC62828))),
            Icons.Filled.LocalHospital, "EMERGENCY — Act Now"
        )
}

// ─────────────────────────────────────────────────────────────────────────────
// Message Block (primary prose paragraph)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun MessageBlockView(
    section: Section.MessageBlock,
    colors: MedCardColors,
    isDark: Boolean
) {
    Text(
        text = MarkdownParser.parse(section.text, isDark),
        color = colors.bodyText,
        fontSize = 15.sp,
        lineHeight = 22.sp
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Bullet List
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun BulletListView(section: Section.BulletList, colors: MedCardColors) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // Header row
        SectionHeader(
            title = section.title,
            icon = sectionIconVector(section.icon),
            tint = colors.sectionIconTint,
            colors = colors
        )
        Spacer(Modifier.height(4.dp))

        section.items.forEachIndexed { index, item ->
            BulletItem(
                index = index,
                text = item,
                icon = section.icon,
                colors = colors
            )
        }
    }
}

@Composable
private fun BulletItem(index: Int, text: String, icon: SectionIcon, colors: MedCardColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (index % 2 == 0) colors.rowEven else colors.rowOdd)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        // Bullet indicator
        when (icon) {
            SectionIcon.NEXT -> {
                // Numbered circles for steps
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(colors.accentBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${index + 1}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            SectionIcon.LAB -> {
                Icon(
                    Icons.Outlined.Science,
                    contentDescription = null,
                    tint = colors.accentTeal,
                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                )
            }
            SectionIcon.MEDICAL -> {
                Icon(
                    Icons.Outlined.MedicalServices,
                    contentDescription = null,
                    tint = colors.accentBlue,
                    modifier = Modifier.size(16.dp).padding(top = 2.dp)
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(6.dp)
                        .background(colors.bulletDot, CircleShape)
                )
            }
        }

        Text(
            text = text,
            color = colors.bodyText,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Key-Value List
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun KeyValueListView(section: Section.KeyValueList, colors: MedCardColors) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SectionHeader(
            title = section.title,
            icon = sectionIconVector(section.icon),
            tint = colors.sectionIconTint,
            colors = colors
        )
        Spacer(Modifier.height(4.dp))

        // Column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.tableHeader)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text("Parameter", color = colors.mutedText, fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.4f))
            Text("Value", color = colors.mutedText, fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(0.6f))
        }

        section.entries.forEachIndexed { index, (key, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (index % 2 == 0) colors.rowEven else colors.rowOdd)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = key,
                    color = colors.labelText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(0.4f)
                )
                Text(
                    text = value,
                    color = colors.bodyText,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(0.6f)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Diagnosis List (expandable cards)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun DiagnosisListView(section: Section.DiagnosisList, colors: MedCardColors) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SectionHeader(
            title = section.title,
            icon = Icons.Outlined.ManageSearch,
            tint = colors.accentBlue,
            colors = colors
        )
        Spacer(Modifier.height(4.dp))

        section.items.forEachIndexed { index, item ->
            DiagnosisItemCard(item = item, index = index, colors = colors)
        }
    }
}

@Composable
private fun DiagnosisItemCard(item: DiagnosisItem, index: Int, colors: MedCardColors) {
    var expanded by remember { mutableStateOf(index == 0) } // first item expanded by default
    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "chevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, colors.diagBorder, RoundedCornerShape(8.dp))
            .background(colors.diagBg)
    ) {
        // ── Header row ────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = colors.accentBlue)
                ) { expanded = !expanded }
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Index badge
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(colors.accentBlue.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    color = colors.accentBlue,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = item.name.ifBlank { "Condition ${index + 1}" },
                color = colors.headingText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )

            // Probability bar
            item.probability?.let { prob ->
                ProbabilityChip(prob, colors)
                Spacer(Modifier.width(4.dp))
            }

            // Status badge
            item.status?.let { status ->
                StatusChip(status)
                Spacer(Modifier.width(4.dp))
            }

            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.mutedText,
                modifier = Modifier.size(18.dp).rotate(rotationAngle)
            )
        }

        // ── Expanded content ──────────────────────────────────────────────────
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.diagExpandBg)
                    .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = colors.diagBorder, thickness = 1.dp)

                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        color = colors.bodyText,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }

                if (item.examples.isNotEmpty()) {
                    Text(
                        text = "Related Symptoms",
                        color = colors.labelText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item.examples.take(5).forEach { ex ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.chipBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(ex, color = colors.chipText, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProbabilityChip(prob: Int, colors: MedCardColors) {
    val chipColor = when {
        prob >= 70 -> Color(0xFFBF360C)
        prob >= 40 -> Color(0xFFF57F17)
        else       -> Color(0xFF2E7D32)
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(chipColor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = "$prob%",
            color = chipColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun StatusChip(status: String) {
    val uppercaseStatus = status.uppercase().trim()
    val chipColor = when {
        uppercaseStatus in listOf("LOW", "L") -> Color(0xFF1565C0) // Blue
        uppercaseStatus in listOf("NORMAL", "N", "OK") -> Color(0xFF2E7D32) // Green
        uppercaseStatus in listOf("HIGH", "H", "ABNORMAL", "A") -> Color(0xFFF57F17) // Amber
        uppercaseStatus in listOf("CRITICAL", "C", "PANIC") -> Color(0xFFB71C1C) // Red
        else -> Color(0xFF546E7A) // Muted Grey
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(chipColor.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = uppercaseStatus,
            color = chipColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Callout Block
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CalloutBlockView(
    section: Section.CalloutBlock,
    colors: MedCardColors,
    isDark: Boolean
) {
    val style = calloutStyle(section.style, isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(style.bgColor)
            .border(1.dp, style.borderColor, RoundedCornerShape(10.dp))
    ) {
        // Left accent bar
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(style.accentColor)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(style.icon, contentDescription = null,
                    tint = style.accentColor, modifier = Modifier.size(15.dp))
                Text(
                    text = section.title,
                    color = style.accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
            }
            Text(
                text = MarkdownParser.parse(section.body, isDark),
                color = colors.bodyText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
    }
}

private data class CalloutColors(
    val bgColor: Color,
    val borderColor: Color,
    val accentColor: Color,
    val icon: ImageVector
)

private fun calloutStyle(style: CalloutStyle, isDark: Boolean): CalloutColors = when (style) {
    CalloutStyle.INFO       -> CalloutColors(
        if (isDark) Color(0xFF1E3A5F) else Color(0xFFE3F2FD),
        Color(0xFF90CAF9), Color(0xFF1565C0), Icons.Outlined.Info
    )
    CalloutStyle.ADVICE     -> CalloutColors(
        if (isDark) Color(0xFF1B3A34) else Color(0xFFE0F2F1),
        Color(0xFF80CBC4), Color(0xFF00695C), Icons.Outlined.Lightbulb
    )
    CalloutStyle.WARNING    -> CalloutColors(
        if (isDark) Color(0xFF3E2A00) else Color(0xFFFFF8E1),
        Color(0xFFFFCC02), Color(0xFFF57F17), Icons.Filled.Warning
    )
    CalloutStyle.DANGER     -> CalloutColors(
        if (isDark) Color(0xFF3B0A0A) else Color(0xFFFFEBEE),
        Color(0xFFEF9A9A), Color(0xFFC62828), Icons.Filled.LocalHospital
    )
    CalloutStyle.NEXT_STEPS -> CalloutColors(
        if (isDark) Color(0xFF2D1B4E) else Color(0xFFF3E5F5),
        Color(0xFFCE93D8), Color(0xFF6A1B9A), Icons.Outlined.ArrowForwardIos
    )
    CalloutStyle.SUMMARY    -> CalloutColors(
        if (isDark) Color(0xFF1C2B3A) else Color(0xFFF5F5F5),
        Color(0xFFBDBDBD), Color(0xFF546E7A), Icons.Outlined.Summarize
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// Code Block
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun CodeBlockView(section: Section.CodeBlock, colors: MedCardColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF1E293B))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (section.language.isNotBlank()) {
            Text(
                text = section.language.uppercase(),
                color = Color(0xFF64748B),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp
            )
        }
        Text(
            text = section.code,
            color = Color(0xFFA5F3FC),
            fontSize = 12.sp,
            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
            lineHeight = 18.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Table Block
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun TableBlockView(section: Section.TableBlock, colors: MedCardColors) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        SectionHeader(
            title = section.title,
            icon = Icons.Outlined.TableChart,
            tint = colors.sectionIconTint,
            colors = colors
        )
        Spacer(Modifier.height(4.dp))

        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.tableHeader)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            section.headers.forEach { h ->
                Text(
                    text = h,
                    color = colors.headingText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        section.rows.forEachIndexed { i, row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (i % 2 == 0) colors.rowEven else colors.rowOdd)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                row.forEach { cell ->
                    Text(
                        text = cell,
                        color = colors.bodyText,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Shared sub-composables
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector,
    tint: Color,
    colors: MedCardColors
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(tint.copy(alpha = 0.12f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        }
        Text(
            text = title,
            color = colors.headingText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp
        )
        Spacer(Modifier.weight(1f))
        HorizontalDivider(
            modifier = Modifier.weight(3f),
            color = colors.divider,
            thickness = 1.dp
        )
    }
}

@Composable
private fun DisclaimerFooter(disclaimer: String, colors: MedCardColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.disclaimerBg)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = colors.mutedText,
            modifier = Modifier.size(12.dp).padding(top = 1.dp)
        )
        Text(
            text = disclaimer,
            color = colors.mutedText,
            fontSize = 11.sp,
            fontStyle = FontStyle.Italic,
            lineHeight = 16.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Icon resolver
// ─────────────────────────────────────────────────────────────────────────────

private fun sectionIconVector(icon: SectionIcon): ImageVector = when (icon) {
    SectionIcon.BULLET  -> Icons.Outlined.FiberManualRecord
    SectionIcon.INFO    -> Icons.Outlined.Info
    SectionIcon.WARNING -> Icons.Filled.Warning
    SectionIcon.CHECK   -> Icons.Outlined.CheckCircle
    SectionIcon.LIST    -> Icons.Outlined.List
    SectionIcon.MEDICAL -> Icons.Outlined.MedicalServices
    SectionIcon.LAB     -> Icons.Outlined.Science
    SectionIcon.NEXT    -> Icons.Outlined.ArrowForwardIos
}

// ─────────────────────────────────────────────────────────────────────────────
// Color tokens
// ─────────────────────────────────────────────────────────────────────────────

private class MedCardColors(isDark: Boolean) {
    val cardBg         = if (isDark) Color(0xFF1E293B) else Color(0xFFFFFFFF)
    val cardBorder     = if (isDark) Color(0xFF2D3F55) else Color(0xFFE3F2FD)
    val headingText    = if (isDark) Color(0xFFE2EBF7) else Color(0xFF0D1B2E)
    val bodyText       = if (isDark) Color(0xFFB8C9DC) else Color(0xFF374151)
    val labelText      = if (isDark) Color(0xFF90A4AE) else Color(0xFF546E7A)
    val mutedText      = if (isDark) Color(0xFF607D8B) else Color(0xFF9CA3AF)
    val divider        = if (isDark) Color(0xFF2D3F55) else Color(0xFFE8F0FB)
    val rowEven        = if (isDark) Color(0xFF1A2535) else Color(0xFFFFFFFF)
    val rowOdd         = if (isDark) Color(0xFF1E2D40) else Color(0xFFF0F7FF)
    val tableHeader    = if (isDark) Color(0xFF172132) else Color(0xFFDEEAFF)
    val accentBlue     = Color(0xFF1565C0)
    val accentTeal     = Color(0xFF00695C)
    val sectionIconTint= if (isDark) Color(0xFF5C9BE5) else Color(0xFF1565C0)
    val bulletDot      = if (isDark) Color(0xFF5C9BE5) else Color(0xFF90CAF9)
    val diagBg         = if (isDark) Color(0xFF1A2535) else Color(0xFFFAFCFF)
    val diagExpandBg   = if (isDark) Color(0xFF172132) else Color(0xFFF0F7FF)
    val diagBorder     = if (isDark) Color(0xFF2D3F55) else Color(0xFFDEEAFF)
    val chipBg         = if (isDark) Color(0xFF253547) else Color(0xFFE3F2FD)
    val chipText       = if (isDark) Color(0xFF90C4FF) else Color(0xFF1565C0)
    val disclaimerBg   = if (isDark) Color(0xFF172132) else Color(0xFFF8F9FA)
}
