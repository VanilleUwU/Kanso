package com.vanilletee.kanso

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.vanilletee.kanso.ui.screen.LauncherScreen
import com.vanilletee.kanso.ui.theme.KansoTheme
import com.vanilletee.kanso.ui.viewmodel.LauncherViewModel

/**
 * Main launcher activity with Material You 3 Expressive design
 */
class MainActivity : ComponentActivity() {
    private var cachedViewModel: LauncherViewModel? = null

    /**
     * BroadcastReceiver to listen for package installation/uninstallation events.
     * Ensures UI updates when apps are added or removed from the system.
     */
    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_PACKAGE_ADDED,
                Intent.ACTION_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGE_REPLACED,
                Intent.ACTION_PACKAGE_CHANGED -> {
                    // Reload apps to reflect system changes
                    cachedViewModel?.reloadAppsWithIconPack()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make window transparent to show wallpaper
        window.setBackgroundDrawableResource(android.R.color.transparent)

        // Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            val viewModel: LauncherViewModel = viewModel()

            // Cache the viewModel reference for use in lifecycle methods
            cachedViewModel = viewModel

            // Collect dynamic colors setting reactively
            val useDynamicColors by viewModel.useDynamicColors.collectAsStateWithLifecycle()

            KansoTheme(dynamicColor = useDynamicColors) {
                LauncherScreen(
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                )
            }
        }

        // Register package change receiver
        registerPackageChangeReceiver()
    }

    override fun onResume() {
        super.onResume()
        // Reload apps when returning to launcher
        // This ensures new apps, uninstalled apps, and icon pack changes are reflected
        cachedViewModel?.reloadAppsWithIconPack()
    }

    override fun onDestroy() {
        super.onDestroy()
        // Unregister receiver to prevent memory leaks
        try {
            unregisterReceiver(packageChangeReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver was not registered, ignore
        }
        cachedViewModel = null
    }

    /**
     * Register broadcast receiver for package changes.
     * Listens for app installation, uninstallation, and updates.
     */
    private fun registerPackageChangeReceiver() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        registerReceiver(packageChangeReceiver, filter)
    }
}
