package com.lordreset.glasswidgets

import android.Manifest
import android.content.Intent
import android.os.Build
import android.view.KeyEvent
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.VerticalFloatingToolbar
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lordreset.glasswidgets.data.frameOption
import com.lordreset.glasswidgets.ui.components.EmphasizedAccelerate
import com.lordreset.glasswidgets.ui.components.EmphasizedDecelerate
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.MotionMedium
import com.lordreset.glasswidgets.ui.components.MotionShort
import com.lordreset.glasswidgets.ui.components.rememberAdaptiveState
import com.lordreset.glasswidgets.ui.screens.MediaScreen
import com.lordreset.glasswidgets.ui.screens.SettingsScreen
import com.lordreset.glasswidgets.ui.screens.ShortcutsDialog
import com.lordreset.glasswidgets.ui.screens.StatusScreen
import com.lordreset.glasswidgets.util.AppLog
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private data class Destination(val label: String, val icon: ImageVector)

private val destinations = listOf(
    Destination("Status", Icons.Filled.Visibility),
    Destination("Media", Icons.Filled.PhotoLibrary),
    Destination("Settings", Icons.Filled.Settings),
)

@Composable
fun GlassWidgetsApp(
    vm: GlassWidgetsViewModel,
    shortcutAction: String? = null,
    shortcutMediaUri: String? = null,
    onShortcutConsumed: () -> Unit = {},
) {
    val adaptive = rememberAdaptiveState()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showShortcuts by rememberSaveable { mutableStateOf(false) }
    var pendingMediaUri by rememberSaveable { mutableStateOf<String?>(null) }
    val settings by vm.settings.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val runtimePermissions = remember {
        buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_IMAGES)
                add(Manifest.permission.READ_MEDIA_VIDEO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    add(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
                }
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
        }.toTypedArray()
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        AppLog.i("Permissions", "result: ${granted.entries.joinToString { "${it.key.substringAfterLast('.')}=${it.value}" }}")
        vm.refresh(scope)
    }
    val requestPermissions: () -> Unit = {
        val missing = runtimePermissions.filter {
            ContextCompat.checkSelfPermission(context, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            vm.refresh(scope)
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    LaunchedEffect(Unit) { requestPermissions() }

    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(shortcutAction) {
        when (shortcutAction) {
            "capture" -> {
                AppLog.i("Shortcut", "capture")
                vm.captureFromGlasses(scope, lifecycleOwner)
                onShortcutConsumed()
            }
            "media" -> {
                AppLog.i("Shortcut", "media $shortcutMediaUri")
                pendingMediaUri = shortcutMediaUri
                tab = 1
                onShortcutConsumed()
            }
            "gemini" -> {
                AppLog.i("Shortcut", "gemini")
                vm.askGemini(context, null)
                onShortcutConsumed()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                AppLog.d("Lifecycle", "resumed; refreshing")
                vm.refresh(scope)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(tab) {
        AppLog.d("Nav", "tab=$tab (${destinations.getOrNull(tab)?.label})")
        if (tab != 0) return@LaunchedEffect
        vm.refresh(scope)
        while (isActive) {
            delay(30_000)
            vm.refresh(scope)
        }
    }

    LaunchedEffect(vm.message) {
        val message = vm.message
        if (message != null) {
            snackbar.showSnackbar(message)
            vm.clearMessage()
        }
    }

    val shortcuts: (KeyEvent) -> Boolean = { event ->
        if (event.action == KeyEvent.ACTION_DOWN) {
            when {
                event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_R -> {
                    vm.refresh(scope); true
                }
                event.keyCode == KeyEvent.KEYCODE_1 -> { tab = 0; true }
                event.keyCode == KeyEvent.KEYCODE_2 -> { tab = 1; true }
                event.keyCode == KeyEvent.KEYCODE_3 -> { tab = 2; true }
                event.keyCode == KeyEvent.KEYCODE_SLASH && event.isShiftPressed -> {
                    showShortcuts = true; true
                }
                else -> false
            }
        } else {
            false
        }
    }
    RegisterShortcutHandler(shortcuts)

    Scaffold(snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AnimatedContent(
                targetState = tab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enter = slideInHorizontally(
                        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
                    ) { width -> (width / 10) * if (forward) 1 else -1 } +
                        fadeIn(tween(MotionMedium, easing = EmphasizedDecelerate))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(MotionShort, easing = EmphasizedAccelerate),
                    ) { width -> (-width / 10) * if (forward) 1 else -1 } +
                        fadeOut(tween(MotionShort, easing = EmphasizedAccelerate))
                    enter togetherWith exit
                },
                label = "page",
            ) { page ->
                when (page) {
                    0 -> StatusScreen(
                        vm = vm,
                        adaptive = adaptive,
                        onRequestPermissions = requestPermissions,
                        onOpenMedia = { item ->
                            pendingMediaUri = item?.uri
                            tab = 1
                        },
                        onOpenSettings = { tab = 2 },
                        frame = frameOption(settings.frame),
                    )
                    1 -> MediaScreen(
                        vm = vm,
                        adaptive = adaptive,
                        onRequestPermissions = requestPermissions,
                        initialItemUri = pendingMediaUri,
                        onInitialItemConsumed = { pendingMediaUri = null },
                        sortOrder = settings.mediaSort,
                        onSortChange = { order -> vm.updateSettings { it.copy(mediaSort = order) } },
                    )
                    else -> SettingsScreen(
                        vm = vm,
                        settings = settings,
                        adaptive = adaptive,
                        onShowShortcuts = { showShortcuts = true },
                    )
                }
            }

            if (adaptive.mode == LayoutMode.COMPACT) {
                FloatingNavBar(
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp),
                )
            } else {
                FloatingNavRail(
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp),
                )
            }
        }
    }

    ShortcutsDialog(visible = showShortcuts, onDismiss = { showShortcuts = false })
}

/**
 * The keyboard combos must work before any Compose node holds focus, so the
 * handler is also installed on the Activity and consumed there.
 */
@Composable
fun RegisterShortcutHandler(handler: (KeyEvent) -> Boolean) {
    val activity = LocalActivity.current as? MainActivity
    val latest = rememberUpdatedState(handler)
    DisposableEffect(activity) {
        val dispatcher: (KeyEvent) -> Boolean = { latest.value(it) }
        activity?.shortcutHandler = dispatcher
        onDispose {
            if (activity?.shortcutHandler === dispatcher) activity.shortcutHandler = null
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FloatingNavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {},
    ) {
        destinations.forEachIndexed { index, destination ->
            NavButton(
                label = destination.label,
                icon = destination.icon,
                selected = index == selected,
                onClick = { onSelect(index) },
                unselectedTint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FloatingNavRail(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    VerticalFloatingToolbar(
        expanded = true,
        modifier = modifier,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {},
    ) {
        destinations.forEachIndexed { index, destination ->
            NavButton(
                label = destination.label,
                icon = destination.icon,
                selected = index == selected,
                onClick = { onSelect(index) },
                unselectedTint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NavButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    unselectedTint: Color,
) {
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        targetValue = if (selected) colors.secondaryContainer else Color.Transparent,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "navContainer",
    )
    val tint by animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else unselectedTint,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "navTint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "navScale",
    )
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(label) } },
        state = rememberTooltipState(),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .semantics {
                    contentDescription = label
                    this.selected = selected
                },
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(container),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.scale(iconScale),
                )
            }
        }
    }
}
