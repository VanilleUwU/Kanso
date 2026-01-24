package com.vanilletee.kanso.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Data class representing an installed icon pack
 */
data class IconPack(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

/**
 * Manager for handling custom icon packs
 * Supports common icon pack formats (Nova, ADW, Go Launcher, etc.)
 */
class IconPackManager(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    // Cache for loaded icon pack resources
    private var loadedIconPackPackage: String? = null
    private var loadedIconPackResources: Resources? = null
    private var iconPackComponentMap: MutableMap<String, String> = mutableMapOf()
    private var iconPackDrawableMap: MutableMap<String, String> = mutableMapOf()
    private var iconBackImages: MutableList<Bitmap> = mutableListOf()
    private var iconMaskImage: Bitmap? = null
    private var iconUponImage: Bitmap? = null
    private var iconScale: Float = 1.0f

    companion object {
        // Icon pack intent actions
        private val ICON_PACK_INTENTS = listOf(
            "com.novalauncher.THEME",
            "org.adw.launcher.THEMES",
            "org.adw.launcher.icons.ACTION_PICK_ICON",
            "com.dlto.atom.launcher.THEME",
            "com.anddoes.launcher.THEME",
            "com.teslacoilsw.launcher.THEME",
            "com.fede.launcher.THEME_ICONPACK",
            "com.gau.go.launcherex.theme",
            "com.gau.go.launcherex.icons",
            "net.oneplus.launcher.icons.ACTION_PICK_ICON"
        )
    }

    /**
     * Get list of all installed icon packs
     */
    fun getInstalledIconPacks(): List<IconPack> {
        val iconPacks = mutableListOf<IconPack>()
        val seenPackages = mutableSetOf<String>()

        for (intentAction in ICON_PACK_INTENTS) {
            val intent = Intent(intentAction)
            val resolveInfos: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)

            for (resolveInfo in resolveInfos) {
                val packageName = resolveInfo.activityInfo.packageName
                if (packageName !in seenPackages) {
                    seenPackages.add(packageName)
                    val label = resolveInfo.loadLabel(packageManager).toString()
                    val icon = resolveInfo.loadIcon(packageManager)
                    iconPacks.add(IconPack(packageName, label, icon))
                }
            }
        }

        return iconPacks.sortedBy { it.label }
    }

    /**
     * Load an icon pack by package name
     * Must be called before getting icons from the pack
     */
    fun loadIconPack(packageName: String): Boolean {
        if (packageName == loadedIconPackPackage) {
            return true // Already loaded
        }

        // Reset state
        iconPackComponentMap.clear()
        iconPackDrawableMap.clear()
        iconBackImages.clear()
        iconMaskImage = null
        iconUponImage = null
        iconScale = 1.0f

        try {
            loadedIconPackResources = packageManager.getResourcesForApplication(packageName)
            loadedIconPackPackage = packageName

            // Parse appfilter.xml
            parseAppFilterXml(packageName)

            return true
        } catch (e: Exception) {
            e.printStackTrace()
            loadedIconPackPackage = null
            loadedIconPackResources = null
            return false
        }
    }

    /**
     * Unload the current icon pack
     */
    fun unloadIconPack() {
        loadedIconPackPackage = null
        loadedIconPackResources = null
        iconPackComponentMap.clear()
        iconPackDrawableMap.clear()
        iconBackImages.clear()
        iconMaskImage = null
        iconUponImage = null
        iconScale = 1.0f
    }

    /**
     * Get icon for an app from the loaded icon pack
     * Returns null if no icon found in the pack
     */
    fun getIconForApp(packageName: String, activityName: String?): Drawable? {
        val resources = loadedIconPackResources ?: return null
        val iconPackPackage = loadedIconPackPackage ?: return null

        // Try to find icon by component
        val componentName = if (activityName != null) {
            ComponentName(packageName, activityName).toString()
        } else {
            null
        }

        var drawableName: String? = null

        // First try exact component match
        if (componentName != null) {
            drawableName = iconPackComponentMap[componentName]
        }

        // Try package name only
        if (drawableName == null) {
            drawableName = iconPackDrawableMap[packageName]
        }

        // Try to find by component key variations
        if (drawableName == null && componentName != null) {
            // Try lowercase
            drawableName = iconPackComponentMap[componentName.lowercase()]
        }

        if (drawableName != null) {
            try {
                val resourceId = resources.getIdentifier(drawableName, "drawable", iconPackPackage)
                if (resourceId != 0) {
                    return resources.getDrawable(resourceId, null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        return null
    }

    /**
     * Get icon for an app, applying icon pack transformations if no direct icon found
     * Falls back to the original icon with mask/background applied
     */
    fun getIconForAppWithFallback(
        packageName: String,
        activityName: String?,
        originalIcon: Drawable
    ): Drawable {
        // First try to get direct icon from pack
        val packIcon = getIconForApp(packageName, activityName)
        if (packIcon != null) {
            return packIcon
        }

        // If icon pack has mask/back images, apply them to original icon
        if (iconBackImages.isNotEmpty() || iconMaskImage != null || iconUponImage != null) {
            return applyIconPackTransformations(originalIcon)
        }

        // Return original icon
        return originalIcon
    }

    /**
     * Apply icon pack mask, background, and upon images to a drawable
     */
    private fun applyIconPackTransformations(originalIcon: Drawable): Drawable {
        val size = 192 // Standard icon size

        // Convert original icon to bitmap
        val originalBitmap = drawableToBitmap(originalIcon, (size * iconScale).toInt())

        // Create result bitmap
        val result = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)

        // Draw random back image
        if (iconBackImages.isNotEmpty()) {
            val backImage = iconBackImages.random()
            val scaledBack = Bitmap.createScaledBitmap(backImage, size, size, true)
            canvas.drawBitmap(scaledBack, 0f, 0f, null)
        }

        // Calculate position for centered scaled icon
        val scaledSize = (size * iconScale).toInt()
        val offset = (size - scaledSize) / 2f

        // Apply mask if available
        if (iconMaskImage != null) {
            val maskedIcon = applyMask(originalBitmap, iconMaskImage!!)
            canvas.drawBitmap(maskedIcon, offset, offset, null)
        } else {
            canvas.drawBitmap(originalBitmap, offset, offset, null)
        }

        // Draw upon image
        if (iconUponImage != null) {
            val scaledUpon = Bitmap.createScaledBitmap(iconUponImage!!, size, size, true)
            canvas.drawBitmap(scaledUpon, 0f, 0f, null)
        }

        return BitmapDrawable(context.resources, result)
    }

    /**
     * Apply a mask to a bitmap
     */
    private fun applyMask(icon: Bitmap, mask: Bitmap): Bitmap {
        val result = Bitmap.createBitmap(icon.width, icon.height, Bitmap.Config.ARGB_8888)
        val scaledMask = Bitmap.createScaledBitmap(mask, icon.width, icon.height, true)

        for (x in 0 until icon.width) {
            for (y in 0 until icon.height) {
                val maskPixel = scaledMask.getPixel(x, y)
                val maskAlpha = (maskPixel shr 24) and 0xff

                if (maskAlpha > 0) {
                    result.setPixel(x, y, icon.getPixel(x, y))
                }
            }
        }

        return result
    }

    /**
     * Convert drawable to bitmap
     */
    private fun drawableToBitmap(drawable: Drawable, size: Int): Bitmap {
        if (drawable is BitmapDrawable) {
            return Bitmap.createScaledBitmap(drawable.bitmap, size, size, true)
        }

        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Parse the appfilter.xml from the icon pack
     */
    private fun parseAppFilterXml(packageName: String) {
        val resources = loadedIconPackResources ?: return

        try {
            val resourceId = resources.getIdentifier("appfilter", "xml", packageName)
            if (resourceId != 0) {
                val parser = resources.getXml(resourceId)
                parseAppFilterFromParser(parser, packageName)
            } else {
                // Try to find appfilter.xml in assets
                parseAppFilterFromAssets(packageName)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Try assets as fallback
            parseAppFilterFromAssets(packageName)
        }
    }

    /**
     * Parse appfilter from XML parser
     */
    private fun parseAppFilterFromParser(parser: XmlPullParser, packageName: String) {
        val resources = loadedIconPackResources ?: return

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) {
                when (parser.name) {
                    "item" -> {
                        val component = parser.getAttributeValue(null, "component")
                        val drawable = parser.getAttributeValue(null, "drawable")

                        if (component != null && drawable != null) {
                            // Parse component format: ComponentInfo{package/activity}
                            val componentMatch = Regex("ComponentInfo\\{(.+)/(.+)\\}").find(component)
                            if (componentMatch != null) {
                                val (pkg, activity) = componentMatch.destructured
                                val componentName = ComponentName(pkg, activity).toString()
                                iconPackComponentMap[componentName] = drawable
                                iconPackDrawableMap[pkg] = drawable
                            }
                        }
                    }
                    "iconback" -> {
                        for (i in 0 until parser.attributeCount) {
                            val attrName = parser.getAttributeName(i)
                            if (attrName.startsWith("img")) {
                                val drawableName = parser.getAttributeValue(i)
                                loadIconPackBitmap(drawableName, packageName)?.let {
                                    iconBackImages.add(it)
                                }
                            }
                        }
                    }
                    "iconmask" -> {
                        val drawableName = parser.getAttributeValue(null, "img1")
                            ?: parser.getAttributeValue(null, "img")
                        if (drawableName != null) {
                            iconMaskImage = loadIconPackBitmap(drawableName, packageName)
                        }
                    }
                    "iconupon" -> {
                        val drawableName = parser.getAttributeValue(null, "img1")
                            ?: parser.getAttributeValue(null, "img")
                        if (drawableName != null) {
                            iconUponImage = loadIconPackBitmap(drawableName, packageName)
                        }
                    }
                    "scale" -> {
                        val factorStr = parser.getAttributeValue(null, "factor")
                        if (factorStr != null) {
                            iconScale = factorStr.toFloatOrNull() ?: 1.0f
                        }
                    }
                }
            }
            eventType = parser.next()
        }
    }

    /**
     * Try to parse appfilter.xml from assets
     */
    private fun parseAppFilterFromAssets(packageName: String) {
        try {
            val appContext = context.createPackageContext(packageName, Context.CONTEXT_IGNORE_SECURITY)
            val inputStream = appContext.assets.open("appfilter.xml")

            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = true
            val parser = factory.newPullParser()
            parser.setInput(inputStream, "UTF-8")

            parseAppFilterFromParser(parser, packageName)

            inputStream.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Load a bitmap from the icon pack resources
     */
    private fun loadIconPackBitmap(drawableName: String, packageName: String): Bitmap? {
        val resources = loadedIconPackResources ?: return null

        try {
            val resourceId = resources.getIdentifier(drawableName, "drawable", packageName)
            if (resourceId != 0) {
                val drawable = resources.getDrawable(resourceId, null)
                return drawableToBitmap(drawable, 192)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return null
    }

    /**
     * Check if an icon pack is currently loaded
     */
    fun isIconPackLoaded(): Boolean = loadedIconPackPackage != null

    /**
     * Get the currently loaded icon pack package name
     */
    fun getLoadedIconPackPackage(): String? = loadedIconPackPackage
}
