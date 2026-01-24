package com.vanilletee.kanso.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "launcher_preferences")

/**
 * Repository for managing launcher preferences using DataStore.
 * Stores favorite app package names.
 */
class PreferencesRepository(private val context: Context) {

    private val favoriteAppsKey = stringSetPreferencesKey("favorite_apps")
    private val permissionSetupShownKey = booleanPreferencesKey("permission_setup_shown")
    private val notificationPermissionDismissedKey = booleanPreferencesKey("notification_permission_dismissed")

    /**
     * Flow of favorite app package names
     */
    val favoriteAppsFlow: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            preferences[favoriteAppsKey] ?: emptySet()
        }

    /**
     * Add an app to favorites
     */
    suspend fun addFavorite(packageName: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[favoriteAppsKey] ?: emptySet()
            preferences[favoriteAppsKey] = currentFavorites + packageName
        }
    }

    /**
     * Remove an app from favorites
     */
    suspend fun removeFavorite(packageName: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[favoriteAppsKey] ?: emptySet()
            preferences[favoriteAppsKey] = currentFavorites - packageName
        }
    }

    /**
     * Toggle favorite status for an app
     */
    suspend fun toggleFavorite(packageName: String) {
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[favoriteAppsKey]?.toMutableSet() ?: mutableSetOf()
            if (currentFavorites.contains(packageName)) {
                currentFavorites.remove(packageName)
            } else {
                currentFavorites.add(packageName)
            }
            preferences[favoriteAppsKey] = currentFavorites
        }
    }

    /**
     * Set all favorite apps at once
     */
    suspend fun setFavorites(packageNames: Set<String>) {
        context.dataStore.edit { preferences ->
            preferences[favoriteAppsKey] = packageNames
        }
    }

    /**
     * Clear all favorites
     */
    suspend fun clearFavorites() {
        context.dataStore.edit { preferences ->
            preferences.remove(favoriteAppsKey)
        }
    }

    /**
     * Flow to check if permission setup dialog has been shown
     */
    val permissionSetupShownFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[permissionSetupShownKey] ?: false
        }

    /**
     * Check if permission setup has been shown (suspend version)
     */
    suspend fun hasPermissionSetupBeenShown(): Boolean {
        return context.dataStore.data.first()[permissionSetupShownKey] ?: false
    }

    /**
     * Mark permission setup as shown
     */
    suspend fun setPermissionSetupShown() {
        context.dataStore.edit { preferences ->
            preferences[permissionSetupShownKey] = true
        }
    }

    /**
     * Flow to check if notification permission was dismissed
     */
    val notificationPermissionDismissedFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[notificationPermissionDismissedKey] ?: false
        }

    /**
     * Mark notification permission as dismissed by user
     */
    suspend fun setNotificationPermissionDismissed(dismissed: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[notificationPermissionDismissedKey] = dismissed
        }
    }

    /**
     * Check if notification permission was dismissed
     */
    suspend fun wasNotificationPermissionDismissed(): Boolean {
        return context.dataStore.data.first()[notificationPermissionDismissedKey] ?: false
    }
}
