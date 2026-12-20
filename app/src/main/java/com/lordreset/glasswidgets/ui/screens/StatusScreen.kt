package com.lordreset.glasswidgets.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.SpeechRecognizer
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.audio.GlassesSpeech
import com.lordreset.glasswidgets.audio.GlassesSpeaker
import com.lordreset.glasswidgets.data.FRAME_OPTIONS
import com.lordreset.glasswidgets.data.FrameOption
import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.diagnosticsLines
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.GlassesStatusCache
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.MediaRepository
import com.lordreset.glasswidgets.data.availabilityLabel
import com.lordreset.glasswidgets.data.companionLabel
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.capabilityLabel
import com.lordreset.glasswidgets.data.formatDuration
import com.lordreset.glasswidgets.data.hasMediaPermission
import com.lordreset.glasswidgets.data.isStale
import com.lordreset.glasswidgets.data.statusLine
import com.lordreset.glasswidgets.data.statusSpeech
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.AnimatedAlertDialog
import com.lordreset.glasswidgets.ui.components.EmphasizedDecelerate
import com.lordreset.glasswidgets.ui.components.MotionMedium
import com.lordreset.glasswidgets.util.AppLog
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.PillTone
import com.lordreset.glasswidgets.ui.components.SettingsGroup
import com.lordreset.glasswidgets.ui.components.SettingsRow
import com.lordreset.glasswidgets.ui.components.StatusPill
import com.lordreset.glasswidgets.ui.theme.ChipShape
import com.lordreset.glasswidgets.ui.theme.TileShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import androidx.core.net.toUri
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.shape.CircleShape
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun StatusScreen(
    vm: GlassWidgetsViewModel,
    adaptive: AdaptiveState,
    onRequestPermissions: () -> Unit,
    onOpenMedia: (MediaItem?) -> Unit,
    onOpenSettings: () -> Unit,
    frame: FrameOption = FRAME_OPTIONS.first(),
) {
    val status = vm.status
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showDiagnostics by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    val openCompanion = { vm.openGlassesApp(context) }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .widthIn(max = adaptive.contentMaxWidth)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = if (adaptive.mode == LayoutMode.COMPACT) 16.dp else 100.dp,
                    top = 20.dp,
                    bottom = if (adaptive.mode == LayoutMode.COMPACT) 120.dp else 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Entrance(0) {
                GlassesHeader(
                    status = status,
                    refreshing = vm.refreshing,
                    onRefresh = { vm.refresh(scope) },
                    frame = frame,
                )
            }
            Entrance(1) {
                ImportsCard(
                    status = status,
                    permission = hasMediaPermission(context),
                    onRequestPermissions = onRequestPermissions,
                    onOpenMedia = onOpenMedia,
                )
            }
            Entrance(2) { VoiceCard(status = status) }
            SettingsGroup {
                SettingsRow(Icons.Outlined.PhotoCamera, "Camera", onClick = { vm.captureFromGlasses(scope, lifecycleOwner) })
                SettingsRow(Icons.Outlined.AutoAwesome, "AI assistants", showDivider = false, onClick = {
                    vm.askGemini(context, null)
                })
            }
            SettingsGroup {
                SettingsRow(Icons.Outlined.Notifications, "Notifications", onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                    }
                })
                SettingsRow(Icons.Outlined.Tune, "Advanced features", onClick = onOpenSettings)
                SettingsRow(Icons.Outlined.AccessibilityNew, "Accessibility", showDivider = false, onClick = onOpenSettings)
            }
            SettingsGroup {
                SettingsRow(Icons.Outlined.LocationOn, "Find my glasses", onClick = { openCompanion() })
                SettingsRow(Icons.Outlined.Lightbulb, "Tips and user guide", onClick = { openCompanion() })
                SettingsRow(Icons.Outlined.Storefront, "Store", showDivider = false, onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, "https://store.google.com".toUri()))
                    }
                })
            }
            SettingsGroup {
                SettingsRow(Icons.Outlined.MonitorHeart, "Diagnostics", showDivider = false, onClick = { showDiagnostics = true })
            }
            SettingsGroup {
                SettingsRow(Icons.Outlined.RestartAlt, "Reset", onClick = { openCompanion() })
                SettingsRow(Icons.Outlined.SystemUpdate, "Glasses software update", onClick = { openCompanion() })
                SettingsRow(Icons.Outlined.Info, "About glasses", showDivider = false, onClick = { showAbout = true })
            }
            WidgetCard(onAddWidget = { vm.requestStatusWidget() }, onRefresh = { vm.refresh(scope) })
        }
    }

    DiagnosticsDialog(
        visible = showDiagnostics,
        status = status,
        projectedServiceAvailable = vm.projectedServiceAvailable,
        companion = vm.companionPackage(),
        onDismiss = { showDiagnostics = false },
        onRefresh = { vm.refresh(scope) },
        onOpenLogs = {
            showDiagnostics = false
            showLog = true
        },
    )
    AboutDialog(visible = showAbout, status = status, onDismiss = { showAbout = false })
    LogDialog(visible = showLog, onDismiss = { showLog = false })
}

