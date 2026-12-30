package com.vanilletee.kanso.data

import kotlinx.serialization.Serializable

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
