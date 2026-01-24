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
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.widgetDataStore: DataStore<Preferences> by preferencesDataStore(name = "widget_data")

/**
 * Data class representing a placed widget on the widget page
 */
@Serializable
data class PlacedWidget(
    val appWidgetId: Int,
    val gridX: Int,
    val gridY: Int,
    val spanX: Int,
    val spanY: Int
)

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
    val placedWidgetsFlow: Flow<List<PlacedWidget>> = context.widgetDataStore.data
        .map { preferences ->
            val jsonString = preferences[PLACED_WIDGETS_KEY] ?: "[]"
            try {
                json.decodeFromString<List<PlacedWidget>>(jsonString)
            } catch (e: Exception) {
                emptyList()
            }
        }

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
    suspend fun addWidget(widget: PlacedWidget) {
        context.widgetDataStore.edit { preferences ->
            val currentJson = preferences[PLACED_WIDGETS_KEY] ?: "[]"
            val currentList = try {
                json.decodeFromString<List<PlacedWidget>>(currentJson).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            currentList.add(widget)
            preferences[PLACED_WIDGETS_KEY] = json.encodeToString(currentList)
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
    suspend fun updateWidget(widget: PlacedWidget) {
        context.widgetDataStore.edit { preferences ->
            val currentJson = preferences[PLACED_WIDGETS_KEY] ?: "[]"
            val currentList = try {
                json.decodeFromString<List<PlacedWidget>>(currentJson).toMutableList()
            } catch (e: Exception) {
                mutableListOf()
            }
            val index = currentList.indexOfFirst { it.appWidgetId == widget.appWidgetId }
            if (index >= 0) {
                currentList[index] = widget
            }
            preferences[PLACED_WIDGETS_KEY] = json.encodeToString(currentList)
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

    /**
     * Check if a grid position is occupied
     */
    fun isPositionOccupied(
        placedWidgets: List<PlacedWidget>,
        gridX: Int,
        gridY: Int,
        spanX: Int,
        spanY: Int,
        excludeWidgetId: Int? = null
    ): Boolean {
        for (widget in placedWidgets) {
            if (excludeWidgetId != null && widget.appWidgetId == excludeWidgetId) continue

            // Check if rectangles overlap
            val widgetEndX = widget.gridX + widget.spanX
            val widgetEndY = widget.gridY + widget.spanY
            val newEndX = gridX + spanX
            val newEndY = gridY + spanY

            val overlapX = gridX < widgetEndX && newEndX > widget.gridX
            val overlapY = gridY < widgetEndY && newEndY > widget.gridY

            if (overlapX && overlapY) return true
        }
        return false
    }

    /**
     * Find first available position for a widget of given size
     */
    fun findAvailablePosition(
        placedWidgets: List<PlacedWidget>,
        spanX: Int,
        spanY: Int,
        maxColumns: Int,
        maxRows: Int = 20
    ): Pair<Int, Int>? {
        for (y in 0 until maxRows) {
            for (x in 0 until maxColumns) {
                if (x + spanX <= maxColumns && !isPositionOccupied(placedWidgets, x, y, spanX, spanY)) {
                    return Pair(x, y)
                }
            }
        }
        return null
    }
}
