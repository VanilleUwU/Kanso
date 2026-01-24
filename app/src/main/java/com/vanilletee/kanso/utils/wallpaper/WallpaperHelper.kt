package com.vanilletee.kanso.utils.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Utility class for managing wallpaper operations
 */
class WallpaperHelper(private val context: Context) {

    private val wallpaperManager: WallpaperManager =
        WallpaperManager.getInstance(context)

    companion object {
        private const val TAG = "WallpaperHelper"
        private const val MAX_WALLPAPER_SIZE = 2048
    }

    /**
     * Set wallpaper from image URI (from gallery picker)
     */
    suspend fun setWallpaperFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val bitmap = BitmapFactory.decodeStream(inputStream)
                if (bitmap != null) {
                    val scaledBitmap = scaleBitmapIfNeeded(bitmap)
                    wallpaperManager.setBitmap(scaledBitmap)
                    if (scaledBitmap != bitmap) {
                        scaledBitmap.recycle()
                    }
                    bitmap.recycle()
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("Failed to decode image"))
                }
            } ?: Result.failure(IOException("Failed to open image stream"))
        } catch (e: Exception) {
            Log.e(TAG, "Error setting wallpaper from URI", e)
            Result.failure(e)
        }
    }

    /**
     * Set wallpaper from bitmap
     */
    suspend fun setWallpaperFromBitmap(bitmap: Bitmap): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val scaledBitmap = scaleBitmapIfNeeded(bitmap)
            wallpaperManager.setBitmap(scaledBitmap)
            if (scaledBitmap != bitmap) {
                scaledBitmap.recycle()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting wallpaper from bitmap", e)
            Result.failure(e)
        }
    }

    /**
     * Set solid color wallpaper
     */
    suspend fun setColorWallpaper(color: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Create a small bitmap with the color (WallpaperManager will scale it)
            val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(color)
            wallpaperManager.setBitmap(bitmap)
            bitmap.recycle()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting color wallpaper", e)
            Result.failure(e)
        }
    }

    /**
     * Clear wallpaper (reset to system default)
     */
    suspend fun clearWallpaper(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            wallpaperManager.clear()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing wallpaper", e)
            Result.failure(e)
        }
    }

    /**
     * Scale bitmap if it exceeds maximum wallpaper size
     */
    private fun scaleBitmapIfNeeded(bitmap: Bitmap): Bitmap {
        val width = bitmap.width
        val height = bitmap.height

        if (width <= MAX_WALLPAPER_SIZE && height <= MAX_WALLPAPER_SIZE) {
            return bitmap
        }

        val scale = minOf(
            MAX_WALLPAPER_SIZE.toFloat() / width,
            MAX_WALLPAPER_SIZE.toFloat() / height
        )

        val newWidth = (width * scale).toInt()
        val newHeight = (height * scale).toInt()

        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /**
     * Check if wallpaper can be set
     */
    fun isWallpaperSupported(): Boolean {
        return wallpaperManager.isWallpaperSupported
    }

    /**
     * Check if SET_WALLPAPER permission is available
     */
    fun hasWallpaperPermission(): Boolean {
        return try {
            wallpaperManager.isWallpaperSupported
        } catch (e: SecurityException) {
            false
        }
    }
}
