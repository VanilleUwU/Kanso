package com.vanilletee.kanso.data

import android.graphics.drawable.Drawable

/**
 * Data model representing an installed application
 */
data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable,
    val isFavorite: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AppInfo
        return packageName == other.packageName
    }

    override fun hashCode(): Int {
        return packageName.hashCode()
    }
}
