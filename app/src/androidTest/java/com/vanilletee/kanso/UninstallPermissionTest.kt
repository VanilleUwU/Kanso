package com.vanilletee.kanso

import android.Manifest
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class UninstallPermissionTest {
    @Test
    fun launcherMayRequestButNotSilentlyPerformUninstall() {
        val launcher = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(PackageManager.PERMISSION_GRANTED,
            launcher.checkSelfPermission(Manifest.permission.REQUEST_DELETE_PACKAGES))
        assertEquals(PackageManager.PERMISSION_DENIED,
            launcher.checkSelfPermission(Manifest.permission.DELETE_PACKAGES))
    }
}
