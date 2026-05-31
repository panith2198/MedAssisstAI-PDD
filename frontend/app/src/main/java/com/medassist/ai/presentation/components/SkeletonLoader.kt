package com.medassist.ai.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.*

// Core shimmer skeleton box
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val baseColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant

    val transition = rememberInfiniteTransition(label = "shimmer")
    val shimmerOffset by transition.animateFloat(
        initialValue = -1000f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        baseColor,
                        baseColor.copy(alpha = 0.4f),
                        baseColor
                    ),
                    startX = shimmerOffset,
                    endX = shimmerOffset + 600f
                )
            )
    )
}

// Symptom Card Skeleton: 3 lines + 2 chips
@Composable
fun SymptomCardSkeleton() {
    MedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            SkeletonBox(modifier = Modifier.fillMaxWidth().height(20.dp))
            Spacer(modifier = Modifier.height(8.dp))
            SkeletonBox(modifier = Modifier.fillMaxWidth(0.6f).height(14.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkeletonBox(modifier = Modifier.width(80.dp).height(28.dp), shape = RoundedCornerShape(100.dp))
                SkeletonBox(modifier = Modifier.width(60.dp).height(28.dp), shape = RoundedCornerShape(100.dp))
            }
        }
    }
}

// Lab Report Card Skeleton: icon + 2 lines
@Composable
fun LabReportCardSkeleton() {
    MedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.7f).height(18.dp))
                Spacer(modifier = Modifier.height(6.dp))
                SkeletonBox(modifier = Modifier.fillMaxWidth(0.4f).height(12.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            SkeletonBox(modifier = Modifier.size(36.dp), shape = CircleShape)
        }
    }
}

// Chat Message Skeleton: bubble shapes
@Composable
fun ChatMessageSkeleton(isUser: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            SkeletonBox(
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(32.dp),
                shape = CircleShape
            )
        }
        Column(
            modifier = Modifier.widthIn(max = 280.dp),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(if (isUser) 180.dp else 240.dp)
                    .height(60.dp),
                shape = if (isUser) ChatBubbleUserShape else ChatBubbleAssistantShape
            )
            Spacer(modifier = Modifier.height(4.dp))
            SkeletonBox(
                modifier = Modifier
                    .width(48.dp)
                    .height(10.dp)
            )
        }
    }
}

// Biomarker Row Skeleton
@Composable
fun BiomarkerRowSkeleton() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SkeletonBox(modifier = Modifier.width(120.dp).height(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            SkeletonBox(modifier = Modifier.width(80.dp).height(12.dp))
        }
        Spacer(modifier = Modifier.width(16.dp))
        SkeletonBox(modifier = Modifier.width(100.dp).height(8.dp), shape = RoundedCornerShape(4.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            SkeletonBox(modifier = Modifier.width(40.dp).height(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            SkeletonBox(modifier = Modifier.width(60.dp).height(24.dp), shape = RoundedCornerShape(4.dp))
        }
    }
}

// Biomarker Table Skeleton: 5 rows with dividers
@Composable
fun BiomarkerTableSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        repeat(5) { index ->
            BiomarkerRowSkeleton()
            if (index < 4) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}
