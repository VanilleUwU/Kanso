package com.vanilletee.kanso.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.vanilletee.kanso.data.AppInfo
import com.vanilletee.kanso.ui.theme.AppShapes
import com.vanilletee.kanso.utils.HapticUtils.lightTap



/**
 * Data class containing all context menu action callbacks.
 * Encapsulates the "what" without the "how" (Abstraction principle).
 */
data class AppContextMenuActions(
    val onToggleFavorite: () -> Unit,
    val onOpenAppInfo: () -> Unit,
    val onUninstall: () -> Unit,
    val onDismiss: () -> Unit
)

/**
 * Opens app info settings for the given package.
 * Uses applicationContext with NEW_TASK flag for reliable launching.
 */
fun openAppInfo(context: Context, packageName: String) {
    try {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.applicationContext.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

/**
 * Triggers app uninstall for the given package.
 * Uses applicationContext with NEW_TASK flag for reliable launching.
 */
fun uninstallApp(context: Context, packageName: String) {
    try {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.applicationContext.startActivity(intent)
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

/**
 * Material You 3 Expressive context menu for apps.
 * Uses ModalBottomSheet for a more modern, expressive feel.
 *
 * @param app The app to show actions for
 * @param isVisible Whether the menu is currently visible
 * @param actions The actions to perform
 * @param canFavorite Whether the favorite action is enabled
 * @param hapticEnabled Whether to provide haptic feedback
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenu(
    app: AppInfo,
    isVisible: Boolean,
    actions: AppContextMenuActions,
    canFavorite: Boolean = true,
    hapticEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!isVisible) return

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val view = LocalView.current

    ModalBottomSheet(
        onDismissRequest = actions.onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.32f),
        shape = AppShapes.bottomSheet
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // App header with icon and name
            AppContextMenuHeader(app = app)

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Favorite toggle
                AppContextMenuItem(
                    icon = if (app.isFavorite) Icons.Filled.Star else Icons.Outlined.Star,
                    title = if (app.isFavorite) "Remove from favorites" else "Add to favorites",
                    subtitle = if (app.isFavorite) "Remove from home screen" else "Pin to home screen",
                    iconTint = if (app.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    enabled = canFavorite || app.isFavorite,
                    onClick = {
                        if (hapticEnabled) view.lightTap()
                        actions.onToggleFavorite()
                        actions.onDismiss()
                    }
                )

                // App info
                AppContextMenuItem(
                    icon = Icons.Default.Info,
                    title = "App info",
                    subtitle = "View app details and permissions",
                    onClick = {
                        if (hapticEnabled) view.lightTap()
                        // Launch intent first, then dismiss
                        openAppInfo(context, app.packageName)
                        actions.onDismiss()
                    }
                )

                // Uninstall
                AppContextMenuItem(
                    icon = Icons.Default.Delete,
                    title = "Uninstall",
                    subtitle = "Remove app from device",
                    iconTint = MaterialTheme.colorScheme.error,
                    onClick = {
                        if (hapticEnabled) view.lightTap()
                        // Launch intent first, then dismiss
                        uninstallApp(context, app.packageName)
                        actions.onDismiss()
                    }
                )
            }
        }
    }
}

/**
 * Creates standard app context menu actions.
 * Provides consistent behavior across the app (Least Astonishment principle).
 */
@Composable
fun rememberAppContextMenuActions(
    packageName: String,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit
): AppContextMenuActions {
    val context = LocalContext.current

    return AppContextMenuActions(
        onToggleFavorite = onToggleFavorite,
        onOpenAppInfo = { openAppInfo(context, packageName) },
        onUninstall = { uninstallApp(context, packageName) },
        onDismiss = onDismiss
    )
}

/**
 * Header section showing app icon and name
 */
@Composable
private fun AppContextMenuHeader(
    app: AppInfo,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App icon with expressive container
        Surface(
            modifier = Modifier.size(64.dp),
            shape = AppShapes.appIcon,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp
        ) {
            Box(
                modifier = Modifier
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = app.icon.toBitmap().asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // App name and package
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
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
    }
}

/**
 * Individual menu item with Material You 3 Expressive styling
 */
@Composable
private fun AppContextMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    enabled: Boolean = true
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
        enabled = enabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon with circular background
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) {
                            iconTint.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) iconTint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Title and subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    }
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (enabled) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    }
                )
            }
        }
    }
}
