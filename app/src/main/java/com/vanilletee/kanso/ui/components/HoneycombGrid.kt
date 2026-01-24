package com.vanilletee.kanso.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vanilletee.kanso.data.AppInfo

/**
 * Honeycomb layout configuration for different app counts.
 * Defines how apps are distributed across rows.
 *
 * This data-driven approach follows KISS - instead of complex when blocks,
 * we define the layout structure declaratively.
 */
private data class HoneycombLayout(
    val rows: List<IntRange>
)

/**
 * Predefined honeycomb layouts for 1-7 apps.
 * Single source of truth for layout patterns (DRY principle).
 */
private val honeycombLayouts = mapOf(
    1 to HoneycombLayout(listOf(0..0)),                    // [1]
    2 to HoneycombLayout(listOf(0..1)),                    // [1][2]
    3 to HoneycombLayout(listOf(0..2)),                    // [1][2][3]
    4 to HoneycombLayout(listOf(0..0, 1..3)),              // [1] / [2][3][4]
    5 to HoneycombLayout(listOf(0..1, 2..4)),              // [1][2] / [3][4][5]
    6 to HoneycombLayout(listOf(0..2, 3..5)),              // [1][2][3] / [4][5][6]
    7 to HoneycombLayout(listOf(0..2, 3..6))               // [1][2][3] / [4][5][6][7]
)

/**
 * Honeycomb layout for favorite apps on the home screen.
 * Arranges apps in a honeycomb pattern for visual appeal.
 *
 * Layout patterns:
 *   1 app:  [1]
 *   2 apps: [1][2]
 *   3 apps: [1][2][3]
 *   4 apps: [1] / [2][3][4]
 *   5 apps: [1][2] / [3][4][5]
 *   6 apps: [1][2][3] / [4][5][6]
 *   7 apps: [1][2][3] / [4][5][6][7]
 *
 * @param apps List of apps to display (max 7)
 * @param iconSize Size of each app icon in dp
 * @param showLabels Whether to show app names below icons
 * @param hapticEnabled Whether to provide haptic feedback
 * @param horizontalSpacing Space between items horizontally
 * @param verticalSpacing Space between rows (can be negative for overlap effect)
 * @param onAppClick Callback when an app is tapped
 * @param onAppLongClick Callback when an app is long-pressed
 * @param onToggleFavorite Callback to toggle favorite status
 */
@Composable
fun HoneycombGrid(
    apps: List<AppInfo>,
    iconSize: Dp,
    showLabels: Boolean,
    hapticEnabled: Boolean,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = if (showLabels) 4.dp else (-8).dp,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onToggleFavorite: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    if (apps.isEmpty()) return

    // Get layout configuration for current app count
    val layout = honeycombLayouts[apps.size.coerceAtMost(7)]
        ?: honeycombLayouts[7]!!

    // Track which app has context menu open
    var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing)
    ) {
        layout.rows.forEach { range ->
            HoneycombRow(
                apps = apps.slice(range.coerceIn(0, apps.lastIndex)),
                iconSize = iconSize,
                showLabels = showLabels,
                hapticEnabled = hapticEnabled,
                horizontalSpacing = horizontalSpacing,
                onAppClick = onAppClick,
                onAppLongClick = { app ->
                    contextMenuApp = app
                    onAppLongClick(app)
                },
                onToggleFavorite = onToggleFavorite
            )
        }
    }

    // Context menu for the selected app
    contextMenuApp?.let { app ->
        val actions = rememberAppContextMenuActions(
            packageName = app.packageName,
            onToggleFavorite = { onToggleFavorite(app) },
            onDismiss = { contextMenuApp = null }
        )

        AppContextMenu(
            app = app,
            isVisible = true,
            actions = actions,
            canFavorite = true, // Always can toggle since these are already favorites
            hapticEnabled = hapticEnabled
        )
    }
}

/**
 * A single row in the honeycomb grid.
 * Extracted for clarity and reusability (SRP principle).
 */
@Composable
private fun HoneycombRow(
    apps: List<AppInfo>,
    iconSize: Dp,
    showLabels: Boolean,
    hapticEnabled: Boolean,
    horizontalSpacing: Dp,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onToggleFavorite: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing, Alignment.CenterHorizontally)
    ) {
        apps.forEach { app ->
            val callbacks = AppItemCallbacks(
                onClick = { onAppClick(app) },
                onLongClick = { onAppLongClick(app) },
                onToggleFavorite = { onToggleFavorite(app) }
            )

            CompactAppItem(
                app = app,
                iconSize = iconSize,
                showLabel = showLabels,
                hapticEnabled = hapticEnabled,
                callbacks = callbacks
            )
        }
    }
}

/**
 * Extension function to safely slice a list within bounds.
 */
private fun <T> List<T>.slice(range: IntRange): List<T> {
    val safeStart = range.first.coerceIn(0, size)
    val safeEnd = (range.last + 1).coerceIn(safeStart, size)
    return subList(safeStart, safeEnd)
}

/**
 * Extension function to coerce an IntRange within bounds.
 */
private fun IntRange.coerceIn(min: Int, max: Int): IntRange {
    return first.coerceIn(min, max)..last.coerceIn(min, max)
}
