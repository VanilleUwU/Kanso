package com.vanilletee.kanso.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vanilletee.kanso.data.AppInfo
import com.vanilletee.kanso.data.AppsRepository
import com.vanilletee.kanso.data.PreferencesRepository
import com.vanilletee.kanso.data.SettingsRepository
import com.vanilletee.kanso.data.WidgetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Permission dialog types for the launcher
 */
enum class PermissionDialogType {
    NONE, WELCOME, NOTIFICATION_LISTENER
}

/**
 * ViewModel for the launcher managing app loading, favorites, search, and UI state.
 * Centralizes state management following SRP - screens observe, ViewModel owns state.
 */
class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val preferencesRepository = PreferencesRepository(application)
    val settingsRepository = SettingsRepository(application)
    val appsRepository = AppsRepository(application)
    val widgetRepository = WidgetRepository(application)

    // Loading state
    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // All installed apps
    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    // Favorite apps with reactive updates
    val favoriteApps: StateFlow<List<AppInfo>> = combine(
        _allApps,
        preferencesRepository.favoriteAppsFlow
    ) { apps, favorites ->
        apps.filter { app -> favorites.contains(app.packageName) }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Search query
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Filtered apps based on search with favorite status
    val filteredApps: StateFlow<List<AppInfo>> = combine(
        _allApps,
        _searchQuery,
        preferencesRepository.favoriteAppsFlow
    ) { apps, query, favorites ->
        val appsWithFavorites = apps.map { app ->
            app.copy(isFavorite = favorites.contains(app.packageName))
        }
        if (query.isBlank()) {
            appsWithFavorites
        } else {
            appsWithFavorites.filter { app ->
                app.label.contains(query, ignoreCase = true) ||
                        app.packageName.contains(query, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Show all apps drawer state
    private val _showAllApps = MutableStateFlow(false)
    val showAllApps: StateFlow<Boolean> = _showAllApps.asStateFlow()

    // Show settings screen state
    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    // Permission dialog state (SRP: centralized in ViewModel)
    private val _permissionDialog = MutableStateFlow(PermissionDialogType.NONE)
    val permissionDialog: StateFlow<PermissionDialogType> = _permissionDialog.asStateFlow()

    // Settings exposed as StateFlows for UI consumption
    val useDynamicColors: StateFlow<Boolean> = settingsRepository.useDynamicColors
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.USE_DYNAMIC_COLORS)

    val showTimeOnHome: StateFlow<Boolean> = settingsRepository.showTimeOnHome
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.SHOW_TIME)

    val showIconLabels: StateFlow<Boolean> = settingsRepository.showIconLabels
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.SHOW_ICON_LABELS)

    val homeGridColumns: StateFlow<Int> = settingsRepository.homeGridColumns
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.HOME_COLUMNS)

    val iconSize: StateFlow<Int> = settingsRepository.iconSize
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.ICON_SIZE)

    val hapticFeedbackEnabled: StateFlow<Boolean> = settingsRepository.hapticFeedbackEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.HAPTIC_FEEDBACK)

    val showNotificationBadges: StateFlow<Boolean> = settingsRepository.showNotificationBadges
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.SHOW_NOTIFICATION_BADGES)

    // Clock font settings
    val clockFontWeight: StateFlow<Int> = settingsRepository.clockFontWeight
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.CLOCK_FONT_WEIGHT)

    val clockFontWidth: StateFlow<Int> = settingsRepository.clockFontWidth
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.CLOCK_FONT_WIDTH)

    val clockFontSlant: StateFlow<Int> = settingsRepository.clockFontSlant
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.CLOCK_FONT_SLANT)

    val clockFontGrad: StateFlow<Int> = settingsRepository.clockFontGrad
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.CLOCK_FONT_GRAD)

    val clockFontRond: StateFlow<Int> = settingsRepository.clockFontRond
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsRepository.Defaults.CLOCK_FONT_ROND)

    init {
        // Check if permission setup should be shown on first launch
        checkInitialPermissions()
        // Load icon pack first, then load apps
        viewModelScope.launch {
            val iconPackPackage = settingsRepository.iconPackPackage.first()
            if (iconPackPackage != null) {
                appsRepository.loadIconPack(iconPackPackage)
            }
            loadApps()
        }
    }

    private fun checkInitialPermissions() {
        viewModelScope.launch {
            val hasBeenShown = preferencesRepository.hasPermissionSetupBeenShown()
            if (!hasBeenShown) {
                _permissionDialog.value = PermissionDialogType.WELCOME
            }
        }
    }

    fun onWelcomeDialogContinue() {
        viewModelScope.launch {
            preferencesRepository.setPermissionSetupShown()
        }
        _permissionDialog.value = PermissionDialogType.NOTIFICATION_LISTENER
    }

    fun onWelcomeDialogDismiss() {
        viewModelScope.launch {
            preferencesRepository.setPermissionSetupShown()
        }
        _permissionDialog.value = PermissionDialogType.NONE
    }

    fun dismissPermissionDialog() {
        _permissionDialog.value = PermissionDialogType.NONE
    }

    /**
     * Load all installed apps
     */
    fun loadApps() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val apps = appsRepository.loadInstalledApps()
                _allApps.value = apps
            } catch (e: Exception) {
                // Handle error silently - empty list is acceptable fallback
                _allApps.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Reload apps with icon pack refresh.
     * Used when returning to launcher to reflect system changes:
     * - New app installations
     * - App uninstallations
     * - Icon pack changes
     */
    fun reloadAppsWithIconPack() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Reload icon pack first
                val iconPackPackage = settingsRepository.iconPackPackage.first()
                if (iconPackPackage != null) {
                    appsRepository.loadIconPack(iconPackPackage)
                }
                // Then reload apps
                val apps = appsRepository.loadInstalledApps()
                _allApps.value = apps
            } catch (e: Exception) {
                // Handle error silently - empty list is acceptable fallback
                _allApps.value = emptyList()
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Toggle favorite status for an app
     */
    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavorite(packageName)
            // No need to reload apps - favoriteAppsFlow will trigger recomposition
        }
    }

    /**
     * Launch an app
     */
    fun launchApp(packageName: String) {
        appsRepository.launchApp(packageName)
        // Close all apps drawer after launching and clear search
        _showAllApps.value = false
        clearSearch()
    }

    /**
     * Update search query
     */
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Clear search query
     */
    fun clearSearch() {
        _searchQuery.value = ""
    }

    /**
     * Show all apps drawer
     */
    fun showAllAppsDrawer() {
        _showAllApps.value = true
    }

    /**
     * Hide all apps drawer
     */
    fun hideAllAppsDrawer() {
        _showAllApps.value = false
        clearSearch()
    }

    /**
     * Toggle all apps drawer
     */
    fun toggleAllAppsDrawer() {
        _showAllApps.value = !_showAllApps.value
        if (!_showAllApps.value) {
            clearSearch()
        }
    }

    /**
     * Show settings screen
     */
    fun showSettings() {
        _showSettings.value = true
    }

    /**
     * Hide settings screen
     */
    fun hideSettings() {
        _showSettings.value = false
    }
}
