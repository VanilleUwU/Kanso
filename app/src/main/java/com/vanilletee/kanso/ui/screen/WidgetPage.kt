package com.vanilletee.kanso.ui.screen

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanilletee.kanso.data.PlacedWidget
import com.vanilletee.kanso.data.WidgetRepository
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Data class for widget provider with loaded icon
 */
data class WidgetProviderItem(
    val info: AppWidgetProviderInfo,
    val label: String,
    val icon: Drawable?,
    val previewImage: Drawable?,
    val minWidth: Int,
    val minHeight: Int
)

/**
 * Widget page showing placed widgets in a grid layout.
 * Widgets can be placed side by side if space allows.
 * Long press to enter edit mode for moving, resizing, and deleting widgets.
 * In edit mode, widget click interactions are disabled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetPage(
    widgetRepository: WidgetRepository,
    gridColumns: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Collect placed widgets
    val placedWidgets by widgetRepository.placedWidgetsFlow.collectAsStateWithLifecycle(emptyList())

    // Edit mode state
    var isEditMode by remember { mutableStateOf(false) }

    // Widget picker state
    var showWidgetPicker by remember { mutableStateOf(false) }
    var pendingWidgetId by remember { mutableIntStateOf(-1) }
    var pendingWidgetInfo by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    // Widget to delete confirmation
    var widgetToDelete by remember { mutableStateOf<PlacedWidget?>(null) }

    // Widget to resize
    var widgetToResize by remember { mutableStateOf<PlacedWidget?>(null) }

    // Start/stop widget host listening
    DisposableEffect(Unit) {
        widgetRepository.startListening()
        onDispose {
            widgetRepository.stopListening()
        }
    }

    // Widget binding result launcher
    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK && pendingWidgetId != -1 && pendingWidgetInfo != null) {
            // Widget binding succeeded, add to placed widgets
            scope.launch {
                val minSpanX = calculateSpan(pendingWidgetInfo!!.minWidth, gridColumns)
                val minSpanY = calculateSpan(pendingWidgetInfo!!.minHeight, gridColumns)
                val position = findAvailablePosition(
                    placedWidgets, minSpanX, minSpanY, gridColumns
                )

                widgetRepository.addWidget(
                    PlacedWidget(
                        appWidgetId = pendingWidgetId,
                        gridX = position.first,
                        gridY = position.second,
                        spanX = minSpanX.coerceIn(1, gridColumns),
                        spanY = minSpanY.coerceAtLeast(1)
                    )
                )
                pendingWidgetId = -1
                pendingWidgetInfo = null
            }
        } else {
            // Binding failed or cancelled, delete the allocated ID
            if (pendingWidgetId != -1) {
                widgetRepository.deleteWidgetId(pendingWidgetId)
                pendingWidgetId = -1
                pendingWidgetInfo = null
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
    ) {
        if (placedWidgets.isEmpty()) {
            // Empty state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No Widgets",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Tap + to add widgets",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                )
            }
        } else {
            // Grid-based widget layout
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp)
            ) {
                val availableWidth = maxWidth - 16.dp
                val cellWidth = availableWidth / gridColumns
                val cellHeight = cellWidth // Square cells

                // Calculate total grid height needed
                val maxRow = placedWidgets.maxOfOrNull { it.gridY + it.spanY } ?: 0
                val totalHeight = if (maxRow > 0) cellHeight * maxRow + 100.dp else 400.dp // Extra space for FAB

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Edit mode indicator
                    if (isEditMode) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Edit Mode - Drag to move widgets",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                IconButton(
                                    onClick = { isEditMode = false },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Done editing",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    // Grid container
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeight)
                            .padding(horizontal = 8.dp)
                    ) {
                        // Render each widget at its grid position
                        placedWidgets.forEach { widget ->
                            WidgetGridItem(
                                widget = widget,
                                widgetRepository = widgetRepository,
                                gridColumns = gridColumns,
                                cellWidth = cellWidth,
                                cellHeight = cellHeight,
                                isEditMode = isEditMode,
                                onEnterEditMode = { isEditMode = true },
                                onDeleteRequest = { widgetToDelete = widget },
                                onResizeRequest = { widgetToResize = widget },
                                onMoveWidget = { newGridX, newGridY ->
                                    scope.launch {
                                        // Validate position is within bounds
                                        val validX = newGridX.coerceIn(0, (gridColumns - widget.spanX).coerceAtLeast(0))
                                        val validY = newGridY.coerceAtLeast(0)

                                        // Check for collisions with other widgets
                                        val wouldCollide = placedWidgets.any { other ->
                                            other.appWidgetId != widget.appWidgetId &&
                                            rectanglesOverlap(
                                                validX, validY, widget.spanX, widget.spanY,
                                                other.gridX, other.gridY, other.spanX, other.spanY
                                            )
                                        }

                                        // Update widget position if valid
                                        if (!wouldCollide) {
                                            widgetRepository.updateWidget(
                                                widget.copy(gridX = validX, gridY = validY)
                                            )
                                        } else {
                                            // Snap back to original position if collision detected
                                            widgetRepository.updateWidget(widget)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Bottom action buttons
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Edit mode toggle (only show if there are widgets)
            if (placedWidgets.isNotEmpty() && !isEditMode) {
                FloatingActionButton(
                    onClick = { isEditMode = true },
                    modifier = Modifier.size(48.dp),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit widgets",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Add widget FAB
            FloatingActionButton(
                onClick = { showWidgetPicker = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add widget"
                )
            }
        }
    }

    // Widget picker bottom sheet
    if (showWidgetPicker) {
        WidgetPickerSheet(
            widgetRepository = widgetRepository,
            gridColumns = gridColumns,
            onWidgetSelected = { info ->
                showWidgetPicker = false
                // Allocate widget ID and try to bind
                val widgetId = widgetRepository.allocateWidgetId()
                pendingWidgetId = widgetId
                pendingWidgetInfo = info

                val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                }

                // Check if we can bind directly
                if (widgetRepository.appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, info.provider)) {
                    // Direct binding succeeded
                    scope.launch {
                        val minSpanX = calculateSpan(info.minWidth, gridColumns)
                        val minSpanY = calculateSpan(info.minHeight, gridColumns)
                        val position = findAvailablePosition(
                            placedWidgets, minSpanX, minSpanY, gridColumns
                        )

                        widgetRepository.addWidget(
                            PlacedWidget(
                                appWidgetId = widgetId,
                                gridX = position.first,
                                gridY = position.second,
                                spanX = minSpanX.coerceIn(1, gridColumns),
                                spanY = minSpanY.coerceAtLeast(1)
                            )
                        )
                        pendingWidgetId = -1
                        pendingWidgetInfo = null
                    }
                } else {
                    // Need to request permission
                    bindWidgetLauncher.launch(bindIntent)
                }
            },
            onDismiss = { showWidgetPicker = false }
        )
    }

    // Delete confirmation dialog
    widgetToDelete?.let { widget ->
        AlertDialog(
            onDismissRequest = { widgetToDelete = null },
            title = { Text("Remove Widget") },
            text = { Text("Are you sure you want to remove this widget?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            widgetRepository.removeWidget(widget.appWidgetId)
                        }
                        widgetToDelete = null
                    }
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { widgetToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Resize dialog
    widgetToResize?.let { widget ->
        WidgetResizeDialog(
            widget = widget,
            gridColumns = gridColumns,
            onDismiss = { widgetToResize = null },
            onResize = { newSpanX, newSpanY ->
                scope.launch {
                    widgetRepository.updateWidget(
                        widget.copy(spanX = newSpanX, spanY = newSpanY)
                    )
                }
                // Don't close dialog on resize - let user click Done
            }
        )
    }
}

/**
 * Check if two rectangles overlap
 */
