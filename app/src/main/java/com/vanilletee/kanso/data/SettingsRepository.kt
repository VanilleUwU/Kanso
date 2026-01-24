package com.vanilletee.kanso.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_settings")

/**
 * Repository for managing launcher settings using DataStore.
 * Provides reactive flows for all settings and suspend functions for updates.
 */
class SettingsRepository(private val context: Context) {

    // Grid settings
    val homeGridColumns = intSetting(Keys.HOME_GRID_COLUMNS, Defaults.HOME_COLUMNS)
    val iconSize = intSetting(Keys.ICON_SIZE, Defaults.ICON_SIZE)

    // Appearance settings
    val showIconLabels = booleanSetting(Keys.SHOW_ICON_LABELS, Defaults.SHOW_ICON_LABELS)
    val useDynamicColors = booleanSetting(Keys.USE_DYNAMIC_COLORS, Defaults.USE_DYNAMIC_COLORS)
    val showTimeOnHome = booleanSetting(Keys.SHOW_TIME_ON_HOME, Defaults.SHOW_TIME)

    // Behavior settings
    val hapticFeedbackEnabled = booleanSetting(Keys.HAPTIC_FEEDBACK_ENABLED, Defaults.HAPTIC_FEEDBACK)
    val showNotificationBadges = booleanSetting(Keys.SHOW_NOTIFICATION_BADGES, Defaults.SHOW_NOTIFICATION_BADGES)

    // Clock font settings (variable font axes)
    val clockFontWeight = intSetting(Keys.CLOCK_FONT_WEIGHT, Defaults.CLOCK_FONT_WEIGHT)
    val clockFontWidth = intSetting(Keys.CLOCK_FONT_WIDTH, Defaults.CLOCK_FONT_WIDTH)
    val clockFontSlant = intSetting(Keys.CLOCK_FONT_SLANT, Defaults.CLOCK_FONT_SLANT)
    val clockFontGrad = intSetting(Keys.CLOCK_FONT_GRAD, Defaults.CLOCK_FONT_GRAD)
    val clockFontRond = intSetting(Keys.CLOCK_FONT_ROND, Defaults.CLOCK_FONT_ROND)

    // Hidden features
    val adhdModeUnlocked = booleanSetting(Keys.ADHD_MODE_UNLOCKED, Defaults.ADHD_MODE_UNLOCKED)

    // Icon pack
    val iconPackPackage: Flow<String?> = context.settingsDataStore.data
        .map { it[Keys.ICON_PACK_PACKAGE] }

    // Hidden apps
    val hiddenApps: Flow<Set<String>> = context.settingsDataStore.data
        .map { prefs -> parseHiddenApps(prefs[Keys.HIDDEN_APPS]) }

    // Setters
    suspend fun setHomeGridColumns(columns: Int) = setInt(Keys.HOME_GRID_COLUMNS, columns)
    suspend fun setIconSize(size: Int) = setInt(Keys.ICON_SIZE, size)
    suspend fun setShowIconLabels(show: Boolean) = setBoolean(Keys.SHOW_ICON_LABELS, show)
    suspend fun setUseDynamicColors(use: Boolean) = setBoolean(Keys.USE_DYNAMIC_COLORS, use)
    suspend fun setShowTimeOnHome(show: Boolean) = setBoolean(Keys.SHOW_TIME_ON_HOME, show)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = setBoolean(Keys.HAPTIC_FEEDBACK_ENABLED, enabled)
    suspend fun setShowNotificationBadges(show: Boolean) = setBoolean(Keys.SHOW_NOTIFICATION_BADGES, show)

    // Clock font setters
    suspend fun setClockFontWeight(weight: Int) = setInt(Keys.CLOCK_FONT_WEIGHT, weight)
    suspend fun setClockFontWidth(width: Int) = setInt(Keys.CLOCK_FONT_WIDTH, width)
    suspend fun setClockFontSlant(slant: Int) = setInt(Keys.CLOCK_FONT_SLANT, slant)
    suspend fun setClockFontGrad(grad: Int) = setInt(Keys.CLOCK_FONT_GRAD, grad)
    suspend fun setClockFontRond(rond: Int) = setInt(Keys.CLOCK_FONT_ROND, rond)

