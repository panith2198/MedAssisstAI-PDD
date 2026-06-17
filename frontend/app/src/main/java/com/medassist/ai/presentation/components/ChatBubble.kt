package com.medassist.ai.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medassist.ai.domain.model.Message
import com.medassist.ai.domain.model.MessageSource
import com.medassist.ai.presentation.chat.ChatResponseParser
import com.medassist.ai.presentation.chat.MarkdownParser
import com.medassist.ai.presentation.chat.ParsedResponse
import com.medassist.ai.presentation.chat.StructuredResponseCard
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MarkdownText(
    text: String,
    isUser: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val lines = remember(text) { text.split("\n") }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            val trimmedLine = line.trim()
            when {
                // Header 3
                trimmedLine.startsWith("### ") -> {
                    Text(
                        text = MarkdownParser.parse(trimmedLine.removePrefix("### "), isDark),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface),
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                    )
                }
                // Header 2
                trimmedLine.startsWith("## ") -> {
                    Text(
                        text = MarkdownParser.parse(trimmedLine.removePrefix("## "), isDark),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface),
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                // Header 1
                trimmedLine.startsWith("# ") -> {
                    Text(
                        text = MarkdownParser.parse(trimmedLine.removePrefix("# "), isDark),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface),
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                    )
                }
                // Bullet point lists
                trimmedLine.startsWith("- ") || trimmedLine.startsWith("* ") -> {
                    val content = trimmedLine.removePrefix("- ").removePrefix("* ")
                    Row(
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isUser) Color.White else (if (isDark) MedSecondaryDark else MedSecondary),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = MarkdownParser.parse(content, isDark),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                // Numbered lists (starts with digit and dot, e.g. 1. )
                trimmedLine.matches(Regex("^\\d+\\.\\s+.*")) -> {
                    val dotIdx = trimmedLine.indexOf('.')
                    val number = trimmedLine.substring(0, dotIdx + 1)
                    val content = trimmedLine.substring(dotIdx + 1).trim()
                    Row(
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = number,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isUser) Color.White else (if (isDark) MedSecondaryDark else MedSecondary),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = MarkdownParser.parse(content, isDark),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                // Plain line
                else -> {
                    if (line.isNotEmpty()) {
                        Text(
                            text = MarkdownParser.parse(line, isDark),
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (isUser) Color.White else (if (isDark) MedOnSurfaceDark else MedOnSurface)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatBubble(
    message: Message,
    isStreaming: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isUser = message.role.lowercase() == "user"
    val isDark = isSystemInDarkTheme()
    
    val formattedTime = remember(message.createdAt) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        sdf.format(Date(message.createdAt))
    }

    val slideOffset = remember { Animatable(if (isUser) 48f else -48f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            slideOffset.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
            )
        }
        launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 250, easing = LinearEasing)
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .graphicsLayer {
                translationX = slideOffset.value.dp.toPx()
                this.alpha = alpha.value
            },
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            AIAvatar(modifier = Modifier.padding(end = 8.dp).align(Alignment.Top))
        }

        val parsed = remember(message.content, isUser, isStreaming) {
            if (isUser) {
                ParsedResponse.PlainText(message.content)
            } else {
                ChatResponseParser.parse(message.content)
            }
        }

        val bubbleWidthModifier = if (parsed is ParsedResponse.Structured) {
            Modifier.fillMaxWidth(0.9f)
        } else {
            Modifier.widthIn(max = 300.dp)
        }

        Column(
            modifier = Modifier
                .then(bubbleWidthModifier)
                .semantics(mergeDescendants = true) {},
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            when (parsed) {
                is ParsedResponse.PlainText -> {
                    Surface(
                        shape = if (isUser) ChatBubbleUserShape else ChatBubbleAssistantShape,
                        color = if (isUser) MedPrimary else (if (isDark) MedSurfaceDark else MedSurface),
                        shadowElevation = 1.dp
                    ) {
                        val textContent = if (isStreaming) {
                            val infiniteTransition = rememberInfiniteTransition(label = "cursor")
                            val cursorVisible by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "cursorBlink"
                            )
                            if (cursorVisible > 0.5f) "${parsed.text}|" else "${parsed.text} "
                        } else {
                            parsed.text
                        }

                        MarkdownText(
                            text = textContent,
                            isUser = isUser,
                            isDark = isDark,
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .semantics {
                                    if (isStreaming) {
                                        liveRegion = LiveRegionMode.Polite
                                    }
                                }
                        )
                    }
                }
                is ParsedResponse.Structured -> {
                    StructuredResponseCard(
                        rawJson = parsed.rawJson,
                        isDark = isDark,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!isUser && message.sources.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    message.sources.forEachIndexed { index, source ->
                        RAGSourceChip(source = source, index = index)
                    }
                }
            }

            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}

@Composable
fun AIAvatar(modifier: Modifier = Modifier) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    Surface(
        modifier = modifier.size(32.dp),
        shape = CircleShape,
        color = if (isDark) MedSecondaryDark else MedSecondary
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "AI Assistant",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
