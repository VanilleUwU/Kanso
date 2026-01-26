package com.vanilletee.kanso.ui.screen

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanilletee.kanso.data.AppInfo
import com.vanilletee.kanso.data.SettingsRepository
import com.vanilletee.kanso.ui.components.HoneycombGrid
import com.vanilletee.kanso.ui.components.MusicWidget
import com.vanilletee.kanso.ui.components.PermissionDialog
import com.vanilletee.kanso.ui.components.PermissionType
import com.vanilletee.kanso.ui.components.WelcomePermissionsDialog
import com.vanilletee.kanso.ui.theme.rememberClockTextStyle
import com.vanilletee.kanso.ui.viewmodel.LauncherViewModel
import com.vanilletee.kanso.ui.viewmodel.PermissionDialogType
import com.vanilletee.kanso.utils.HapticUtils.strongTap
import kotlinx.coroutines.delay

/**
 * Maximum number of favorite apps allowed in honeycomb layout.
 * Single source of truth for the limit (DRY principle).
 */
const val MAX_FAVORITES = 7

/**
 * Main launcher screen with clock display, music widget and gesture navigation.
 * Observes state from ViewModel - does not manage its own state (SRP).
 *
 * Structure:
 * - HorizontalPager with Widget page (left) and Home page (right)
 * - All apps drawer slides up from bottom
 * - Settings accessed via long press
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier
) {
    val showAllApps by viewModel.showAllApps.collectAsStateWithLifecycle()
    val showSettings by viewModel.showSettings.collectAsStateWithLifecycle()
    val favoriteApps by viewModel.favoriteApps.collectAsStateWithLifecycle()
    val permissionDialog by viewModel.permissionDialog.collectAsStateWithLifecycle()

    // Settings
    val showTime by viewModel.showTimeOnHome.collectAsStateWithLifecycle()
    val homeGridColumns by viewModel.homeGridColumns.collectAsStateWithLifecycle()
    val iconSize by viewModel.iconSize.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticFeedbackEnabled.collectAsStateWithLifecycle()
    val showIconLabels by viewModel.showIconLabels.collectAsStateWithLifecycle()

    // Clock font settings
    val clockFontWeight by viewModel.clockFontWeight.collectAsStateWithLifecycle()
    val clockFontWidth by viewModel.clockFontWidth.collectAsStateWithLifecycle()
    val clockFontSlant by viewModel.clockFontSlant.collectAsStateWithLifecycle()
    val clockFontGrad by viewModel.clockFontGrad.collectAsStateWithLifecycle()
    val clockFontRond by viewModel.clockFontRond.collectAsStateWithLifecycle()

    // ADHD mode (hidden feature)
    val adhdModeUnlocked by viewModel.settingsRepository.adhdModeUnlocked
        .collectAsStateWithLifecycle(SettingsRepository.Defaults.ADHD_MODE_UNLOCKED)
    var showAdhdPage by remember { mutableStateOf(false) }

    val view = LocalView.current

    // Horizontal pager state - start at home page (index 1)
    val pagerState = rememberPagerState(initialPage = 1) { 2 }

    // Permission dialogs - state managed by ViewModel
    PermissionDialogs(
        dialogType = permissionDialog,
        onWelcomeContinue = { viewModel.onWelcomeDialogContinue() },
        onWelcomeDismiss = { viewModel.onWelcomeDialogDismiss() },
        onNotificationGrant = {
            viewModel.dismissPermissionDialog()
            com.vanilletee.kanso.utils.PermissionHelper.openNotificationListenerSettings(
                view.context
            )
        },
        onNotificationDismiss = { viewModel.dismissPermissionDialog() }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(adhdModeUnlocked) {
                detectVerticalDragGestures(
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount < -20 && !showAllApps && !showAdhdPage) {
                            viewModel.showAllAppsDrawer()
                        } else if (dragAmount > 20 && adhdModeUnlocked && !showAllApps && !showAdhdPage) {
                            showAdhdPage = true
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        if (hapticEnabled) view.strongTap()
                        viewModel.showSettings()
                    }
                )
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> WidgetPage(
                    widgetRepository = viewModel.widgetRepository,
                    gridColumns = homeGridColumns,
                    modifier = Modifier.fillMaxSize()
                )
                1 -> HomeContent(
                    favoriteApps = favoriteApps.take(MAX_FAVORITES),
                    onAppClick = { viewModel.launchApp(it.packageName) },
                    onAppLongClick = { /* Handled by HoneycombGrid context menu */ },
                    onToggleFavorite = { viewModel.toggleFavorite(it.packageName) },
                    showTime = showTime,
                    iconSize = iconSize,
                    hapticEnabled = hapticEnabled,
                    showIconLabels = showIconLabels,
                    isAppDrawerOpen = showAllApps,
                    clockFontWeight = clockFontWeight,
                    clockFontWidth = clockFontWidth,
                    clockFontSlant = clockFontSlant,
                    clockFontGrad = clockFontGrad,
                    clockFontRond = clockFontRond
                )
            }
        }

        if (showAllApps) {
            AllAppsDrawer(
                viewModel = viewModel,
                onDismiss = { viewModel.hideAllAppsDrawer() },
                maxFavorites = MAX_FAVORITES,
                currentFavoriteCount = favoriteApps.size
            )
        }

        if (showSettings) {
            SettingsScreen(
                onBack = { viewModel.hideSettings() },
                viewModel = viewModel
            )
        }

        // ADHD Focus Page (hidden feature)
        AnimatedVisibility(
            visible = showAdhdPage,
            enter = slideInVertically { -it },
            exit = slideOutVertically { -it }
        ) {
            ADHDPage(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount ->
                                if (dragAmount < -30) {
                                    showAdhdPage = false
                                }
                            }
                        )
                    }
            )
        }
    }
}

