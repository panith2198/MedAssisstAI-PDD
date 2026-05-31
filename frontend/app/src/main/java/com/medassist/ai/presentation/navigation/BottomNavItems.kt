package com.medassist.ai.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubble
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Science
import androidx.compose.ui.graphics.vector.ImageVector

data class BottomNavItem(
    val label: String,
    val route: String,
    val unselectedIcon: ImageVector,
    val selectedIcon: ImageVector,
    val contentDescription: String
)

val BottomNavItems = listOf(
    BottomNavItem(
        label = "Home",
        route = NavRoutes.Home.route,
        unselectedIcon = Icons.Outlined.Home,
        selectedIcon = Icons.Rounded.Home,
        contentDescription = "Navigate to Home"
    ),
    BottomNavItem(
        label = "Symptoms",
        route = NavRoutes.SymptomInput.route,
        unselectedIcon = Icons.Outlined.MonitorHeart,
        selectedIcon = Icons.Rounded.MonitorHeart,
        contentDescription = "Navigate to Symptom Checker"
    ),
    BottomNavItem(
        label = "Lab",
        route = NavRoutes.LabUpload.route,
        unselectedIcon = Icons.Outlined.Science,
        selectedIcon = Icons.Rounded.Science,
        contentDescription = "Navigate to Lab Reports"
    ),
    BottomNavItem(
        label = "Chat",
        route = NavRoutes.Chat.route,
        unselectedIcon = Icons.Outlined.ChatBubble,
        selectedIcon = Icons.Rounded.ChatBubble,
        contentDescription = "Navigate to AI Assistant Chat"
    ),
    BottomNavItem(
        label = "History",
        route = NavRoutes.History.route,
        unselectedIcon = Icons.Outlined.History,
        selectedIcon = Icons.Rounded.History,
        contentDescription = "Navigate to History"
    )
)
