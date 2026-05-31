package com.medassist.ai.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.MedSurface

@Composable
fun MedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val cardModifier = modifier
        .fillMaxWidth()
        .shadow(elevation = 1.dp, shape = shape, ambientColor = Color(0x100C6CF2))

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            modifier = cardModifier
        ) {
            Column(modifier = Modifier.padding(20.dp), content = content)
        }
    } else {
        Surface(
            shape = shape,
            color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
            modifier = cardModifier
        ) {
            Column(modifier = Modifier.padding(20.dp), content = content)
        }
    }
}
