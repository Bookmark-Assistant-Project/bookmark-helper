package com.yunqian.bookmark.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val Shapes = Shapes(
    // Extra Small — chips, badges, small tags
    extraSmall = RoundedCornerShape(8.dp),
    // Small — buttons, small cards
    small = RoundedCornerShape(12.dp),
    // Medium — dialogs, bottom sheets, address bar pill
    medium = RoundedCornerShape(16.dp),
    // Large — cards, prominent containers
    large = RoundedCornerShape(20.dp),
    // Extra Large — bottom sheet corners, modal overlays
    extraLarge = RoundedCornerShape(28.dp)
)