/** Fades and lifts its content in, staggered by [index] - the page's first paint. */
@Composable
private fun Entrance(index: Int, content: @Composable () -> Unit) {
    var shown by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        shown = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "entranceAlpha",
    )
    val lift by animateDpAsState(
        targetValue = if (shown) 0.dp else 16.dp,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "entranceLift",
    )
    Box(Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = lift.toPx()
    }) { content() }
}

/** The companion-style header: big title, real glasses photo, name and battery. */
@Composable
private fun GlassesHeader(status: GlassesStatus?, refreshing: Boolean, onRefresh: () -> Unit, frame: FrameOption) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (refreshing) {
                LoadingIndicator(Modifier.size(22.dp))
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh status")
                }
            }
        }
        Image(
            painterResource(frame.drawable),
            contentDescription = "Your glasses",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(150.dp).padding(top = 10.dp),
        )
        Text(
            (status?.deviceName ?: "Your glasses").uppercase(),
            style = MaterialTheme.typography.labelLarge,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.BatteryFull, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                batteryLabel(status?.batteryLevel, status?.charging),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (status?.charging == true) {
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.Bolt, contentDescription = "Charging", modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(16.dp))
            StatusPill(
                text = availabilityLabel(status?.availability ?: GlassesAvailability.DISCONNECTED),
                tone = when (status?.availability) {
                    GlassesAvailability.IN_USE, GlassesAvailability.CONNECTED -> PillTone.GOOD
                    else -> PillTone.NEUTRAL
                },
            )
        }
        val batteryProgress by animateFloatAsState(
            targetValue = (status?.batteryLevel ?: 0) / 100f,
            animationSpec = tween(600, easing = EmphasizedDecelerate),
            label = "battery",
        )
        LinearWavyProgressIndicator(
            progress = { batteryProgress },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(12.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            val lastSeen = GlassesStatusCache.lastSeenLabel(GlassesStatusCache.read(context))
            Text(
                statusLine(status?.availability ?: GlassesAvailability.DISCONNECTED, status?.deviceName) +
                    if (lastSeen.isEmpty()) "" else " · $lastSeen",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            val updatedAt = status?.updatedAtEpochMs
            val stale = updatedAt != null && isStale(updatedAt, System.currentTimeMillis())
            Text(
                "Updated ${timeLabel(updatedAt)}" + if (stale) " · may be stale" else "",
                style = MaterialTheme.typography.labelSmall,
                color = if (stale) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Imported photos and videos, like the companion's carousel with View all. */
@Composable
private fun ImportsCard(
    status: GlassesStatus?,
    permission: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenMedia: (MediaItem?) -> Unit,
) {
    val glasses = status?.glassesMedia.orEmpty()
    val strip = glasses.ifEmpty { status?.recentMedia.orEmpty() }
    Card(
        modifier = Modifier.animateContentSize(),
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Imported photos and videos",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                if (strip.isNotEmpty()) {
                    TextButton(onClick = { onOpenMedia(null) }) { Text("View all") }
                }
            }
            when {
                !permission -> {
                    Text(
                        "Photo and video access is off, so imports can't be shown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    OutlinedButton(onClick = onRequestPermissions, modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("Allow media access")
                    }
                }
                strip.isEmpty() -> {
                    Text(
                        "No media yet. Photos and videos the glasses send land in DCIM/Glasses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                else -> LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(strip, key = { it.uri }) { item ->
                        MediaTile(item = item, modifier = Modifier.size(96.dp).animateItem(), onClick = { onOpenMedia(item) })
                    }
                }
            }
        }
    }
}

/** Speech from the glasses mic, spoken back through the glasses. */
@Composable
private fun VoiceCard(status: GlassesStatus?) {
    val context = LocalContext.current
    val speech = remember { GlassesSpeech(context) }
    val speaker = remember { GlassesSpeaker(context) }
    var listening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    val connected = status?.availability == GlassesAvailability.CONNECTED ||
        status?.availability == GlassesAvailability.IN_USE
    DisposableEffect(Unit) {
        speaker.start()
        onDispose {
            recognizer?.destroy()
            speaker.shutdown()
        }
    }
    // Never listen through the phone's mic behind the user's back: if the
    // glasses drop, stop the recognizer and drop any transcript.
    LaunchedEffect(connected) {
        if (!connected) {
            recognizer?.stopListening()
            listening = false
            transcript = ""
        }
    }
    Card(
        modifier = Modifier.animateContentSize(),
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Voice", style = MaterialTheme.typography.titleMedium)
            Text(
                if (!connected) {
                    "Connect your glasses to use the glasses mic and speaker."
                } else {
                    "Speech from the glasses mic, spoken back through the glasses."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (connected) {
                val audioDevices = status?.audioDeviceNames.orEmpty()
                Text(
                    if (audioDevices.isEmpty()) {
                        "Using this phone\'s speaker and microphone."
                    } else {
                        "Audio · ${audioDevices.joinToString(" · ")}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    enabled = connected && (listening || speech.isAvailable()),
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        if (listening) {
                            AppLog.i("Voice", "stop requested")
                            recognizer?.stopListening()
                            listening = false
                        } else {
                            AppLog.i("Voice", "listen start (glasses connected=$connected)")
                            recognizer?.destroy()
                            recognizer = speech.start(
                                onReady = { listening = true; AppLog.d("Voice", "listening") },
                                onPartial = { transcript = it; AppLog.v("Voice", "partial: ${it.take(80)}") },
                                onResult = { transcript = it; listening = false; AppLog.i("Voice", "result: ${it.take(120)}") },
                                onError = { transcript = it; listening = false; AppLog.w("Voice", "error: $it") },
                                onDone = { listening = false; AppLog.d("Voice", "done") },
                            )
                        }
                    },
                ) {
                    Icon(if (listening) Icons.Filled.MicOff else Icons.Filled.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (listening) "Stop" else "Listen")
                }
                val speaking by speaker.speaking.collectAsStateWithLifecycle()
                OutlinedButton(
                    enabled = connected,
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        if (speaking) {
                            AppLog.d("Voice", "speak stop")
                            speaker.stop()
                        } else {
                            val line = statusSpeech(status ?: GlassesStatus())
                            AppLog.i("Voice", "speak: ${line.take(120)}")
                            speaker.speak(line)
                        }
                    },
                ) {
                    Icon(Icons.Filled.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (speaking) "Stop" else "Speak")
                }
            }
            if (connected && transcript.isNotBlank()) {
                Text(transcript, style = MaterialTheme.typography.bodyMedium)
            }
            if (!speech.isAvailable()) {
                Text(
                    "Speech recognition isn't available on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsDialog(
    visible: Boolean,
    status: GlassesStatus?,
    projectedServiceAvailable: Boolean,
    companion: String? = null,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLogs: () -> Unit = {},
) {
    val context = LocalContext.current
    val updatedLabel = timeLabel(status?.updatedAtEpochMs)
    AnimatedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            val clipboard = LocalClipboardManager.current
            var copied by remember { mutableStateOf(false) }
            val updatedLabel = timeLabel(status?.updatedAtEpochMs)
            Row {
                TextButton(onClick = onOpenLogs) { Text("Logs") }
                TextButton(
                    onClick = {
                        clipboard.setText(
                            AnnotatedString(
                                diagnosticsLines(status, projectedServiceAvailable, updatedLabel).joinToString("\n"),
                            ),
                        )
                        copied = true
                    },
                ) { Text(if (copied) "Copied" else "Copy") }
            }
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Diagnostics", modifier = Modifier.weight(1f))
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                }
                IconButton(
                    onClick = {
                        val report = diagnosticsLines(status, projectedServiceAvailable, updatedLabel)
                            .joinToString("\n")
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, report)
                        context.startActivity(Intent.createChooser(send, "Share diagnostics"))
                    },
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share report")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DiagnosticLine("Device", status?.deviceName ?: "None reported")
                DiagnosticLine("Availability", availabilityLabel(status?.availability ?: GlassesAvailability.DISCONNECTED))
                DiagnosticLine("Battery", batteryLabel(status?.batteryLevel, status?.charging))
                DiagnosticLine("Audio", status?.audioDeviceNames?.joinToString(", ")?.ifBlank { null } ?: "None reported")
                DiagnosticLine("Capabilities", capabilityLabel(status?.capabilityNames.orEmpty()).ifBlank { "None reported" })
                DiagnosticLine("Projected service", if (projectedServiceAvailable) "Available" else "Not on this phone")
                DiagnosticLine("Companion", companionLabel(companion))
                DiagnosticLine("Updated", timeLabel(status?.updatedAtEpochMs))
            }
        },
    )
}

@Composable
private fun AboutDialog(visible: Boolean, status: GlassesStatus?, onDismiss: () -> Unit) {
    AnimatedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        title = { Text("About glasses") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DiagnosticLine("Name", status?.deviceName ?: "None reported")
                DiagnosticLine("Platform", "Android XR projected eyewear")
                DiagnosticLine("Status", availabilityLabel(status?.availability ?: GlassesAvailability.DISCONNECTED))
                Text(
                    "GlassWidgets reads this information from Android XR's projected service on your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        },
    )
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun WidgetCard(onAddWidget: () -> Unit, onRefresh: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Home screen widget", style = MaterialTheme.typography.titleMedium)
            Text(
                "Battery, connection and imports, always on your home screen.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box {
                SplitButtonLayout(
                    leadingButton = {
                        SplitButtonDefaults.LeadingButton(onClick = onAddWidget) {
                            Icon(Icons.Filled.Widgets, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Add status widget")
                        }
                    },
                    trailingButton = {
                        SplitButtonDefaults.TrailingButton(
                            checked = menuOpen,
                            onCheckedChange = { menuOpen = it },
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More widget actions")
                        }
                    },
                )
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Refresh status") },
                        leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onRefresh()
                        },
                    )
                }
            }
        }
    }
}

