package com.medassist.ai.presentation.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.SwipeRefreshIndicator
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.medassist.ai.R
import com.medassist.ai.domain.model.Conversation
import com.medassist.ai.presentation.components.AnimatedLottie
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.SymptomHistoryCard
import com.medassist.ai.presentation.components.LabHistoryCard
import com.medassist.ai.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StaggeredFadeIn(
    delayMillis: Int,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(delayMillis.toLong())
        visible = true
    }

    val offset by animateDpAsState(
        targetValue = if (visible) 0.dp else 32.dp,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "offset"
    )

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "alpha"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationY = offset.toPx()
                this.alpha = alpha
            }
    ) {
        content()
    }
}

@Composable
fun SequenceFadeIn(
    index: Int,
    baseDelay: Int = 100,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay((baseDelay + index * 50).toLong())
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing),
        label = "alpha"
    )

    Box(
        modifier = Modifier.graphicsLayer { this.alpha = alpha }
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToSymptomInput: () -> Unit,
    onNavigateToLabUpload: () -> Unit,
    onNavigateToChat: (String?) -> Unit,
    onNavigateToSymptomResult: (String) -> Unit,
    onNavigateToLabResult: (String) -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToDietSuggestion: () -> Unit = {},
    onNavigateToDietTracker: () -> Unit = {},
    onNavigateToMedicationReminder: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is HomeEffect.NavigateToSymptom -> {
                    if (effect.checkId != null) {
                        onNavigateToSymptomResult(effect.checkId)
                    } else {
                        onNavigateToSymptomInput()
                    }
                }
                is HomeEffect.NavigateToLab -> {
                    if (effect.reportId != null) {
                        onNavigateToLabResult(effect.reportId)
                    } else {
                        onNavigateToLabUpload()
                    }
                }
                is HomeEffect.NavigateToChat -> {
                    onNavigateToChat(effect.conversationId)
                }
            }
        }
    }

    com.medassist.ai.presentation.components.AmbientBackground {
        Scaffold(
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            "MedAssist AI",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnBackgroundDark else MedOnBackground
                        )
                    },
                    actions = {
                        IconButton(onClick = onNavigateToSettings) {
                            Icon(
                                imageVector = MedIcons.Settings,
                                contentDescription = "Settings",
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        }
                        IconButton(onClick = onNavigateToProfile) {
                            Icon(
                                imageVector = MedIcons.Profile,
                                contentDescription = "Profile",
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
        SwipeRefresh(
            state = rememberSwipeRefreshState(isRefreshing = uiState.isRefreshing),
            onRefresh = { viewModel.onEvent(HomeEvent.Refresh) },
            indicator = { state, trigger ->
                SwipeRefreshIndicator(
                    state = state,
                    refreshTriggerDistance = trigger,
                    scale = true,
                    contentColor = MedPrimary,
                    backgroundColor = if (isDark) MedSurfaceDark else MedSurface
                )
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Greeting & Health Tip Header
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = uiState.greetingText,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnBackgroundDark else MedOnBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = uiState.healthTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                    }
                }

                // Quick Action Cards
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Medical Tools",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) MedOnBackgroundDark else MedOnBackground
                            ),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )

                        val configuration = LocalConfiguration.current
                        val screenWidth = configuration.screenWidthDp.dp
                        val cardWidth = (screenWidth - 40.dp) / 2.5f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StaggeredFadeIn(delayMillis = 100) {
                                QuickActionCard(
                                    title = "Symptom Checker",
                                    subtitle = "Analyze symptoms & check urgency levels",
                                    icon = MedIcons.Symptoms,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF0046A8), Color(0xFF0D1B2E))) else GradientSymptom,
                                    cardWidth = cardWidth,
                                    onClick = { viewModel.onEvent(HomeEvent.NavigateToSymptom(null)) }
                                )
                            }

                            StaggeredFadeIn(delayMillis = 150) {
                                QuickActionCard(
                                    title = "Lab Report",
                                    subtitle = "Upload & check key biomarker ranges",
                                    icon = MedIcons.LabReport,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF00504A), Color(0xFF0D1B2E))) else GradientLab,
                                    cardWidth = cardWidth,
                                    onClick = { viewModel.onEvent(HomeEvent.NavigateToLab(null)) }
                                )
                            }

                            StaggeredFadeIn(delayMillis = 200) {
                                QuickActionCard(
                                    title = "AI Chat",
                                    subtitle = "Consult our secure medical assistant",
                                    icon = MedIcons.Chat,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF381E72), Color(0xFF0D1B2E))) else GradientChat,
                                    cardWidth = cardWidth,
                                    onClick = { viewModel.onEvent(HomeEvent.NavigateToChat(null)) }
                                )
                            }
                        }
                    }
                }

                // Premium Care Features
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Premium Care Tools",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) MedOnBackgroundDark else MedOnBackground
                            ),
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                        )

                        val configuration = LocalConfiguration.current
                        val screenWidth = configuration.screenWidthDp.dp
                        val cardWidth = (screenWidth - 40.dp) / 2.5f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StaggeredFadeIn(delayMillis = 100) {
                                QuickActionCard(
                                    title = "Analytics",
                                    subtitle = "Track health charts over time",
                                    icon = MedIcons.Analyze,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF381E72), Color(0xFF0D1B2E))) else GradientChat,
                                    cardWidth = cardWidth,
                                    onClick = onNavigateToAnalytics
                                )
                            }

                            StaggeredFadeIn(delayMillis = 150) {
                                QuickActionCard(
                                    title = "Diet Guide",
                                    subtitle = "Foods to intake & avoid",
                                    icon = MedIcons.AISource,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF00504A), Color(0xFF0D1B2E))) else GradientLab,
                                    cardWidth = cardWidth,
                                    onClick = onNavigateToDietSuggestion
                                )
                            }

                            StaggeredFadeIn(delayMillis = 200) {
                                QuickActionCard(
                                    title = "Diet Tracker",
                                    subtitle = "Log daily macro & water intake",
                                    icon = MedIcons.Upload,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF0046A8), Color(0xFF0D1B2E))) else GradientSymptom,
                                    cardWidth = cardWidth,
                                    onClick = onNavigateToDietTracker
                                )
                            }

                            StaggeredFadeIn(delayMillis = 250) {
                                QuickActionCard(
                                    title = "Meds Reminder",
                                    subtitle = "Prescription alerts scheduler",
                                    icon = MedIcons.Notification,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFF6C3DD9), Color(0xFF9B72EF))) else GradientChat,
                                    cardWidth = cardWidth,
                                    onClick = onNavigateToMedicationReminder
                                )
                            }

                            StaggeredFadeIn(delayMillis = 300) {
                                QuickActionCard(
                                    title = "Alerts feed",
                                    subtitle = "View alarm logs & health notifications",
                                    icon = MedIcons.Notification,
                                    gradient = if (isDark) Brush.linearGradient(listOf(Color(0xFFDC2626), Color(0xFF7F1D1D))) else GradientSymptom,
                                    cardWidth = cardWidth,
                                    onClick = onNavigateToNotifications
                                )
                            }
                        }
                    }
                }

                // Recent Symptom Checks
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Recent Symptom Analysis",
                            isDark = isDark,
                            onViewAllClick = onNavigateToHistory
                        )

                        if (uiState.recentSymptomChecks.isEmpty()) {
                            EmptySectionCard(
                                rawResId = R.raw.empty_symptoms,
                                fallbackIcon = MedIcons.Symptoms,
                                title = "No Symptom Checks Yet",
                                description = "Describe your symptoms to check potential conditions instantly.",
                                isDark = isDark
                            )
                        } else {
                            uiState.recentSymptomChecks.forEachIndexed { index, check ->
                                SequenceFadeIn(index = index) {
                                    SymptomHistoryCard(
                                        check = check,
                                        onClick = { viewModel.onEvent(HomeEvent.NavigateToSymptom(check.checkId)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Lab Reports
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Recent Lab Reports",
                            isDark = isDark,
                            onViewAllClick = onNavigateToHistory
                        )

                        if (uiState.recentLabReports.isEmpty()) {
                            EmptySectionCard(
                                rawResId = R.raw.empty_lab,
                                fallbackIcon = MedIcons.LabReport,
                                title = "No Lab Reports Analyzed",
                                description = "Upload a PDF or photo of your report to dissect biomarker ranges.",
                                isDark = isDark
                            )
                        } else {
                            uiState.recentLabReports.forEachIndexed { index, report ->
                                SequenceFadeIn(index = index) {
                                    LabHistoryCard(
                                        report = report,
                                        onClick = { viewModel.onEvent(HomeEvent.NavigateToLab(report.reportId)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Recent Consultations / Chat Promo
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Recent Consultations",
                            isDark = isDark,
                            onViewAllClick = onNavigateToHistory
                        )

                        if (uiState.recentChats.isEmpty()) {
                            AIChatPromoCard(
                                isDark = isDark,
                                onClick = { viewModel.onEvent(HomeEvent.NavigateToChat(null)) }
                            )
                        } else {
                            uiState.recentChats.forEachIndexed { index, conversation ->
                                SequenceFadeIn(index = index) {
                                    ChatHistoryCard(
                                        conversation = conversation,
                                        isDark = isDark,
                                        onClick = { viewModel.onEvent(HomeEvent.NavigateToChat(conversation.conversationId)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: Brush,
    cardWidth: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    Box(
        modifier = Modifier
            .width(cardWidth)
            .height(108.dp)
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (isDark) Color.Transparent else Color(0x1A0C6CF2),
                spotColor = if (isDark) Color.Transparent else Color(0x1A0C6CF2)
            )
            .background(gradient, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
            
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.75f)),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    isDark: Boolean,
    onViewAllClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = if (isDark) MedOnBackgroundDark else MedOnBackground
            )
        )
        TextButton(
            onClick = onViewAllClick,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            modifier = Modifier.height(32.dp)
        ) {
            Text(
                text = "View All",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MedPrimary
            )
        }
    }
}

@Composable
fun ChatHistoryCard(conversation: Conversation, isDark: Boolean, onClick: () -> Unit) {
    MedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = (if (isDark) MedPrimaryDark else MedPrimary).copy(alpha = 0.15f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MedIcons.Chat,
                    contentDescription = null,
                    tint = if (isDark) MedPrimaryDark else MedPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conversation.title ?: "AI Consultation",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatTimestampString(conversation.updatedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open Chat",
                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EmptySectionCard(
    rawResId: Int,
    fallbackIcon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    isDark: Boolean
) {
    MedCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AnimatedLottie(
                resId = rawResId,
                fallbackIcon = fallbackIcon,
                modifier = Modifier.size(100.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun AIChatPromoCard(isDark: Boolean, onClick: () -> Unit) {
    val promoBrush = if (isDark) GradientHeroDark else GradientChat
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(promoBrush)
            .clickable(onClick = onClick)
            .padding(20.dp)
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Consult Your AI Doctor",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Icon(
                    imageVector = MedIcons.AISparkle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Have questions about your health, lab results, or symptoms? Start a secure consultation with MedAssist AI.",
                style = MaterialTheme.typography.bodyMedium.copy(color = Color.White.copy(alpha = 0.9f))
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = MedPrimary
                ),
                shape = RoundedCornerShape(100.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(
                    text = "Start Chatting",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

private fun formatTimestampString(dateString: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        val date = parser.parse(dateString) ?: return dateString
        val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        formatter.format(date)
    } catch (e: Exception) {
        dateString
    }
}
