package com.vanilletee.kanso.data

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import com.vanilletee.kanso.utils.IconPackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for loading and managing installed applications.
 */
class AppsRepository(private val context: Context) {

    private val iconPackManager = IconPackManager(context)

    /**
     * Get the icon pack manager instance
     */
    fun getIconPackManager(): IconPackManager = iconPackManager

    /**
     * Load an icon pack by package name
     */
    fun loadIconPack(packageName: String?): Boolean {
        return if (packageName != null) {
            iconPackManager.loadIconPack(packageName)
        } else {
            iconPackManager.unloadIconPack()
            true
        }
    }

    /**
     * Load all launchable apps from the system
     */
    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val packageManager = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { resolveInfo ->
                try {
                    val packageName = resolveInfo.activityInfo.packageName
                    val activityName = resolveInfo.activityInfo.name
                    val label = resolveInfo.loadLabel(packageManager).toString()
                    val originalIcon = resolveInfo.loadIcon(packageManager)

                    // Try to get icon from icon pack, fall back to original
                    val icon = getIconForApp(packageName, activityName, originalIcon)

                    AppInfo(
                        packageName = packageName,
                        label = label,
                        icon = icon
                    )
                } catch (e: Exception) {
                    null // Skip apps that can't be loaded
                }
            }
            .sortedBy { it.label.lowercase() }
    }

    /**
     * Get icon for an app, using icon pack if loaded
     */
    private fun getIconForApp(packageName: String, activityName: String?, originalIcon: Drawable): Drawable {
        return if (iconPackManager.isIconPackLoaded()) {
            iconPackManager.getIconForAppWithFallback(packageName, activityName, originalIcon)
        } else {
            originalIcon
        }
    }

    /**
     * Launch an app by package name
     */
    fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            intent?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(it)
            }
        } catch (e: Exception) {
            // App launch failed - handle silently
        }
    }
}
