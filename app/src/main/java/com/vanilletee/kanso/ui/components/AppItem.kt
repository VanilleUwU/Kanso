package com.vanilletee.kanso.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.vanilletee.kanso.data.AppInfo
import com.vanilletee.kanso.ui.theme.AppShapes
import com.vanilletee.kanso.utils.HapticUtils.lightTap
import com.vanilletee.kanso.utils.HapticUtils.strongTap

/**
 * Callback interface for app item interactions.
 * Encapsulates all possible actions (Abstraction principle).
 */
data class AppItemCallbacks(
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
    val onToggleFavorite: () -> Unit
)

/**
 * Position of an item in a grouped list.
 * Used for determining corner shapes in categorized lists.
 */
enum class ItemPosition {
    SINGLE, FIRST, MIDDLE, LAST
}

/**
 * Compact app item for honeycomb/grid layouts.
 * Shows icon with optional label below.
 *
 * @param app The app information to display
 * @param iconSize Size of the app icon in dp
 * @param showLabel Whether to show the app name below the icon
 * @param hapticEnabled Whether to provide haptic feedback on interactions
 * @param callbacks Interaction callbacks (onClick, onLongClick, onToggleFavorite)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactAppItem(
    app: AppInfo,
    iconSize: Dp,
    showLabel: Boolean,
    hapticEnabled: Boolean,
    callbacks: AppItemCallbacks,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    Column(
        modifier = modifier.combinedClickable(
            onClick = {
                if (hapticEnabled) view.lightTap()
                callbacks.onClick()
            },
            onLongClick = {
                if (hapticEnabled) view.strongTap()
                callbacks.onLongClick()
            }
        ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = app.icon.toBitmap().asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * List-style app item with icon, name, package, and favorite toggle.
 * Used in the all apps drawer with categorized grouping.
 *
 * @param app The app information to display
 * @param position Position in the grouped list (affects corner shapes)
 * @param hapticEnabled Whether to provide haptic feedback
 * @param canFavorite Whether the favorite action is enabled
 * @param callbacks Interaction callbacks
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ListAppItem(
    app: AppInfo,
    position: ItemPosition,
    hapticEnabled: Boolean,
    canFavorite: Boolean,
    callbacks: AppItemCallbacks,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    // Determine corner radii based on position (visual grouping)
    val shape = when (position) {
        ItemPosition.SINGLE -> AppShapes.card
        ItemPosition.FIRST -> AppShapes.groupedTop
        ItemPosition.MIDDLE -> AppShapes.groupedMiddle
        ItemPosition.LAST -> AppShapes.groupedBottom
    }

    // Determine top padding for visual separation
    val topPadding = when (position) {
        ItemPosition.FIRST, ItemPosition.SINGLE -> 0.dp
        else -> 1.dp
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = topPadding),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        if (hapticEnabled) view.lightTap()
                        callbacks.onClick()
                    },
                    onLongClick = {
                        if (hapticEnabled) view.strongTap()
                        callbacks.onLongClick()
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // App icon with expressive container
                Surface(
                    modifier = Modifier.size(56.dp),
                    shape = AppShapes.appIcon,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = app.icon.toBitmap().asImageBitmap(),
                            contentDescription = app.label,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                // App name and package
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                // Favorite toggle button
                FavoriteToggleButton(
                    isFavorite = app.isFavorite,
                    canFavorite = canFavorite,
                    hapticEnabled = hapticEnabled,
                    onToggle = callbacks.onToggleFavorite
                )
            }
        }
    }
}

/**
 * Reusable favorite toggle button with consistent styling.
 * Single source of truth for favorite toggle UI (DRY principle).
 */
@Composable
fun FavoriteToggleButton(
    isFavorite: Boolean,
    canFavorite: Boolean,
    hapticEnabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current

    IconButton(
        onClick = {
            if (canFavorite || isFavorite) {
                if (hapticEnabled) view.strongTap()
                onToggle()
            }
        },
        modifier = modifier.size(48.dp),
        enabled = canFavorite || isFavorite
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
            contentDescription = when {
                isFavorite -> "Remove from favorites"
                canFavorite -> "Add to favorites"
                else -> "Favorites full"
            },
            tint = when {
                isFavorite -> MaterialTheme.colorScheme.primary
                canFavorite -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            },
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Creates AppItemCallbacks with context menu state management.
 * Simplifies callback creation for composables using context menus.
 */
@Composable
fun rememberAppItemCallbacksWithContextMenu(
    onAppClick: () -> Unit,
    onToggleFavorite: () -> Unit
): Pair<AppItemCallbacks, AppContextMenuState> {
    var showContextMenu by remember { mutableStateOf(false) }

    val callbacks = AppItemCallbacks(
        onClick = onAppClick,
        onLongClick = { showContextMenu = true },
        onToggleFavorite = onToggleFavorite
    )

    val menuState = AppContextMenuState(
        isVisible = showContextMenu,
        onDismiss = { showContextMenu = false }
    )

    return Pair(callbacks, menuState)
}

/**
 * State holder for context menu visibility.
 */
data class AppContextMenuState(
    val isVisible: Boolean,
    val onDismiss: () -> Unit
)
