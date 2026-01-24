package com.vanilletee.kanso.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material You 3 Expressive Shapes
 * Playful, asymmetric corners for a more expressive feel
 */
val ExpressiveShapes = Shapes(
    // Extra Small - 4dp corners
    extraSmall = RoundedCornerShape(4.dp),

    // Small - 8dp with slight asymmetry for playfulness
    small = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 12.dp,
        bottomEnd = 8.dp,
        bottomStart = 12.dp
    ),

    // Medium - 16dp with expressive asymmetry
    medium = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 20.dp,
        bottomEnd = 16.dp,
        bottomStart = 20.dp
    ),

    // Large - 24dp with bold asymmetric corners
    large = RoundedCornerShape(
        topStart = 24.dp,
        topEnd = 28.dp,
        bottomEnd = 24.dp,
        bottomStart = 28.dp
    ),

    // Extra Large - 32dp for dramatic effect
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Additional shape tokens for specific use cases
 */
object AppShapes {
    // Pill shape for buttons and chips
    val pill = RoundedCornerShape(50)

    // App icon container - playful asymmetric
    val appIcon = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 24.dp,
        bottomEnd = 20.dp,
        bottomStart = 24.dp
    )

    // Card shape with expressive corners
    val card = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 24.dp,
        bottomEnd = 20.dp,
        bottomStart = 24.dp
    )

    // Dialog shape
    val dialog = RoundedCornerShape(28.dp)

    // Bottom sheet shape
    val bottomSheet = RoundedCornerShape(
        topStart = 28.dp,
        topEnd = 28.dp,
        bottomStart = 0.dp,
        bottomEnd = 0.dp
    )

    // Favorite indicator shape
    val favoriteIndicator = RoundedCornerShape(
        topStart = 8.dp,
        topEnd = 16.dp,
        bottomEnd = 8.dp,
        bottomStart = 16.dp
    )

    // Music widget shape
    val musicWidget = RoundedCornerShape(24.dp)

    // Grouped item shapes for categorized lists
    val groupedTop = RoundedCornerShape(
        topStart = 20.dp,
        topEnd = 24.dp,
        bottomEnd = 4.dp,
        bottomStart = 4.dp
    )

    val groupedMiddle = RoundedCornerShape(4.dp)

    val groupedBottom = RoundedCornerShape(
        topStart = 4.dp,
        topEnd = 4.dp,
        bottomEnd = 20.dp,
        bottomStart = 24.dp
    )
}
