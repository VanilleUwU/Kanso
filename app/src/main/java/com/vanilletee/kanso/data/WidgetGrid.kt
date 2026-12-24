package com.vanilletee.kanso.data

import kotlin.math.roundToInt

/** Integer logical cells shared by rendering and atomic DataStore mutations. */
internal object WidgetGrid {
    fun snap(origin: Int, deltaPx: Float, cellPx: Float): Int = origin + (deltaPx / cellPx).roundToInt()

    fun span(pixels: Int, cellPx: Float, limit: Int): Int =
        kotlin.math.ceil(pixels / cellPx).toInt().coerceIn(1, limit)

    fun normalize(saved: List<PlacedWidget>, columns: Int): List<PlacedWidget> {
        val placed = mutableListOf<PlacedWidget>()
        saved.distinctBy { it.appWidgetId }.forEach { placed.add(fit(it, placed, columns)) }
        return placed
    }

    fun fit(widget: PlacedWidget, others: List<PlacedWidget>, columns: Int, fallback: PlacedWidget? = null): PlacedWidget {
        require(columns > 0)
        val width = widget.spanX.coerceIn(1, columns)
        val desired = widget.copy(
            gridX = widget.gridX.coerceIn(0, columns - width),
            gridY = widget.gridY.coerceAtLeast(0),
            spanX = width, spanY = widget.spanY.coerceIn(1, 6)
        )
        fun free(w: PlacedWidget) = others.none {
            it.gridX < w.gridX + w.spanX && w.gridX < it.gridX + it.spanX &&
                it.gridY < w.gridY + w.spanY && w.gridY < it.gridY + it.spanY
        }
        if (free(desired)) return desired
        if (fallback != null) return fallback
        // The first fitting row must begin at zero or at the bottom of an occupied rectangle.
        val rows = (listOf(0) + others.map { it.gridY + it.spanY }).distinct().sorted()
        for (row in rows) for (col in 0..columns - width) {
            val candidate = desired.copy(gridX = col, gridY = row)
            if (free(candidate)) return candidate
        }
        error("No free row below existing widgets")
    }
}
