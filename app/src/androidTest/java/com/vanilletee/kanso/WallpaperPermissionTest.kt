package com.vanilletee.kanso

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperPermissionTest {
    @Suppress("DEPRECATION") // The launcher supports API 31 and 32.
    @Test
    fun wallpaperUsesSelectedImagesWithoutPhotoLibraryPermission() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        val permissions = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty()
        assertTrue(Manifest.permission.SET_WALLPAPER in permissions)
        assertFalse(Manifest.permission.READ_MEDIA_IMAGES in permissions)
        assertFalse(Manifest.permission.READ_EXTERNAL_STORAGE in permissions)
    }
}