private fun rectanglesOverlap(
    x1: Int, y1: Int, w1: Int, h1: Int,
    x2: Int, y2: Int, w2: Int, h2: Int
): Boolean {
    return x1 < x2 + w2 && x1 + w1 > x2 && y1 < y2 + h2 && y1 + h1 > y2
}

/**
 * Find an available position for a new widget
 */
private fun findAvailablePosition(
    existingWidgets: List<PlacedWidget>,
    spanX: Int,
    spanY: Int,
    gridColumns: Int
): Pair<Int, Int> {
    // Try to find a spot that doesn't overlap with existing widgets
    for (y in 0..100) {
        for (x in 0..(gridColumns - spanX)) {
            val wouldCollide = existingWidgets.any { other ->
                rectanglesOverlap(
                    x, y, spanX, spanY,
                    other.gridX, other.gridY, other.spanX, other.spanY
                )
            }
            if (!wouldCollide) {
                return Pair(x, y)
            }
        }
    }
    // Fallback: place at the bottom
    val maxY = existingWidgets.maxOfOrNull { it.gridY + it.spanY } ?: 0
    return Pair(0, maxY)
}

/**
 * Individual widget in the grid layout
 */
@Composable
private fun WidgetGridItem(
    widget: PlacedWidget,
    widgetRepository: WidgetRepository,
    gridColumns: Int,
    cellWidth: Dp,
    cellHeight: Dp,
    isEditMode: Boolean,
    onEnterEditMode: () -> Unit,
    onDeleteRequest: () -> Unit,
    onResizeRequest: () -> Unit,
    onMoveWidget: (newGridX: Int, newGridY: Int) -> Unit
) {
    val density = LocalDensity.current

    val widgetInfo = remember(widget.appWidgetId) {
        widgetRepository.getWidgetInfo(widget.appWidgetId)
    }

    // Calculate position and size
    val offsetX = cellWidth * widget.gridX
    val offsetY = cellHeight * widget.gridY
    val widgetWidth = cellWidth * widget.spanX
    val widgetHeight = cellHeight * widget.spanY

    // Drag state for moving widgets
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val cellWidthPx = with(density) { cellWidth.toPx() }
    val cellHeightPx = with(density) { cellHeight.toPx() }

    // Convert to pixels for AppWidgetHostView
    val widgetWidthPx = with(density) { widgetWidth.roundToPx() }
    val widgetHeightPx = with(density) { widgetHeight.roundToPx() }
    val widgetWidthDpInt = widgetWidth.value.toInt()
    val widgetHeightDpInt = widgetHeight.value.toInt()

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = with(density) { offsetX.roundToPx() } + dragOffsetX.roundToInt(),
                    y = with(density) { offsetY.roundToPx() } + dragOffsetY.roundToInt()
                )
            }
            .width(widgetWidth)
            .height(widgetHeight)
            .zIndex(if (isDragging) 10f else 0f)
            .then(
                if (isEditMode) {
                    Modifier.pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                // Calculate new grid position
                                val newGridX = ((widget.gridX * cellWidthPx + dragOffsetX) / cellWidthPx).roundToInt()
                                val newGridY = ((widget.gridY * cellHeightPx + dragOffsetY) / cellHeightPx).roundToInt()
                                onMoveWidget(newGridX, newGridY)
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragOffsetX += dragAmount.x
                                dragOffsetY += dragAmount.y
                            }
                        )
                    }
                } else {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { onEnterEditMode() }
                        )
                    }
                }
            )
            .padding(4.dp)
    ) {
        // Widget content
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
        ) {
            if (widgetInfo != null) {
                // Render actual widget
                AndroidView(
                    factory = { ctx ->
                        widgetRepository.appWidgetHost.createView(
                            ctx,
                            widget.appWidgetId,
                            widgetInfo
                        ).apply {
                            setAppWidget(widget.appWidgetId, widgetInfo)
                            layoutParams = android.widget.FrameLayout.LayoutParams(
                                widgetWidthPx,
                                widgetHeightPx
                            )
                            val sizeOptions = Bundle().apply {
                                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widgetWidthDpInt)
                                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widgetWidthDpInt)
                                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, widgetHeightDpInt)
                                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, widgetHeightDpInt)
                            }
                            updateAppWidgetSize(sizeOptions, widgetWidthDpInt, widgetHeightDpInt, widgetWidthDpInt, widgetHeightDpInt)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                    update = { view ->
                        view.layoutParams = android.widget.FrameLayout.LayoutParams(
                            widgetWidthPx,
                            widgetHeightPx
                        )
                        val sizeOptions = Bundle().apply {
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, widgetWidthDpInt)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, widgetWidthDpInt)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, widgetHeightDpInt)
                            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, widgetHeightDpInt)
                        }
                        view.updateAppWidgetSize(sizeOptions, widgetWidthDpInt, widgetHeightDpInt, widgetWidthDpInt, widgetHeightDpInt)
                        view.requestLayout()

                        // Disable touch interactions in edit mode
                        if (isEditMode) {
                            view.isEnabled = false
                            view.isClickable = false
                            view.isFocusable = false
                            // Block all touch events to children
                            view.setOnTouchListener { _, _ -> true }
                        } else {
                            view.isEnabled = true
                            view.isClickable = true
                            view.isFocusable = true
                            view.setOnTouchListener(null)
                        }
                    }
                )
            } else {
                // Widget unavailable placeholder
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Widget unavailable",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Edit mode overlay
            if (isEditMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color.Black.copy(alpha = if (isDragging) 0.7f else 0.5f),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            width = if (isDragging) 3.dp else 2.dp,
                            color = if (isDragging) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Move indicator
                        Icon(
                            imageVector = Icons.Default.OpenWith,
                            contentDescription = "Drag to move",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Action buttons row
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Resize button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        MaterialTheme.colorScheme.primaryContainer,
                                        CircleShape
                                    )
                                    .clickable { onResizeRequest() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Resize widget",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Delete button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        MaterialTheme.colorScheme.errorContainer,
                                        CircleShape
                                    )
                                    .clickable { onDeleteRequest() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove widget",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Size indicator
                        Text(
                            text = "${widget.spanX}×${widget.spanY}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog for resizing a widget
 */
@Composable
private fun WidgetResizeDialog(
    widget: PlacedWidget,
    gridColumns: Int,
    onDismiss: () -> Unit,
    onResize: (Int, Int) -> Unit
) {
    var spanX by remember { mutableFloatStateOf(widget.spanX.toFloat()) }
    var spanY by remember { mutableFloatStateOf(widget.spanY.toFloat()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Resize Widget") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Width slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Width",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${spanX.toInt()} columns",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = spanX,
                        onValueChange = {
                            spanX = it
                            onResize(spanX.toInt(), spanY.toInt())
                        },
                        valueRange = 1f..gridColumns.toFloat(),
                        steps = gridColumns - 2
                    )
                }

                // Height slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Height",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${spanY.toInt()} rows",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = spanY,
                        onValueChange = {
                            spanY = it
                            onResize(spanX.toInt(), spanY.toInt())
                        },
                        valueRange = 1f..6f,
                        steps = 4
                    )
                }

                // Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(
                                width = (spanX.toInt() * 20).dp,
                                height = (spanY.toInt() * 15).dp
                            )
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                RoundedCornerShape(4.dp)
                            )
                            .border(
                                2.dp,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(4.dp)
                            )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        },
        dismissButton = null
    )
}

