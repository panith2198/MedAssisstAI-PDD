package com.medassist.ai.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: androidx.compose.foundation.layout.Arrangement.Horizontal = androidx.compose.foundation.layout.Arrangement.Start,
    verticalArrangement: androidx.compose.foundation.layout.Arrangement.Vertical = androidx.compose.foundation.layout.Arrangement.Top,
    content: @Composable () -> Unit
) {
    // Basic FlowRow layout using standard stable Compose Layout API
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val layoutWidth = constraints.maxWidth
        val lines = mutableListOf<List<Placeable>>()
        var currentLine = mutableListOf<Placeable>()
        var currentLineWidth = 0
        
        // Use 8.dp as default gap if not specified or extract gap from arrangements
        val hGapPx = 8.dp.roundToPx()
        val vGapPx = 8.dp.roundToPx()

        for (placeable in placeables) {
            val requiredWidth = placeable.width + if (currentLine.isEmpty()) 0 else hGapPx
            if (currentLineWidth + requiredWidth > layoutWidth && currentLine.isNotEmpty()) {
                lines.add(currentLine)
                currentLine = mutableListOf()
                currentLineWidth = 0
            }
            currentLine.add(placeable)
            currentLineWidth += placeable.width + hGapPx
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }

        var totalHeight = 0
        val lineHeights = lines.map { line ->
            val height = line.maxOfOrNull { it.height } ?: 0
            totalHeight += height + vGapPx
            height
        }
        if (totalHeight > 0) totalHeight -= vGapPx

        layout(layoutWidth, totalHeight.coerceIn(constraints.minHeight, constraints.maxHeight)) {
            var currentY = 0
            lines.forEachIndexed { index, line ->
                var currentX = 0
                val lineHeight = lineHeights[index]
                line.forEach { placeable ->
                    placeable.placeRelative(currentX, currentY + (lineHeight - placeable.height) / 2)
                    currentX += placeable.width + hGapPx
                }
                currentY += lineHeight + vGapPx
            }
        }
    }
}
