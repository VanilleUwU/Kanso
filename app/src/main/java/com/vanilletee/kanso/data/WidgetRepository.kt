package com.vanilletee.kanso.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_data")

/**
 * Repository for managing app widgets - hosting, placement, and persistence.
 */
class WidgetRepository(private val context: Context) {

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
        private val PLACED_WIDGETS_KEY = stringPreferencesKey("placed_widgets")
    }

    private val json = Json { ignoreUnknownKeys = true }

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, APPWIDGET_HOST_ID)

    /**
     * Flow of all placed widgets
     */
    fun placedWidgets(columns: Int): Flow<List<PlacedWidget>> = context.widgetDataStore.data
        .map { preferences ->
            try { readLayout(preferences, columns) }
            catch (_: kotlinx.serialization.SerializationException) { emptyList() }
        }

    private fun readLayout(preferences: Preferences, columns: Int): List<PlacedWidget> =
        WidgetGrid.normalize(json.decodeFromString<List<PlacedWidget>>(preferences[PLACED_WIDGETS_KEY] ?: "[]"), columns)

    /**
     * Start listening for widget updates
     */
    fun startListening() {
        appWidgetHost.startListening()
    }

    /**
     * Stop listening for widget updates
     */
    fun stopListening() {
        appWidgetHost.stopListening()
    }

    /**
     * Allocate a new widget ID
     */
    fun allocateWidgetId(): Int {
        return appWidgetHost.allocateAppWidgetId()
    }

    /**
     * Delete a widget ID (when widget is removed or binding fails)
     */
    fun deleteWidgetId(appWidgetId: Int) {
        appWidgetHost.deleteAppWidgetId(appWidgetId)
    }

    /**
     * Get list of all available widget providers
     */
    fun getInstalledWidgetProviders(): List<AppWidgetProviderInfo> {
        return appWidgetManager.installedProviders
    }

    /**
     * Get widget info for a specific widget ID
     */
    fun getWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        return appWidgetManager.getAppWidgetInfo(appWidgetId)
    }

    /**
     * Add a placed widget to storage
     */
    suspend fun addWidget(widget: PlacedWidget, columns: Int) {
        context.widgetDataStore.edit { preferences ->
            val current = readLayout(preferences, columns)
            if (current.none { it.appWidgetId == widget.appWidgetId }) {
                preferences[PLACED_WIDGETS_KEY] = json.encodeToString(current + WidgetGrid.fit(widget, current, columns))
            }
        }
    }

    /**
     * Remove a placed widget from storage
     */
    suspend fun removeWidget(appWidgetId: Int) {
        context.widgetDataStore.edit { preferences ->
            val currentJson = preferences[PLACED_WIDGETS_KEY] ?: "[]"
            val currentList = try {
                json.decodeFromString<List<PlacedWidget>>(currentJson).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            currentList.removeAll { it.appWidgetId == appWidgetId }
            preferences[PLACED_WIDGETS_KEY] = json.encodeToString(currentList)
        }
        deleteWidgetId(appWidgetId)
    }

    /**
     * Update widget position/size
     */
    suspend fun editWidget(id: Int, columns: Int, resize: Boolean, x: Int, y: Int) {
        context.widgetDataStore.edit { preferences ->
            val current = readLayout(preferences, columns)
            val item = current.firstOrNull { it.appWidgetId == id } ?: return@edit
            val target = if (resize) item.copy(spanX = x, spanY = y) else item.copy(gridX = x, gridY = y)
            val others = current.filterNot { it.appWidgetId == id }
            val result = WidgetGrid.fit(target, others, columns, fallback = if (resize) null else item)
            preferences[PLACED_WIDGETS_KEY] = json.encodeToString(current.map { if (it.appWidgetId == id) result else it })
        }
    }

    /**
     * Clear all widgets
     */
    suspend fun clearAllWidgets() {
        context.widgetDataStore.edit { preferences ->
            val currentJson = preferences[PLACED_WIDGETS_KEY] ?: "[]"
            val currentList = try {
                json.decodeFromString<List<PlacedWidget>>(currentJson)
            } catch (e: Exception) {
                emptyList()
            }
            // Delete all widget IDs
            currentList.forEach { widget ->
                deleteWidgetId(widget.appWidgetId)
            }
            preferences[PLACED_WIDGETS_KEY] = "[]"
        }
    }

}
