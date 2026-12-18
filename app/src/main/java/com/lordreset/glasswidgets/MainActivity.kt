package com.lordreset.glasswidgets

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lordreset.glasswidgets.ui.theme.GlassWidgetsTheme
import com.lordreset.glasswidgets.ui.theme.resolveDark
import android.os.Build
import androidx.lifecycle.lifecycleScope
import androidx.xr.projected.ProjectedActivityCompat
import androidx.xr.projected.ProjectedInputEvent
import androidx.xr.projected.experimental.ExperimentalProjectedApi
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    internal var shortcutHandler: ((KeyEvent) -> Boolean)? = null
    private var shortcutAction by mutableStateOf<String?>(null)
    private var shortcutMediaUri by mutableStateOf<String?>(null)
    private var displayController: androidx.xr.projected.ProjectedDisplayController? = null

    @OptIn(ExperimentalProjectedApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        shortcutAction = intent?.getStringExtra(EXTRA_SHORTCUT)
        shortcutMediaUri = intent?.getStringExtra(EXTRA_MEDIA_URI)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            lifecycleScope.launch {
                runCatching {
                    displayController = androidx.xr.projected.ProjectedDisplayController.create(this@MainActivity)
                    displayController?.addPresentationModeChangedListener { flags ->
                        com.lordreset.glasswidgets.util.AppLog.d("Display", "presentation mode: $flags")
                    }
                }
            }
            lifecycleScope.launch {
                runCatching {
                    val compat = ProjectedActivityCompat.create(this@MainActivity)
                    try {
                        compat.projectedInputEvents.collect { event ->
                            com.lordreset.glasswidgets.util.AppLog.d("Input", "projected input: ${event.inputAction}")
                            if (event.inputAction == ProjectedInputEvent.ProjectedInputAction.TOGGLE_APP_CAMERA) {
                                shortcutAction = "capture"
                            }
                        }
                    } finally {
                        compat.close()
                    }
                }
            }
        }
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
                GlassWidgetsApp(
                    vm = vm,
                    shortcutAction = shortcutAction,
                    shortcutMediaUri = shortcutMediaUri,
                    onShortcutConsumed = {
                        shortcutAction = null
                        shortcutMediaUri = null
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        displayController?.close()
        displayController = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        shortcutAction = intent.getStringExtra(EXTRA_SHORTCUT)
        shortcutMediaUri = intent.getStringExtra(EXTRA_MEDIA_URI)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (shortcutHandler?.invoke(event) ?: false) || super.onKeyDown(keyCode, event)

    companion object {
        const val EXTRA_SHORTCUT = "shortcut_action"
        const val EXTRA_MEDIA_URI = "shortcut_media_uri"
    }
}