/** Square thumbnail used by the dashboard and the media gallery. */
@Composable
fun MediaTile(
    item: MediaItem?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val bitmap = rememberMediaThumbnail(item)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(MaterialShapes.Cookie4Sided.toShape())
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(
                when {
                    item == null -> Modifier
                    onLongClick != null -> Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                    else -> Modifier.clickableSlot(onClick)
                },
            )
            .then(
                if (selected) {
                    Modifier
                        .border(3.dp, MaterialTheme.colorScheme.primary, MaterialShapes.Cookie4Sided.toShape())
                        .semantics { this.selected = true }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .size(22.dp),
            )
        }
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = when {
                    item == null -> "Import"
                    item.isVideo -> "Video import: ${item.displayName}"
                    else -> "Photo import: ${item.displayName}"
                },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                if (item?.isVideo == true) Icons.Filled.PlayArrow else Icons.Filled.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item?.isVideo == true) {
            Text(
                formatDuration(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(ChipShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

private fun Modifier.clickableSlot(onClick: () -> Unit): Modifier =
    this.clickable(onClickLabel = "Open", role = Role.Button, onClick = onClick)

@Composable
fun rememberMediaThumbnail(item: MediaItem?, sizePx: Int = 256): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(item?.uri, sizePx) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item?.uri, sizePx) {
        bitmap = if (item == null) {
            null
        } else {
            withContext(Dispatchers.IO) { MediaRepository(context).thumbnail(item.uri.toUri(), sizePx) }
        }
    }
    return bitmap
}

@Composable
private fun timeLabel(epochMs: Long?): String =
    remember(epochMs) {
        epochMs?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) } ?: "never"
    }