/**
 * Widget picker bottom sheet showing available widgets
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetPickerSheet(
    widgetRepository: WidgetRepository,
    gridColumns: Int,
    onWidgetSelected: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Load available widgets grouped by app
    val widgetsByApp = remember {
        val providers = widgetRepository.getInstalledWidgetProviders()
        val pm = context.packageManager

        providers.mapNotNull { info ->
            try {
                val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                val appLabel = pm.getApplicationLabel(appInfo).toString()
                val widgetLabel = info.loadLabel(pm)
                val icon = info.loadIcon(context, context.resources.displayMetrics.densityDpi)
                val preview = info.loadPreviewImage(context, context.resources.displayMetrics.densityDpi)

                appLabel to WidgetProviderItem(
                    info = info,
                    label = widgetLabel,
                    icon = icon,
                    previewImage = preview,
                    minWidth = info.minWidth,
                    minHeight = info.minHeight
                )
            } catch (e: Exception) {
                null
            }
        }.groupBy({ it.first }, { it.second })
            .toSortedMap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Text(
                text = "Select Widget",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp + navBottom),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                widgetsByApp.forEach { (appName, widgets) ->
                    item(key = "header_$appName") {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    items(
                        items = widgets,
                        key = { "${it.info.provider.packageName}_${it.info.provider.className}" }
                    ) { widget ->
                        WidgetPickerItem(
                            widget = widget,
                            gridColumns = gridColumns,
                            onClick = { onWidgetSelected(widget.info) }
                        )
                    }
                }

                if (widgetsByApp.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No widgets available",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Individual widget item in the picker
 */
@Composable
private fun WidgetPickerItem(
    widget: WidgetProviderItem,
    gridColumns: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val spanX = calculateSpan(widget.minWidth, gridColumns)
    val spanY = calculateSpan(widget.minHeight, gridColumns)

    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Widget icon or preview
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                val displayImage = widget.previewImage ?: widget.icon
                if (displayImage != null) {
                    Image(
                        bitmap = displayImage.toBitmap().asImageBitmap(),
                        contentDescription = widget.label,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = widget.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${spanX}×${spanY} cells (min)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Calculate grid span from pixel dimensions
 */
private fun calculateSpan(pixels: Int, maxColumns: Int): Int {
    // Approximate: assume ~80dp per cell
    val cellSizePx = 80 * 2.5 // approximate density
    return ((pixels / cellSizePx).toInt() + 1).coerceIn(1, maxColumns)
}
