package com.medassist.ai.presentation.history

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.SwipeRefreshIndicator
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import com.medassist.ai.domain.model.Conversation
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.model.SymptomCheck
import com.medassist.ai.domain.model.UrgencyLevel
import com.medassist.ai.presentation.components.AIAvatar
import com.medassist.ai.presentation.components.ErrorState
import com.medassist.ai.presentation.components.ErrorType
import com.medassist.ai.presentation.components.LabHistoryCard
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.SymptomHistoryCard
import com.medassist.ai.presentation.components.UrgencyBadge
import com.medassist.ai.presentation.components.UrgencyBadgeSize
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onNavigateToSymptomResult: (String) -> Unit,
    onNavigateToLabResult: (String) -> Unit,
    onNavigateToChat: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedTab = uiState.selectedTab
    var isSearchActive by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    
    val snackbarHostState = remember { SnackbarHostState() }

    // Collect Effects from ViewModel
    LaunchedEffect(viewModel.effects) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is HistoryEffect.ShowUndoSnackbar -> {
                    val result = snackbarHostState.showSnackbar(
                        message = effect.message,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onEvent(HistoryEvent.UndoDelete(effect.itemId, effect.type))
                    }
                }
                is HistoryEffect.ShowMessage -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(modifier = Modifier.background(if (isDark) MedBackgroundDark else MedBackground)) {
                AnimatedContent(
                    targetState = isSearchActive,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(200))
                    },
                    label = "TopAppBarSearchTransition"
                ) { active ->
                    if (active) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(if (isDark) MedSurfaceDark else MedSurface)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                isSearchActive = false
                                viewModel.onEvent(HistoryEvent.SearchQueryChanged(""))
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                            }
                            TextField(
                                value = uiState.searchQuery,
                                onValueChange = { viewModel.onEvent(HistoryEvent.SearchQueryChanged(it)) },
                                placeholder = { Text("Search symptom logs or labs...") },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onEvent(HistoryEvent.SearchQueryChanged("")) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        CenterAlignedTopAppBar(
                            title = {
                                Text(
                                    text = "History Logs",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                )
                            },
                            actions = {
                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search",
                                        tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                                    )
                                }
                                var showClearConfirmation by remember { mutableStateOf(false) }
                                val currentTabName = when (selectedTab) {
                                    0 -> "symptoms"
                                    1 -> "lab reports"
                                    else -> "chats"
                                }
                                IconButton(onClick = { showClearConfirmation = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Clear all",
                                        tint = UrgencyEmergency
                                    )
                                }
                                if (showClearConfirmation) {
                                    AlertDialog(
                                        onDismissRequest = { showClearConfirmation = false },
                                        title = {
                                            Text(
                                                text = "Clear All $currentTabName?",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                            )
                                        },
                                        text = {
                                            Text(
                                                text = "Are you sure you want to permanently clear all items in your $currentTabName history? This cannot be undone.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                            )
                                        },
                                        containerColor = if (isDark) MedSurfaceDark else MedSurface,
                                        titleContentColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                        textContentColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        tonalElevation = 6.dp,
                                        confirmButton = {
                                            TextButton(
                                                onClick = {
                                                    showClearConfirmation = false
                                                    val type = when (selectedTab) {
                                                        0 -> "symptom"
                                                        1 -> "lab"
                                                        else -> "chat"
                                                    }
                                                    viewModel.onEvent(HistoryEvent.ClearAll(type))
                                                }
                                            ) {
                                                Text(
                                                    text = "Clear All",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                                                )
                                            }
                                        },
                                        dismissButton = {
                                            TextButton(onClick = { showClearConfirmation = false }) {
                                                Text(
                                                    text = "Cancel",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isDark) MedPrimaryDark else MedPrimary
                                                )
                                            }
                                        }
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                containerColor = if (isDark) MedBackgroundDark else MedBackground
                            )
                        )
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = if (isDark) MedBackgroundDark else MedBackground,
                    contentColor = MedPrimary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                height = 3.dp,
                                color = MedPrimary
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant) }
                ) {
                    val tabData = listOf(
                        Triple("Symptoms", MedIcons.Symptoms, 0),
                        Triple("Lab Reports", MedIcons.LabReport, 1),
                        Triple("Chats", MedIcons.Chat, 2)
                    )
                    tabData.forEach { (title, icon, idx) ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { viewModel.onEvent(HistoryEvent.TabChanged(idx)) },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (selectedTab == idx) MedPrimary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
                                    )
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (selectedTab == idx) MedPrimary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
                                    )
                                }
                            }
                        )
                    }
                }
            }
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Scrollable Filters Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val hasDateFilter = uiState.startDate != null
                val dateFilterLabel = if (hasDateFilter) {
                    val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                    val startStr = sdf.format(Date(uiState.startDate!!))
                    val endStr = uiState.endDate?.let { sdf.format(Date(it)) }
                    if (endStr != null) "$startStr - $endStr" else startStr
                } else {
                    "All Time"
                }

                FilterChip(
                    selected = hasDateFilter,
                    onClick = { showDatePicker = true },
                    label = { Text(dateFilterLabel) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (hasDateFilter) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear filter",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        viewModel.onEvent(HistoryEvent.DateRangeSelected(null, null))
                                    }
                            )
                        }
                    } else null
                )

                val menuBgColor = if (isDark) MedSurfaceDark else MedSurface
                val menuBorderColor = if (isDark) MedOutlineDark else MedOutlineVariant
                val menuItemColors = MenuDefaults.itemColors(
                    textColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    leadingIconColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                    trailingIconColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )

                // 2. Year Filter Chip
                var showYearMenu by remember { mutableStateOf(false) }
                val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                val yearsList = listOf(currentYear, currentYear - 1, currentYear - 2)
                Box {
                    FilterChip(
                        selected = uiState.selectedYear != null,
                        onClick = { showYearMenu = true },
                        label = { Text(uiState.selectedYear?.toString() ?: "Year") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    DropdownMenu(
                        expanded = showYearMenu,
                        onDismissRequest = { showYearMenu = false },
                        modifier = Modifier
                            .background(menuBgColor)
                            .border(1.dp, menuBorderColor, RoundedCornerShape(8.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Years") },
                            onClick = {
                                viewModel.onEvent(HistoryEvent.FilterByYear(null))
                                showYearMenu = false
                            },
                            colors = menuItemColors
                        )
                        yearsList.forEach { yr ->
                            DropdownMenuItem(
                                text = { Text(yr.toString()) },
                                onClick = {
                                    viewModel.onEvent(HistoryEvent.FilterByYear(yr))
                                    showYearMenu = false
                                },
                                colors = menuItemColors
                            )
                        }
                    }
                }

                // 3. Month Filter Chip
                var showMonthMenu by remember { mutableStateOf(false) }
                val monthsList = listOf(
                    1 to "Jan", 2 to "Feb", 3 to "Mar", 4 to "Apr",
                    5 to "May", 6 to "Jun", 7 to "Jul", 8 to "Aug",
                    9 to "Sep", 10 to "Oct", 11 to "Nov", 12 to "Dec"
                )
                val selectedMonthName = uiState.selectedMonth?.let { m -> monthsList.firstOrNull { it.first == m }?.second }
                Box {
                    FilterChip(
                        selected = uiState.selectedMonth != null,
                        onClick = { showMonthMenu = true },
                        label = { Text(selectedMonthName ?: "Month") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                    DropdownMenu(
                        expanded = showMonthMenu,
                        onDismissRequest = { showMonthMenu = false },
                        modifier = Modifier
                            .background(menuBgColor)
                            .border(1.dp, menuBorderColor, RoundedCornerShape(8.dp))
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Months") },
                            onClick = {
                                viewModel.onEvent(HistoryEvent.FilterByMonth(null))
                                showMonthMenu = false
                            },
                            colors = menuItemColors
                        )
                        monthsList.forEach { (mVal, mName) ->
                            DropdownMenuItem(
                                text = { Text(mName) },
                                onClick = {
                                    viewModel.onEvent(HistoryEvent.FilterByMonth(mVal))
                                    showMonthMenu = false
                                },
                                colors = menuItemColors
                            )
                        }
                    }
                }

                // 4. Urgency (Tab 0) or Status (Tab 1) Filter Chip
                if (selectedTab == 0) {
                    var showUrgencyMenu by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = uiState.selectedUrgency != null,
                            onClick = { showUrgencyMenu = true },
                            label = { Text(uiState.selectedUrgency?.name ?: "Urgency") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = showUrgencyMenu,
                            onDismissRequest = { showUrgencyMenu = false },
                            modifier = Modifier
                                .background(menuBgColor)
                                .border(1.dp, menuBorderColor, RoundedCornerShape(8.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Urgency") },
                                onClick = {
                                    viewModel.onEvent(HistoryEvent.FilterByUrgency(null))
                                    showUrgencyMenu = false
                                },
                                colors = menuItemColors
                            )
                            UrgencyLevel.values().forEach { urg ->
                                DropdownMenuItem(
                                    text = { Text(urg.name) },
                                    onClick = {
                                        viewModel.onEvent(HistoryEvent.FilterByUrgency(urg))
                                        showUrgencyMenu = false
                                    },
                                    colors = menuItemColors
                                )
                            }
                        }
                    }
                } else if (selectedTab == 1) {
                    var showStatusMenu by remember { mutableStateOf(false) }
                    val statusList = listOf("completed", "pending", "failed")
                    Box {
                        FilterChip(
                            selected = uiState.selectedStatus != null,
                            onClick = { showStatusMenu = true },
                            label = { Text(uiState.selectedStatus?.replaceFirstChar { it.uppercase() } ?: "Status") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                        DropdownMenu(
                            expanded = showStatusMenu,
                            onDismissRequest = { showStatusMenu = false },
                            modifier = Modifier
                                .background(menuBgColor)
                                .border(1.dp, menuBorderColor, RoundedCornerShape(8.dp))
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Status") },
                                onClick = {
                                    viewModel.onEvent(HistoryEvent.FilterByStatus(null))
                                    showStatusMenu = false
                                },
                                colors = menuItemColors
                            )
                            statusList.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.replaceFirstChar { it.uppercase() }) },
                                    onClick = {
                                        viewModel.onEvent(HistoryEvent.FilterByStatus(st))
                                        showStatusMenu = false
                                    },
                                    colors = menuItemColors
                                )
                            }
                        }
                    }
                }

                // 5. Reset Filters Chip
                val hasAnyFilterActive = hasDateFilter || uiState.selectedYear != null ||
                        uiState.selectedMonth != null || uiState.selectedUrgency != null ||
                        uiState.selectedStatus != null
                if (hasAnyFilterActive) {
                    IconButton(
                        onClick = { viewModel.onEvent(HistoryEvent.ResetFilters) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAltOff,
                            contentDescription = "Clear all filters",
                            tint = MedPrimary
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (uiState.isLoading && uiState.symptoms.isEmpty() && uiState.reports.isEmpty() && uiState.chats.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MedPrimary)
                    }
                } else {
                    when (selectedTab) {
                        0 -> SymptomHistoryTab(
                            checks = uiState.symptoms,
                            isLoading = uiState.isRefreshing,
                            onClick = onNavigateToSymptomResult,
                            onDelete = { viewModel.onEvent(HistoryEvent.DeleteItem(it, "symptom")) },
                            onShare = { check ->
                                shareHistoryItem(
                                    context = context,
                                    subject = "Symptom Checker Result",
                                    body = "Symptom Assessment:\nSymptom Input: ${check.text}\nUrgency: ${check.urgency.name}\nAdvice: ${check.advice}"
                                )
                            },
                            onRefresh = { viewModel.onEvent(HistoryEvent.Refresh) }
                        )
                        1 -> LabReportHistoryTab(
                            reports = uiState.reports,
                            isLoading = uiState.isRefreshing,
                            onClick = onNavigateToLabResult,
                            onDelete = { viewModel.onEvent(HistoryEvent.DeleteItem(it, "lab")) },
                            onShare = { report ->
                                shareHistoryItem(
                                    context = context,
                                    subject = "Lab Report Analysis",
                                    body = "Lab Analysis:\nFile: ${report.fileName}\nProvider: ${report.labName ?: "Unknown"}\nDate: ${report.reportDate ?: "Unknown"}"
                                )
                            },
                            onRefresh = { viewModel.onEvent(HistoryEvent.Refresh) }
                        )
                        2 -> ChatHistoryTab(
                            conversations = uiState.chats,
                            isLoading = uiState.isRefreshing,
                            isDark = isDark,
                            onClick = onNavigateToChat,
                            onDelete = { viewModel.onEvent(HistoryEvent.DeleteItem(it, "chat")) },
                            onShare = { chat ->
                                shareHistoryItem(
                                    context = context,
                                    subject = "AI Chat Session",
                                    body = "AI Consultation: ${chat.title ?: "General Chat"}\nCreated: ${chat.createdAt}"
                                )
                            },
                            onRefresh = { viewModel.onEvent(HistoryEvent.Refresh) }
                        )
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        DateRangePickerDialog(
            initialSelectedStartDateMillis = uiState.startDate,
            initialSelectedEndDateMillis = uiState.endDate,
            onDismissRequest = { showDatePicker = false },
            onConfirm = { start, end ->
                showDatePicker = false
                viewModel.onEvent(HistoryEvent.DateRangeSelected(start, end))
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerDialog(
    initialSelectedStartDateMillis: Long?,
    initialSelectedEndDateMillis: Long?,
    onDismissRequest: () -> Unit,
    onConfirm: (Long?, Long?) -> Unit
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialSelectedStartDateMillis,
        initialSelectedEndDateMillis = initialSelectedEndDateMillis
    )
    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                onConfirm(state.selectedStartDateMillis, state.selectedEndDateMillis)
            }) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        }
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = "Select Date Range",
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold
                )
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
fun SwipeToRevealItem(
    onDelete: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val maxOffset = -140.dp
    val maxOffsetPx = with(density) { maxOffset.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .background(if (isDark) MedBackgroundDark else MedBackground)
    ) {
        // Actions background row
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(140.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Share Button
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .background(MedSecondary)
                    .clickable {
                        scope.launch { offset.animateTo(0f) }
                        onShare()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Delete Button
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(1f)
                    .background(UrgencyEmergency)
                    .clickable {
                        scope.launch { offset.animateTo(0f) }
                        onDelete()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Foreground Content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(if (isDark) MedBackgroundDark else MedBackground)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offset.value < maxOffsetPx / 2f) {
                                    offset.animateTo(maxOffsetPx, spring(stiffness = Spring.StiffnessMedium))
                                } else {
                                    offset.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onHorizontalDrag = { change: PointerInputChange, dragAmount: Float ->
                            val newOffset = (offset.value + dragAmount).coerceIn(maxOffsetPx, 0f)
                            scope.launch {
                                offset.snapTo(newOffset)
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

@Composable
fun SymptomHistoryTab(
    checks: List<SymptomCheck>,
    isLoading: Boolean,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onShare: (SymptomCheck) -> Unit,
    onRefresh: () -> Unit
) {
    SwipeRefresh(
        state = rememberSwipeRefreshState(isRefreshing = isLoading),
        onRefresh = onRefresh,
        indicator = { state, trigger ->
            SwipeRefreshIndicator(
                state = state,
                refreshTriggerDistance = trigger,
                contentColor = MedPrimary
            )
        }
    ) {
        if (checks.isEmpty()) {
            ErrorState(
                message = "No symptom logs match your filter criteria.",
                onRetry = onRefresh,
                type = ErrorType.EmptyState,
                emptyFeature = "symptoms"
            )
        } else {
            val groupedChecks = remember(checks) {
                checks.groupBy { getMonthYearString(it.timestamp) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedChecks.forEach { (monthYear, checkList) ->
                    item(key = "header_symptom_$monthYear") {
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MedPrimary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(checkList, key = { it.checkId }) { check ->
                        SwipeToRevealItem(
                            onDelete = { onDelete(check.checkId) },
                            onShare = { onShare(check) }
                        ) {
                            SymptomHistoryCard(
                                check = check,
                                onClick = { onClick(check.checkId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LabReportHistoryTab(
    reports: List<LabReport>,
    isLoading: Boolean,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onShare: (LabReport) -> Unit,
    onRefresh: () -> Unit
) {
    SwipeRefresh(
        state = rememberSwipeRefreshState(isRefreshing = isLoading),
        onRefresh = onRefresh,
        indicator = { state, trigger ->
            SwipeRefreshIndicator(
                state = state,
                refreshTriggerDistance = trigger,
                contentColor = MedPrimary
            )
        }
    ) {
        if (reports.isEmpty()) {
            ErrorState(
                message = "No lab reports match your filter criteria.",
                onRetry = onRefresh,
                type = ErrorType.EmptyState,
                emptyFeature = "lab"
            )
        } else {
            val groupedReports = remember(reports) {
                reports.groupBy { getMonthYearString(it.timestamp) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedReports.forEach { (monthYear, reportList) ->
                    item(key = "header_lab_$monthYear") {
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MedPrimary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(reportList, key = { report -> report.reportId }) { report ->
                        SwipeToRevealItem(
                            onDelete = { onDelete(report.reportId) },
                            onShare = { onShare(report) }
                        ) {
                            LabHistoryCard(
                                report = report,
                                onClick = { onClick(report.reportId) },
                                onDeleteClick = null // Managed by swipe actions
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatHistoryTab(
    conversations: List<Conversation>,
    isLoading: Boolean,
    isDark: Boolean,
    onClick: (String) -> Unit,
    onDelete: (String) -> Unit,
    onShare: (Conversation) -> Unit,
    onRefresh: () -> Unit
) {
    SwipeRefresh(
        state = rememberSwipeRefreshState(isRefreshing = isLoading),
        onRefresh = onRefresh,
        indicator = { state, trigger ->
            SwipeRefreshIndicator(
                state = state,
                refreshTriggerDistance = trigger,
                contentColor = MedPrimary
            )
        }
    ) {
        if (conversations.isEmpty()) {
            ErrorState(
                message = "No active chat consultations match your filter criteria.",
                onRetry = onRefresh,
                type = ErrorType.EmptyState,
                emptyFeature = "chat"
            )
        } else {
            val groupedChats = remember(conversations) {
                conversations.groupBy { getMonthYearString(getConversationTimestamp(it.updatedAt)) }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                groupedChats.forEach { (monthYear, chatList) ->
                    item(key = "header_chat_$monthYear") {
                        Text(
                            text = monthYear,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MedPrimary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    items(chatList, key = { it.conversationId }) { conversation ->
                        SwipeToRevealItem(
                            onDelete = { onDelete(conversation.conversationId) },
                            onShare = { onShare(conversation) }
                        ) {
                            MedCard(
                                onClick = { onClick(conversation.conversationId) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AIAvatar(modifier = Modifier.align(Alignment.CenterVertically))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = conversation.title ?: "AI Consultation",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = formatTimestampString(conversation.updatedAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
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

private fun getMonthYearString(timestamp: Long): String {
    return try {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        sdf.format(Date(timestamp))
    } catch (e: Exception) {
        "Unknown Date"
    }
}

private fun getConversationTimestamp(updatedAt: String): Long {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
        parser.parse(updatedAt)?.time ?: 0L
    } catch (e: Exception) {
        0L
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

private fun shareHistoryItem(context: Context, subject: String, body: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    context.startActivity(Intent.createChooser(shareIntent, "Share History Record"))
}
