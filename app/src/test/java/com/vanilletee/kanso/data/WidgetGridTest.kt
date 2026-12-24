package com.vanilletee.kanso.data

import org.junit.Assert.*
import org.junit.Test

class WidgetGridTest {
    private val a = PlacedWidget(1, 0, 0, 2, 1)
    private val b = PlacedWidget(2, 2, 0, 2, 1)
    @Test fun consecutiveAddsUseActualOccupancy() {
        val added = WidgetGrid.fit(a.copy(appWidgetId = 2), listOf(a), 4)
        assertEquals(b, added)
        assertEquals(1, WidgetGrid.fit(a.copy(appWidgetId = 3), listOf(a, b), 4).gridY)
    }
    @Test fun movesRejectOccupiedTargetsAndClampToRightEdge() {
        assertEquals(b, WidgetGrid.fit(b.copy(gridX = 0), listOf(a), 4, fallback = b))
        assertEquals(b, WidgetGrid.fit(b.copy(gridX = 5), listOf(a), 4, fallback = b))
    }
    @Test fun resizeNeverCoversANeighbor() {
        assertEquals(a.copy(gridY = 1, spanX = 3), WidgetGrid.fit(a.copy(spanX = 3), listOf(b), 4))
    }
    @Test fun legacyOverlapAndColumnChangesKeepWidgetIdsAndAreStable() {
        val repaired = WidgetGrid.normalize(listOf(a, b.copy(gridX = 0)), 1)
        assertEquals(listOf(a.copy(spanX = 1), b.copy(gridX = 0, gridY = 1, spanX = 1)), repaired)
        assertEquals(repaired, WidgetGrid.normalize(repaired, 1))
    }
    @Test fun repeatedDragsSnapFromCurrentCellAndHandleNegativeOffsets() {
        val first = WidgetGrid.snap(0, 60f, 100f)
        assertEquals(2, WidgetGrid.snap(first, 60f, 100f))
        assertEquals(1, WidgetGrid.snap(2, -60f, 100f))
        assertEquals(2, WidgetGrid.snap(2, -49f, 100f))
    }
    @Test fun spanDependsOnMeasuredCellAndExactMultiplesDoNotRoundUp() {
        assertEquals(2, WidgetGrid.span(200, 100f, 4))
        assertEquals(3, WidgetGrid.span(201, 100f, 4))
        assertEquals(4, WidgetGrid.span(200, 50f, 4))
    }
}
