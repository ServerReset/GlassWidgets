package com.lordreset.glasswidgets.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import android.speech.SpeechRecognizer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.audio.GlassesSpeech
import com.lordreset.glasswidgets.audio.GlassesSpeaker
import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.MediaRepository
import com.lordreset.glasswidgets.data.availabilityLabel
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.capabilityLabel
import com.lordreset.glasswidgets.data.hasMediaPermission
import com.lordreset.glasswidgets.data.paddedSlots
import com.lordreset.glasswidgets.data.statusLine
import com.lordreset.glasswidgets.data.statusSpeech
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.PageHeader
import com.lordreset.glasswidgets.ui.components.PillTone
import com.lordreset.glasswidgets.ui.components.StatusPill
import com.lordreset.glasswidgets.ui.theme.ChipShape
import com.lordreset.glasswidgets.ui.theme.SmallTileShape
import com.lordreset.glasswidgets.ui.theme.TileShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun StatusScreen(
    vm: GlassWidgetsViewModel,
    adaptive: AdaptiveState,
    onRequestPermissions: () -> Unit,
    onOpenMedia: () -> Unit,
) {
    val status = vm.status
    val context = LocalContext.current
    val mediaPermission = hasMediaPermission(context)
    val scope = rememberCoroutineScope()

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PageHeader(
                eyebrow = "Android XR",
                title = "Your glasses",
                subtitle = "Live status from the Intelligent Eyewear.",
            )
            BatteryCard(status = status, refreshing = vm.refreshing, onRefresh = { vm.refresh(scope) })
            FromGlassesCard(
                status = status,
                permission = mediaPermission,
                onRequestPermissions = onRequestPermissions,
                onOpenMedia = onOpenMedia,
            )
            GlassesCard(status = status, vm = vm, onOpenGlassesApp = { vm.openGlassesApp(context) })
            WidgetCard(onAddWidget = { vm.requestStatusWidget() })
        }
    }
}

@Composable
private fun BatteryCard(status: GlassesStatus?, refreshing: Boolean, onRefresh: () -> Unit) {
    val context = LocalContext.current
    val speaker = remember { GlassesSpeaker(context) }
    DisposableEffect(speaker) {
        speaker.start()
        onDispose { speaker.shutdown() }
    }
    ElevatedCard(
        shape = TileShape,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                painterResource(R.drawable.ic_glasses_hero),
                contentDescription = "Eyewear illustration",
                modifier = Modifier.fillMaxWidth().height(96.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Battery", style = MaterialTheme.typography.titleSmall)
                    Text(
                        batteryLabel(status?.batteryLevel, status?.charging),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                    )
                }
                StatusPill(
                    text = availabilityLabel(status?.availability ?: GlassesAvailability.DISCONNECTED),
                    tone = when (status?.availability) {
                        GlassesAvailability.IN_USE, GlassesAvailability.CONNECTED -> PillTone.GOOD
                        else -> PillTone.NEUTRAL
                    },
                )
            }
            LinearProgressIndicator(
                progress = { (status?.batteryLevel ?: 0) / 100f },
                modifier = Modifier.fillMaxWidth().height(10.dp).clip(ChipShape),
            )
            Text(
                statusLine(status?.availability ?: GlassesAvailability.DISCONNECTED, status?.deviceName),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (refreshing) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    "Updated ${timeLabel(status?.updatedAtEpochMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { speaker.speak(statusSpeech(status ?: GlassesStatus())) }) { Text("Speak") }
                TextButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
    }
}

@Composable
private fun FromGlassesCard(
    status: GlassesStatus?,
    permission: Boolean,
    onRequestPermissions: () -> Unit,
    onOpenMedia: () -> Unit,
) {
    val glasses = status?.glassesMedia.orEmpty()
    val strip = glasses.ifEmpty { status?.recentMedia.orEmpty() }
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (glasses.isEmpty()) "Recent imports" else "From the glasses",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "${glasses.size} from glasses",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            when {
                !permission -> {
                    Text(
                        "Photo and video access is off, so imports can't be shown.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onRequestPermissions) { Text("Allow media access") }
                }
                strip.isEmpty() -> {
                    Text(
                        "No media yet. Photos and videos the glasses send land in DCIM/Glasses.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paddedSlots(strip, 3).forEach { item ->
                        MediaTile(item = item, modifier = Modifier.weight(1f), onClick = onOpenMedia)
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassesCard(status: GlassesStatus?, vm: GlassWidgetsViewModel, onOpenGlassesApp: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val speech = remember { GlassesSpeech(context) }
    var listening by remember { mutableStateOf(false) }
    var transcript by remember { mutableStateOf("") }
    var recognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    DisposableEffect(Unit) { onDispose { recognizer?.destroy() } }
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Glasses", style = MaterialTheme.typography.titleMedium)
            Text(
                statusLine(status?.availability ?: GlassesAvailability.DISCONNECTED, status?.deviceName),
                style = MaterialTheme.typography.bodyLarge,
            )
            if (status?.capabilityNames?.isNotEmpty() == true) {
                Text(
                    "Capabilities · ${capabilityLabel(status.capabilityNames)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (status?.audioDeviceNames?.isNotEmpty() == true) {
                Text(
                    "Audio · ${status.audioDeviceNames.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.captureFromGlasses(scope, lifecycleOwner) }) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Capture")
                }
                OutlinedButton(
                    enabled = listening || speech.isAvailable(),
                    onClick = {
                        if (listening) {
                            recognizer?.stopListening()
                            listening = false
                        } else {
                            recognizer?.destroy()
                            recognizer = speech.start(
                                onReady = { listening = true },
                                onPartial = { transcript = it },
                                onResult = { transcript = it; listening = false },
                                onError = { transcript = it; listening = false },
                                onDone = { listening = false },
                            )
                        }
                    },
                ) {
                    Icon(
                        if (listening) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (listening) "Stop" else "Listen")
                }
            }
            if (transcript.isNotBlank()) {
                Text(transcript, style = MaterialTheme.typography.bodyMedium)
            }
            OutlinedButton(onClick = { vm.askGemini(context, transcript.takeIf { it.isNotBlank() }) }) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ask Gemini")
            }
            if (!speech.isAvailable()) {
                Text(
                    "Speech recognition isn't available on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = onOpenGlassesApp) {
                Icon(Icons.Filled.Settings, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open glasses app")
            }
        }
    }
}

@Composable
private fun WidgetCard(onAddWidget: () -> Unit) {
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
            Button(onClick = onAddWidget) {
                Icon(Icons.Filled.Widgets, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add status widget")
            }
        }
    }
}

/** Square thumbnail used by the dashboard and the media gallery. */
@Composable
fun MediaTile(item: MediaItem?, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val bitmap = rememberMediaThumbnail(item)
    Box(
        modifier
            .aspectRatio(1f)
            .clip(SmallTileShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .then(if (item != null) Modifier.clickableSlot(onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = item?.displayName ?: "Import",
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
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = "Video",
                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

private fun Modifier.clickableSlot(onClick: () -> Unit): Modifier =
    this.clickable(onClickLabel = "Open", role = Role.Button, onClick = onClick)

@Composable
fun rememberMediaThumbnail(item: MediaItem?): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(item?.uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(item?.uri) {
        bitmap = if (item == null) {
            null
        } else {
            withContext(Dispatchers.IO) { MediaRepository(context).thumbnail(Uri.parse(item.uri), 256) }
        }
    }
    return bitmap
}

@Composable
private fun timeLabel(epochMs: Long?): String =
    remember(epochMs) {
        epochMs?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) } ?: "never"
    }
