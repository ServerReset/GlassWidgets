package com.lordreset.glasswidgets

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lordreset.glasswidgets.ui.theme.GlassWidgetsTheme
import com.lordreset.glasswidgets.ui.theme.resolveDark

class MainActivity : ComponentActivity() {
    internal var shortcutHandler: ((KeyEvent) -> Boolean)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GlassWidgetsViewModel = viewModel()
            val settings by vm.settings.collectAsStateWithLifecycle()
            GlassWidgetsTheme(settings) {
                val view = LocalView.current
                val dark = resolveDark(settings, isSystemInDarkTheme())
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }
                GlassWidgetsApp(vm)
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (shortcutHandler?.invoke(event) ?: false) || super.onKeyDown(keyCode, event)
}