    // Hidden features setters
    suspend fun setAdhdModeUnlocked(unlocked: Boolean) = setBoolean(Keys.ADHD_MODE_UNLOCKED, unlocked)

    suspend fun setIconPackPackage(packageName: String?) {
        context.settingsDataStore.edit { prefs ->
            if (packageName == null) {
                prefs.remove(Keys.ICON_PACK_PACKAGE)
            } else {
                prefs[Keys.ICON_PACK_PACKAGE] = packageName
            }
        }
    }

    suspend fun toggleAppVisibility(packageName: String) {
        context.settingsDataStore.edit { prefs ->
            val current = parseHiddenApps(prefs[Keys.HIDDEN_APPS]).toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            prefs[Keys.HIDDEN_APPS] = current.joinToString(",")
        }
    }

    suspend fun resetToDefaults() {
        context.settingsDataStore.edit { it.clear() }
    }

    // Helper functions to reduce repetition
    private fun intSetting(key: Preferences.Key<Int>, default: Int): Flow<Int> =
        context.settingsDataStore.data.map { it[key] ?: default }

    private fun booleanSetting(key: Preferences.Key<Boolean>, default: Boolean): Flow<Boolean> =
        context.settingsDataStore.data.map { it[key] ?: default }

    private suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        context.settingsDataStore.edit { it[key] = value }
    }

    private suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        context.settingsDataStore.edit { it[key] = value }
    }

    private fun parseHiddenApps(value: String?): Set<String> =
        value?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    private object Keys {
        val HOME_GRID_COLUMNS = intPreferencesKey("home_grid_columns")
        val ICON_SIZE = intPreferencesKey("icon_size")
        val SHOW_ICON_LABELS = booleanPreferencesKey("show_icon_labels")
        val USE_DYNAMIC_COLORS = booleanPreferencesKey("use_dynamic_colors")
        val SHOW_TIME_ON_HOME = booleanPreferencesKey("show_time_on_home")
        val HAPTIC_FEEDBACK_ENABLED = booleanPreferencesKey("haptic_feedback_enabled")
        val SHOW_NOTIFICATION_BADGES = booleanPreferencesKey("show_notification_badges")
        val ICON_PACK_PACKAGE = stringPreferencesKey("icon_pack_package")
        val HIDDEN_APPS = stringPreferencesKey("hidden_apps")
        // Clock font axes
        val CLOCK_FONT_WEIGHT = intPreferencesKey("clock_font_weight")
        val CLOCK_FONT_WIDTH = intPreferencesKey("clock_font_width")
        val CLOCK_FONT_SLANT = intPreferencesKey("clock_font_slant")
        val CLOCK_FONT_GRAD = intPreferencesKey("clock_font_grad")
        val CLOCK_FONT_ROND = intPreferencesKey("clock_font_rond")
        // Hidden features
        val ADHD_MODE_UNLOCKED = booleanPreferencesKey("adhd_mode_unlocked")
    }

    object Defaults {
        const val HOME_COLUMNS = 4
        const val ICON_SIZE = 64
        const val SHOW_ICON_LABELS = true
        const val USE_DYNAMIC_COLORS = true
        const val SHOW_TIME = true
        const val HAPTIC_FEEDBACK = true
        const val SHOW_NOTIFICATION_BADGES = true
        // Clock font defaults (Google Sans Flex variable font axes)
        const val CLOCK_FONT_WEIGHT = 1000  // Range: 100-1000
        const val CLOCK_FONT_WIDTH = 25     // Range: 25-151
        const val CLOCK_FONT_SLANT = 0      // Range: -10 to 0
        const val CLOCK_FONT_GRAD = 0       // Range: -200 to 150
        const val CLOCK_FONT_ROND = 100     // Range: 0-100
        // Hidden features
        const val ADHD_MODE_UNLOCKED = false
    }
}
