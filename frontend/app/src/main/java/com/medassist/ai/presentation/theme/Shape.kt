package com.medassist.ai.presentation.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val MedShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

val ChatBubbleUserShape = RoundedCornerShape(
    topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp
)
val ChatBubbleAssistantShape = RoundedCornerShape(
    topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp
)
val UrgencyBannerShape = RoundedCornerShape(12.dp)
val BiomarkerBarShape = RoundedCornerShape(100.dp)
