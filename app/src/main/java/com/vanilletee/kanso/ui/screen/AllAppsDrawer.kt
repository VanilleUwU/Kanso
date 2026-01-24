package com.vanilletee.kanso.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanilletee.kanso.data.AppInfo
import com.vanilletee.kanso.ui.components.AppContextMenu
import com.vanilletee.kanso.ui.components.AppItemCallbacks
import com.vanilletee.kanso.ui.components.ItemPosition
import com.vanilletee.kanso.ui.components.ListAppItem
import com.vanilletee.kanso.ui.components.rememberAppContextMenuActions
import com.vanilletee.kanso.ui.theme.AppShapes
import com.vanilletee.kanso.ui.viewmodel.LauncherViewModel

/**
 * All apps drawer with search, categories, and Material You 3 Expressive context menus.
 * Uses reusable components to follow DRY principle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllAppsDrawer(
    viewModel: LauncherViewModel,
    onDismiss: () -> Unit,
    maxFavorites: Int = 7,
    currentFavoriteCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val filteredApps by viewModel.filteredApps.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticFeedbackEnabled.collectAsStateWithLifecycle()
    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val sheetHeight = screenHeight * 0.55f

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Group apps by first letter for categorized display
    val groupedApps = remember(filteredApps) {
        filteredApps.groupBy { app ->
            val firstChar = app.label.firstOrNull()?.uppercaseChar() ?: '#'
            if (firstChar.isLetter()) firstChar else '#'
        }.toSortedMap()
    }

    // Track which app has context menu open
    var contextMenuApp by remember { mutableStateOf<AppInfo?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetHeight)
                .padding(top = 8.dp)
        ) {
            // Search bar
            SearchBar(
                query = searchQuery,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onClearClick = { viewModel.clearSearch() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Apps list grouped by letter
            CategorizedAppsList(
                groupedApps = groupedApps,
                onAppClick = { app -> viewModel.launchApp(app.packageName) },
                onAppLongClick = { app -> contextMenuApp = app },
                onFavoriteToggle = { app ->
                    // Only allow toggling if removing favorite OR if under the limit
                    if (app.isFavorite || currentFavoriteCount < maxFavorites) {
                        viewModel.toggleFavorite(app.packageName)
                    }
                },
                canAddMoreFavorites = currentFavoriteCount < maxFavorites,
                hapticEnabled = hapticEnabled
            )
        }
    }

    // Context menu using Material You 3 Expressive design
    contextMenuApp?.let { app ->
        val canFavorite = app.isFavorite || currentFavoriteCount < maxFavorites
        val actions = rememberAppContextMenuActions(
            packageName = app.packageName,
            onToggleFavorite = {
                if (canFavorite) {
                    viewModel.toggleFavorite(app.packageName)
                }
            },
            onDismiss = { contextMenuApp = null }
        )

        AppContextMenu(
            app = app,
            isVisible = true,
            actions = actions,
            canFavorite = canFavorite,
            hapticEnabled = hapticEnabled
        )
    }
}

/**
 * Search bar with Material You 3 Expressive styling.
 * Pill-shaped with search icon and clear button.
 */
@Composable
fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = AppShapes.pill,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                singleLine = true,
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search apps...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    innerTextField()
                }
            )

            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Clear,
                        contentDescription = "Clear search",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Categorized scrollable list of apps grouped by first letter.
 * Uses sticky headers for easy navigation.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategorizedAppsList(
    groupedApps: Map<Char, List<AppInfo>>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onFavoriteToggle: (AppInfo) -> Unit,
    canAddMoreFavorites: Boolean,
    hapticEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 24.dp,
            top = 8.dp,
            end = 24.dp,
            bottom = 16.dp + navBottom
        ),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        groupedApps.forEach { (letter, apps) ->
            // Category header (sticky)
            stickyHeader(key = "header_$letter") {
                CategoryHeader(letter = letter)
            }

            // Apps in this category - grouped visually
            items(
                items = apps,
                key = { it.packageName }
            ) { app ->
                val position = calculateItemPosition(app, apps)
                val canFavorite = app.isFavorite || canAddMoreFavorites

                val callbacks = AppItemCallbacks(
                    onClick = { onAppClick(app) },
                    onLongClick = { onAppLongClick(app) },
                    onToggleFavorite = { onFavoriteToggle(app) }
                )

                ListAppItem(
                    app = app,
                    position = position,
                    hapticEnabled = hapticEnabled,
                    canFavorite = canFavorite,
                    callbacks = callbacks,
                    modifier = Modifier.animateItem()
                )
            }

            // Spacer after each group
            item(key = "spacer_$letter") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Determines the position of an item in a grouped list.
 * Used for determining corner shapes.
 */
private fun calculateItemPosition(app: AppInfo, apps: List<AppInfo>): ItemPosition {
    val isFirst = apps.first() == app
    val isLast = apps.last() == app
    val isSingle = apps.size == 1

    return when {
        isSingle -> ItemPosition.SINGLE
        isFirst -> ItemPosition.FIRST
        isLast -> ItemPosition.LAST
        else -> ItemPosition.MIDDLE
    }
}

/**
 * Category header showing the letter with a dividing line.
 * Uses a pill-shaped badge for the letter.
 */
@Composable
fun CategoryHeader(
    letter: Char,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        // Dividing line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .align(Alignment.Center)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                .zIndex(0f)
        )

        // Letter badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
    }
}
