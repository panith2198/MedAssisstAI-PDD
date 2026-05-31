package com.medassist.ai.presentation.chat

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medassist.ai.domain.model.Message
import com.medassist.ai.presentation.components.AIAvatar
import com.medassist.ai.presentation.components.ChatBubble
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String?,
    contextType: String,
    referenceId: String?,
    viewModel: ChatViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showMenu by remember { mutableStateOf(false) }

    LaunchedEffect(conversationId, contextType, referenceId) {
        viewModel.initializeConversation(conversationId, contextType, referenceId)
    }

    val snackbarHostState = remember { SnackbarHostState() }

    // Collect Side Effects from ViewModel
    LaunchedEffect(viewModel.effects) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ChatEffect.ScrollToBottom -> {
                    val messagesCount = uiState.messages.size
                    val isStreaming = uiState.isStreaming
                    val streamingText = uiState.streamingText
                    val showTyping = uiState.isSending && (!isStreaming || streamingText.isEmpty())
                    val targetIndex = messagesCount + 
                            (if (isStreaming && streamingText.isNotEmpty()) 1 else 0) + 
                            (if (showTyping) 1 else 0) - 1
                    if (targetIndex >= 0) {
                        listState.animateScrollToItem(targetIndex)
                    }
                }
                is ChatEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is ChatEffect.ShowContextDetail -> {
                    snackbarHostState.showSnackbar("Detail for context ${uiState.context?.referenceId} requested.")
                }
            }
        }
    }

    // Detect scroll-to-top to trigger pagination / load older messages
    val shouldLoadOlder = remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
        }
    }
    LaunchedEffect(shouldLoadOlder.value) {
        if (shouldLoadOlder.value && !uiState.isLoading) {
            viewModel.onEvent(ChatEvent.LoadOlderMessages)
        }
    }

    val subtitleText = remember(contextType) {
        when (contextType.lowercase(Locale.ROOT)) {
            "symptom" -> "Symptom Assessment Context"
            "lab" -> "Lab Report Analysis Context"
            else -> "General Medical Chat"
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "AI Medical Consultant",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More options",
                            tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        modifier = Modifier
                            .background(if (isDark) MedSurfaceDark else MedSurface)
                            .width(200.dp)
                    ) {
                        DropdownMenuItem(
                            text = { 
                                Text(
                                    "Clear History",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            ),
                            onClick = {
                                showMenu = false
                                viewModel.onEvent(ChatEvent.MoreOptions("Clear History"))
                            }
                        )
                        HorizontalDivider(
                            color = if (isDark) MedOutlineVariantDark else MedOutlineVariant,
                            thickness = 1.dp
                        )
                        DropdownMenuItem(
                            text = { 
                                Text(
                                    "Delete Conversation",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                ) 
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    tint = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                            ),
                            onClick = {
                                showMenu = false
                                viewModel.onEvent(ChatEvent.MoreOptions("Delete Conversation"))
                                onNavigateBack()
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) MedSurfaceDark else MedSurface
                )
            )
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding() // Keyboard-aware padding
        ) {
            // Dismissible Context Banner via SwipeToDismissBox
            val context = uiState.context
            if (context != null) {
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                            viewModel.onEvent(ChatEvent.ClearContext)
                            true
                        } else false
                    }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Red.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            // Empty background content
                        }
                    },
                    content = {
                        val bannerText = when (context.type.lowercase(Locale.ROOT)) {
                            "symptom" -> "Linked to Symptom Assessment (ID: ${context.referenceId.take(8)})"
                            "lab" -> "Linked to Lab Report Analysis (ID: ${context.referenceId.take(8)})"
                            else -> "Linked Medical Reference"
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDark) MedPrimaryContainerDark else MedPrimaryContainer
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.onEvent(ChatEvent.ClearContext) },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Dismiss",
                                        tint = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                )
            }

            // Message List
            if (uiState.isLoading && uiState.messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MedPrimary)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
                ) {
                    itemsIndexed(uiState.messages) { index, message ->
                        ChatBubble(
                            message = message,
                            isStreaming = false
                        )
                    }

                    // Render dynamic streaming token bubble
                    if (uiState.isStreaming && uiState.streamingText.isNotEmpty()) {
                        item {
                            ChatBubble(
                                message = Message(
                                    messageId = "streaming_placeholder",
                                    role = "assistant",
                                    content = uiState.streamingText,
                                    language = "",
                                    createdAt = System.currentTimeMillis()
                                ),
                                isStreaming = true
                            )
                        }
                    }

                    // Native Compose Typing Indicator (3 bouncing dots)
                    // Visible when sending a message and the streaming hasn't produced content yet
                    val showTyping = uiState.isSending && (!uiState.isStreaming || uiState.streamingText.isEmpty())
                    if (showTyping) {
                        item {
                            TypingIndicator(isDark = isDark)
                        }
                    }
                }
            }

            // Input Bar Row
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = if (isDark) MedSurfaceDark else MedSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isDark) MedOutlineVariantDark else MedOutlineVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isVoiceActive = uiState.isVoiceActive
                    val micBgColor = if (isVoiceActive) {
                        if (isDark) MedSecondaryContainerDark else MedSecondaryContainer
                    } else {
                        if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
                    }

                    // Voice Mic Button
                    IconButton(
                        onClick = {
                            viewModel.onEvent(ChatEvent.ToggleVoice)
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(micBgColor)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isVoiceActive) Icons.Rounded.MicNone else Icons.Rounded.Mic,
                            contentDescription = "Voice Input",
                            tint = if (isVoiceActive) {
                                if (isDark) MedSecondaryDark else MedSecondary
                            } else {
                                if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            }
                        )
                    }

                    // Message text input container (pill shape)
                    val inputBgColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(inputBgColor)
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = uiState.inputText,
                            onValueChange = { viewModel.onEvent(ChatEvent.InputChanged(it)) },
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            ),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(
                                if (isDark) MedPrimaryDark else MedPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (uiState.inputText.isEmpty()) {
                                        Text(
                                            text = "Message...",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (isDark) MedPlaceholderDark else MedPlaceholder
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )
                    }

                    val hasText = uiState.inputText.trim().isNotEmpty()
                    val sendEnabled = hasText && !uiState.isSending

                    // Send Button
                    IconButton(
                        onClick = {
                            if (hasText) {
                                viewModel.onEvent(ChatEvent.SendMessage)
                            }
                        },
                        enabled = sendEnabled,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (sendEnabled) MedPrimary else (if (isDark) MedSurfaceVariantDark else MedSurfaceVariant)
                            )
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send Message",
                            tint = if (sendEnabled) Color.White else (if (isDark) MedPlaceholderDark else MedPlaceholder)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TypingIndicator(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme()
) {
    val transition = rememberInfiniteTransition(label = "TypingTransition")

    val dot1Scale by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot1"
    )
    val dot2Scale by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot2"
    )
    val dot3Scale by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "Dot3"
    )

    Row(
        modifier = modifier
            .padding(vertical = 4.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        AIAvatar(modifier = Modifier.padding(end = 8.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isDark) MedSurfaceDark else MedSurface,
            tonalElevation = 1.dp,
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot1Scale)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot2Scale)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .scale(dot3Scale)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}