/**
 * Permission dialogs extracted for clarity (SRP principle).
 */
@Composable
private fun PermissionDialogs(
    dialogType: PermissionDialogType,
    onWelcomeContinue: () -> Unit,
    onWelcomeDismiss: () -> Unit,
    onNotificationGrant: () -> Unit,
    onNotificationDismiss: () -> Unit
) {
    when (dialogType) {
        PermissionDialogType.WELCOME -> {
            WelcomePermissionsDialog(
                onContinueClick = onWelcomeContinue,
                onDismiss = onWelcomeDismiss
            )
        }
        PermissionDialogType.NOTIFICATION_LISTENER -> {
            PermissionDialog(
                permissionType = PermissionType.NOTIFICATION_LISTENER,
                onGrantClick = onNotificationGrant,
                onDismiss = onNotificationDismiss
            )
        }
        PermissionDialogType.NONE -> { /* No dialog */ }
    }
}

/**
 * Main home screen content - clock, favorites in honeycomb, music widget.
 * Extracted for clarity and testability (SRP principle).
 */
@Composable
private fun HomeContent(
    favoriteApps: List<AppInfo>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onToggleFavorite: (AppInfo) -> Unit,
    showTime: Boolean,
    iconSize: Int,
    hapticEnabled: Boolean,
    showIconLabels: Boolean,
    isAppDrawerOpen: Boolean,
    clockFontWeight: Int,
    clockFontWidth: Int,
    clockFontSlant: Int,
    clockFontGrad: Int,
    clockFontRond: Int
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // Clock area with fixed height to prevent layout shifts
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp),
                contentAlignment = Alignment.Center,
                propagateMinConstraints = false
            ) {
                if (showTime) {
                    TimeDisplay(
                        modifier = Modifier,
                        onClick = { openClockApp(context) },
                        isHorizontal = isAppDrawerOpen,
                        fontWeight = clockFontWeight,
                        fontWidth = clockFontWidth,
                        fontSlant = clockFontSlant,
                        fontGrad = clockFontGrad,
                        fontRond = clockFontRond
                    )
                }
            }

            // Fixed space to maintain consistent app positioning
            Spacer(modifier = Modifier.height(80.dp))

            // Favorites grid using reusable HoneycombGrid component (DRY principle)
            if (favoriteApps.isNotEmpty()) {
                HoneycombGrid(
                    apps = favoriteApps,
                    iconSize = iconSize.dp,
                    showLabels = showIconLabels,
                    hapticEnabled = hapticEnabled,
                    onAppClick = onAppClick,
                    onAppLongClick = onAppLongClick,
                    onToggleFavorite = onToggleFavorite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
            }

            // Small spacer to keep apps above media widget
            Spacer(modifier = Modifier.height(24.dp))
        }

        // Music widget fixed at bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            MusicWidget(
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/**
 * Opens the system clock/alarm app.
 * Extracted to reduce complexity in HomeContent (SRP principle).
 */
private fun openClockApp(context: android.content.Context) {
    try {
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (e: Exception) {
        // Fallback to clock package
        try {
            val intent = context.packageManager.getLaunchIntentForPackage("com.google.android.deskclock")
                ?: context.packageManager.getLaunchIntentForPackage("com.android.deskclock")
            intent?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        } catch (e2: Exception) {
            // Ignore if no clock app found
        }
    }
}

/**
 * Display current time with Google Sans Flex variable font.
 * Time shown in two rows: hours on top, minutes below.
 * Switches to horizontal layout when app drawer is open.
 */
@Composable
fun TimeDisplay(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isHorizontal: Boolean = false,
    fontWeight: Int = 1000,
    fontWidth: Int = 25,
    fontSlant: Int = 0,
    fontGrad: Int = 0,
    fontRond: Int = 100
) {
    var currentTime by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(1000)
        }
    }

    val calendar = java.util.Calendar.getInstance().apply {
        timeInMillis = currentTime
    }

    val hourString = String.format("%02d", calendar.get(java.util.Calendar.HOUR_OF_DAY))
    val minuteString = String.format("%02d", calendar.get(java.util.Calendar.MINUTE))
    val clockColor = MaterialTheme.colorScheme.onSurface

    val clockTextStyle = rememberClockTextStyle(
        weight = fontWeight,
        width = fontWidth,
        slant = fontSlant,
        grad = fontGrad,
        rond = fontRond
    )

    // Apply clickable modifier to content for precise hitbox
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (isHorizontal) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = if (onClick != null) {
                    Modifier
                        .clickable(onClick = onClick)
                        .padding(top = 24.dp)
                } else {
                    Modifier.padding(top = 24.dp)
                }
            ) {
                Text(
                    text = hourString,
                    style = clockTextStyle.copy(letterSpacing = 4.sp, fontSize = 96.sp),
                    color = clockColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ":",
                    style = clockTextStyle.copy(letterSpacing = 0.sp, fontSize = 96.sp),
                    color = clockColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = minuteString,
                    style = clockTextStyle.copy(letterSpacing = 4.sp, fontSize = 96.sp),
                    color = clockColor,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ) {
                Text(
                    text = hourString,
                    style = clockTextStyle.copy(letterSpacing = 4.sp),
                    color = clockColor,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = minuteString,
                    style = clockTextStyle.copy(letterSpacing = 4.sp),
                    color = clockColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(y = (-75).dp)
                )
            }
        }
    }
}
