package com.medassist.ai.presentation.components

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.medassist.ai.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedAssistTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBackClick: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val isScrolled = scrollBehavior?.state?.overlappedFraction ?: 0f > 0f
    val borderColor = if (isDark) MedOutlineVariantDark else MedOutlineVariant
    val borderStrokeWidth = 1.dp

    val topBarModifier = if (isScrolled) {
        modifier.drawWithContent {
            drawContent()
            val strokeWidthPx = borderStrokeWidth.toPx()
            drawRect(
                color = borderColor,
                topLeft = Offset(0f, size.height - strokeWidthPx),
                size = size.copy(height = strokeWidthPx)
            )
        }
    } else {
        modifier
    }

    CenterAlignedTopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        navigationIcon = {
            onBackClick?.let {
                IconButton(onClick = it) {
                    Icon(
                        imageVector = MedIcons.Back,
                        contentDescription = "Navigate back"
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = if (isDark) MedSurfaceDark.copy(alpha = 0.92f) else MedSurface.copy(alpha = 0.92f),
            titleContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground,
            navigationIconContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground,
            actionIconContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground
        ),
        scrollBehavior = scrollBehavior,
        modifier = topBarModifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedLargeTopBar(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val isScrolled = scrollBehavior?.state?.overlappedFraction ?: 0f > 0f
    val borderColor = if (isDark) MedOutlineVariantDark else MedOutlineVariant
    val borderStrokeWidth = 1.dp

    val topBarModifier = if (isScrolled) {
        modifier.drawWithContent {
            drawContent()
            val strokeWidthPx = borderStrokeWidth.toPx()
            drawRect(
                color = borderColor,
                topLeft = Offset(0f, size.height - strokeWidthPx),
                size = size.copy(height = strokeWidthPx)
            )
        }
    } else {
        modifier
    }

    LargeTopAppBar(
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        navigationIcon = {
            onBack?.let {
                IconButton(onClick = it) {
                    Icon(
                        imageVector = MedIcons.Back,
                        contentDescription = "Navigate back"
                    )
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.largeTopAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = if (isDark) MedSurfaceDark.copy(alpha = 0.92f) else MedSurface.copy(alpha = 0.92f),
            titleContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground,
            navigationIconContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground,
            actionIconContentColor = if (isDark) MedOnBackgroundDark else MedOnBackground
        ),
        scrollBehavior = scrollBehavior,
        modifier = topBarModifier
    )
}
