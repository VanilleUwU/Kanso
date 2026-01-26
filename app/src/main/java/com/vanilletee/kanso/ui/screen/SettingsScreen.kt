package com.vanilletee.kanso.ui.screen

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vanilletee.kanso.data.SettingsRepository
import com.vanilletee.kanso.ui.theme.AppShapes
import com.vanilletee.kanso.ui.viewmodel.LauncherViewModel
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.vanilletee.kanso.utils.HapticUtils.confirm
import com.vanilletee.kanso.utils.HapticUtils.lightTap
import com.vanilletee.kanso.utils.wallpaper.WallpaperHelper
import kotlinx.coroutines.launch

/**
 * Comprehensive settings screen with all launcher customization options.
 * Material You 3 Expressive design with organized sections.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    // Use repository from ViewModel to avoid creating duplicate instances (minimize coupling)
    val settingsRepository = viewModel.settingsRepository
    val wallpaperHelper = remember { WallpaperHelper(context) }

    // Collect all settings
    val homeGridColumns by settingsRepository.homeGridColumns.collectAsStateWithLifecycle(SettingsRepository.Defaults.HOME_COLUMNS)
    val iconSize by settingsRepository.iconSize.collectAsStateWithLifecycle(SettingsRepository.Defaults.ICON_SIZE)
    val showIconLabels by settingsRepository.showIconLabels.collectAsStateWithLifecycle(SettingsRepository.Defaults.SHOW_ICON_LABELS)
    val useDynamicColors by settingsRepository.useDynamicColors.collectAsStateWithLifecycle(SettingsRepository.Defaults.USE_DYNAMIC_COLORS)
    val hapticFeedback by settingsRepository.hapticFeedbackEnabled.collectAsStateWithLifecycle(SettingsRepository.Defaults.HAPTIC_FEEDBACK)
    val showNotificationBadges by settingsRepository.showNotificationBadges.collectAsStateWithLifecycle(SettingsRepository.Defaults.SHOW_NOTIFICATION_BADGES)
    val showTime by settingsRepository.showTimeOnHome.collectAsStateWithLifecycle(SettingsRepository.Defaults.SHOW_TIME)
    val currentIconPack by settingsRepository.iconPackPackage.collectAsStateWithLifecycle(null)

    // Hidden features
    val adhdModeUnlocked by settingsRepository.adhdModeUnlocked.collectAsStateWithLifecycle(SettingsRepository.Defaults.ADHD_MODE_UNLOCKED)

    // Version tap counter for unlocking ADHD mode
    var versionTapCount by remember { mutableStateOf(0) }
    var lastTapTime by remember { mutableStateOf(0L) }

    // Clock font settings
    val clockFontWeight by settingsRepository.clockFontWeight.collectAsStateWithLifecycle(SettingsRepository.Defaults.CLOCK_FONT_WEIGHT)
    val clockFontWidth by settingsRepository.clockFontWidth.collectAsStateWithLifecycle(SettingsRepository.Defaults.CLOCK_FONT_WIDTH)
    val clockFontSlant by settingsRepository.clockFontSlant.collectAsStateWithLifecycle(SettingsRepository.Defaults.CLOCK_FONT_SLANT)
    val clockFontGrad by settingsRepository.clockFontGrad.collectAsStateWithLifecycle(SettingsRepository.Defaults.CLOCK_FONT_GRAD)
    val clockFontRond by settingsRepository.clockFontRond.collectAsStateWithLifecycle(SettingsRepository.Defaults.CLOCK_FONT_ROND)

    // Use IconPackManager from AppsRepository to avoid duplicate instances (minimize coupling)
    val iconPackManager = viewModel.appsRepository.getIconPackManager()
    val installedIconPacks = remember { iconPackManager.getInstalledIconPacks() }
    var showIconPackPicker by remember { mutableStateOf(false) }

    var showSuccessMessage by remember { mutableStateOf(false) }
    var showErrorMessage by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            if (hapticFeedback) view.confirm()
            scope.launch {
                val result = wallpaperHelper.setWallpaperFromUri(it)
                if (result.isSuccess) {
                    showSuccessMessage = true
                    showErrorMessage = false
                } else {
                    showErrorMessage = true
                    errorText = result.exceptionOrNull()?.message ?: "Failed to set wallpaper"
                }
            }
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onBack,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = Color.Black.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        ) {
            // Header
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Settings content
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 24.dp,
                    top = 16.dp,
                    end = 24.dp,
                    bottom = 24.dp + navBottom
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                    // Appearance Section
                    item {
                        SettingsSectionHeader(
                            title = "Appearance",
                            icon = Icons.Default.Star
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Dynamic Colors",
                            description = "Adapt colors from wallpaper (Android 12+)",
                            checked = useDynamicColors,
                            onCheckedChange = { scope.launch { settingsRepository.setUseDynamicColors(it) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Show Icon Labels",
                            description = "Display app names below icons",
                            checked = showIconLabels,
                            onCheckedChange = { scope.launch { settingsRepository.setShowIconLabels(it) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Show Clock",
                            description = "Display time on home screen",
                            checked = showTime,
                            onCheckedChange = { scope.launch { settingsRepository.setShowTimeOnHome(it) } }
                        )
                    }

                    // Clock Typography Section (only show if clock is enabled)
                    if (showTime) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            SettingsSectionHeader(
                                title = "Clock Typography",
                                icon = Icons.Default.Star
                            )
                        }

                        item(key = "clock_weight_$clockFontWeight") {
                            var tempWeight by remember(clockFontWeight) { mutableFloatStateOf(clockFontWeight.toFloat()) }
                            SettingsSliderCard(
                                title = "Weight",
                                description = "${tempWeight.toInt()}",
                                value = tempWeight,
                                onValueChange = { tempWeight = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        settingsRepository.setClockFontWeight(tempWeight.toInt())
                                    }
                                },
                                valueRange = 100f..1000f,
                                steps = 8
                            )
                        }

                        item(key = "clock_width_$clockFontWidth") {
                            var tempWidth by remember(clockFontWidth) { mutableFloatStateOf(clockFontWidth.toFloat()) }
                            SettingsSliderCard(
                                title = "Width",
                                description = "${tempWidth.toInt()}",
                                value = tempWidth,
                                onValueChange = { tempWidth = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        settingsRepository.setClockFontWidth(tempWidth.toInt())
                                    }
                                },
                                valueRange = 25f..151f,
                                steps = 12
                            )
                        }

                        item(key = "clock_slant_$clockFontSlant") {
                            var tempSlant by remember(clockFontSlant) { mutableFloatStateOf(clockFontSlant.toFloat()) }
                            SettingsSliderCard(
                                title = "Slant",
                                description = "${tempSlant.toInt()}°",
                                value = tempSlant,
                                onValueChange = { tempSlant = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        settingsRepository.setClockFontSlant(tempSlant.toInt())
                                    }
                                },
                                valueRange = -10f..0f,
                                steps = 9
                            )
                        }

                        item(key = "clock_grad_$clockFontGrad") {
                            var tempGrad by remember(clockFontGrad) { mutableFloatStateOf(clockFontGrad.toFloat()) }
                            SettingsSliderCard(
                                title = "Grade",
                                description = "${tempGrad.toInt()}",
                                value = tempGrad,
                                onValueChange = { tempGrad = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        settingsRepository.setClockFontGrad(tempGrad.toInt())
                                    }
                                },
                                valueRange = -200f..150f,
                                steps = 34
                            )
                        }

                        item(key = "clock_rond_$clockFontRond") {
                            var tempRond by remember(clockFontRond) { mutableFloatStateOf(clockFontRond.toFloat()) }
                            SettingsSliderCard(
                                title = "Roundness",
                                description = "${tempRond.toInt()}",
                                value = tempRond,
                                onValueChange = { tempRond = it },
                                onValueChangeFinished = {
                                    scope.launch {
                                        settingsRepository.setClockFontRond(tempRond.toInt())
                                    }
                                },
                                valueRange = 0f..100f,
                                steps = 9
                            )
                        }
                    }

                    item {
                        SettingsActionCard(
                            title = "Icon Pack",
                            description = if (currentIconPack != null) {
                                installedIconPacks.find { it.packageName == currentIconPack }?.label ?: "Custom"
                            } else {
                                "System default"
                            },
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                showIconPackPicker = true
                            }
                        )
                    }

                    // Grid Layout Section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSectionHeader(
                            title = "Grid Layout",
                            icon = Icons.Default.Settings
                        )
                    }

                    item(key = "columns_slider_$homeGridColumns") {
                        var tempColumns by remember(homeGridColumns) { mutableFloatStateOf(homeGridColumns.toFloat()) }
                        SettingsSliderCard(
                            title = "Home Screen Columns",
                            description = "${tempColumns.toInt()} columns",
                            value = tempColumns,
                            onValueChange = { tempColumns = it },
                            onValueChangeFinished = {
                                scope.launch {
                                    settingsRepository.setHomeGridColumns(tempColumns.toInt())
                                }
                            },
                            valueRange = 3f..6f,
                            steps = 2
                        )
                    }

                    item(key = "icon_size_slider_$iconSize") {
                        var tempIconSize by remember(iconSize) { mutableFloatStateOf(iconSize.toFloat()) }
                        SettingsSliderCard(
                            title = "Icon Size",
                            description = "${tempIconSize.toInt()}dp",
                            value = tempIconSize,
                            onValueChange = { tempIconSize = it },
                            onValueChangeFinished = {
                                scope.launch {
                                    settingsRepository.setIconSize(tempIconSize.toInt())
                                }
                            },
                            valueRange = 48f..80f,
                            steps = 7
                        )
                    }

                    // Behavior Section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSectionHeader(
                            title = "Behavior",
                            icon = Icons.Default.Phone
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Haptic Feedback",
                            description = "Vibrate when tapping apps",
                            icon = Icons.Default.Notifications,
                            checked = hapticFeedback,
                            onCheckedChange = { scope.launch { settingsRepository.setHapticFeedbackEnabled(it) } }
                        )
                    }

                    item {
                        SettingsToggleCard(
                            title = "Notification Badges",
                            description = "Show notification count on app icons",
                            icon = Icons.Default.Notifications,
                            checked = showNotificationBadges,
                            onCheckedChange = { scope.launch { settingsRepository.setShowNotificationBadges(it) } }
                        )
                    }

                    // Wallpaper Section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSectionHeader(
                            title = "Wallpaper",
                            icon = Icons.Default.Info
                        )
                    }

                    item {
                        SettingsActionCard(
                            title = "Choose from Gallery",
                            description = "Select an image from your photos",
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                imagePickerLauncher.launch("image/*")
                            }
                        )
                    }

                    item {
                        SettingsActionCard(
                            title = "Reset to Default",
                            description = "Restore system default wallpaper",
                            icon = Icons.Default.Refresh,
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                scope.launch {
                                    val result = wallpaperHelper.clearWallpaper()
                                    if (result.isSuccess) {
                                        showSuccessMessage = true
                                        showErrorMessage = false
                                    } else {
                                        showErrorMessage = true
                                        errorText = result.exceptionOrNull()?.message ?: "Failed to reset wallpaper"
                                    }
                                }
                            }
                        )
                    }

                    // System Section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSectionHeader(
                            title = "System",
                            icon = Icons.Default.Settings
                        )
                    }

                    item {
                        SettingsActionCard(
                            title = "Notification Access",
                            description = "Enable to show notification badges",
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                try {
                                    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    // Handle error silently
                                }
                            }
                        )
                    }

                    item {
                        SettingsActionCard(
                            title = "Default Launcher",
                            description = "Set as your default home app",
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                try {
                                    val intent = Intent(Settings.ACTION_HOME_SETTINGS)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    // Fallback to app settings
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            }
                        )
                    }

                    // About Section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SettingsSectionHeader(
                            title = "About",
                            icon = Icons.Default.Info
                        )
                    }

                    item {
                        SettingsInfoCard(
                            title = "Kanso",
                            description = if (adhdModeUnlocked)
                                "Version 1.0.0 (1) • Focus Mode unlocked 🧠"
                            else
                                "Version 1.0.0 (1)",
                            onClick = {
                                val currentTime = System.currentTimeMillis()
                                // Reset counter if more than 2 seconds since last tap
                                if (currentTime - lastTapTime > 2000) {
                                    versionTapCount = 0
                                }
                                lastTapTime = currentTime
                                versionTapCount++

                                if (!adhdModeUnlocked) {
                                    when {
                                        versionTapCount >= 10 -> {
                                            scope.launch {
                                                settingsRepository.setAdhdModeUnlocked(true)
                                            }
                                            Toast.makeText(context, "🧠 Focus Mode unlocked! Swipe down on home screen.", Toast.LENGTH_LONG).show()
                                            versionTapCount = 0
                                        }
                                        versionTapCount >= 7 -> {
                                            Toast.makeText(context, "${10 - versionTapCount} taps to unlock Focus Mode", Toast.LENGTH_SHORT).show()
                                        }
                                        versionTapCount == 5 -> {
                                            Toast.makeText(context, "Keep tapping...", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        )
                    }

                    item {
                        SettingsActionCard(
                            title = "Reset All Settings",
                            description = "Restore default launcher settings",
                            onClick = {
                                if (hapticFeedback) view.lightTap()
                                scope.launch {
                                    settingsRepository.resetToDefaults()
                                    showSuccessMessage = true
                                }
                            }
                        )
                    }
                }
            }
        }

    // Icon Pack Picker Dialog
    if (showIconPackPicker) {
        IconPackPickerSheet(
            iconPacks = installedIconPacks,
            currentPackage = currentIconPack,
            onSelectPack = { packageName ->
                scope.launch {
                    settingsRepository.setIconPackPackage(packageName)
                    viewModel?.reloadAppsWithIconPack() // Reload apps with new icon pack
                }
                showIconPackPicker = false
            },
            onDismiss = { showIconPackPicker = false }
        )
    }
}

/**
 * Icon pack picker bottom sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconPackPickerSheet(
    iconPacks: List<com.vanilletee.kanso.utils.IconPack>,
    currentPackage: String?,
    onSelectPack: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()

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
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Select Icon Pack",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            // System default option
            Surface(
                onClick = { onSelectPack(null) },
                modifier = Modifier.fillMaxWidth(),
                shape = AppShapes.card,
                color = if (currentPackage == null)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "System Default",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Use original app icons",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (currentPackage == null) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Installed icon packs
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                items(iconPacks.size) { index ->
                    val iconPack = iconPacks[index]
                    Surface(
                        onClick = { onSelectPack(iconPack.packageName) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = AppShapes.card,
                        color = if (currentPackage == iconPack.packageName)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (iconPack.icon != null) {
                                Image(
                                    bitmap = iconPack.icon.toBitmap().asImageBitmap(),
                                    contentDescription = iconPack.label,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = iconPack.label,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = iconPack.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (currentPackage == iconPack.packageName) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (iconPacks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No icon packs installed",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SettingsSectionHeader(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SettingsToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
fun SettingsSliderCard(
    title: String,
    description: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Slider(
                value = value,
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                steps = steps
            )
        }
    }
}

@Composable
fun SettingsActionCard(
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = AppShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SettingsInfoCard(
    title: String,
    description: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = AppShapes.card,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
