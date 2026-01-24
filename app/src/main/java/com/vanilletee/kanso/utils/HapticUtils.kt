package com.vanilletee.kanso.utils

import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Utility for consistent haptic feedback following Material You 3 principles.
 * Provides simple extensions for common haptic patterns.
 */
object HapticUtils {

    /**
     * Light tap feedback for regular interactions.
     * Use for: Button presses, item selections, app launches
     */
    fun View.lightTap() {
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    /**
     * Strong feedback for significant actions.
     * Use for: Long press, toggling favorites, important confirmations
     */
    fun View.strongTap() {
        performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /**
     * Confirm feedback for successful operations.
     * Use for: Wallpaper changes, successful actions
     */
    fun View.confirm() {
        performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }
}
