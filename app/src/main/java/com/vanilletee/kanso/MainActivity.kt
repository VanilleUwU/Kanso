package com.vanilletee.kanso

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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Make window transparent to show wallpaper
        window.setBackgroundDrawableResource(android.R.color.transparent)

        // Enable edge-to-edge display
        enableEdgeToEdge()

        setContent {
            val viewModel: LauncherViewModel = viewModel()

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
    }

    override fun onResume() {
        super.onResume()
        // Reload apps when returning to launcher
        // This ensures new apps and uninstalled apps are reflected
    }
}
