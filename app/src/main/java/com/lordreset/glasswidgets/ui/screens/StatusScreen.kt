package com.lordreset.glasswidgets.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.GlassesAvailability
import com.lordreset.glasswidgets.data.GlassesStatus
import com.lordreset.glasswidgets.data.PhotoItem
import com.lordreset.glasswidgets.data.PhotosRepository
import com.lordreset.glasswidgets.data.availabilityLabel
import com.lordreset.glasswidgets.data.batteryLabel
import com.lordreset.glasswidgets.data.hasPhotoPermission
import com.lordreset.glasswidgets.data.paddedSlots
import com.lordreset.glasswidgets.data.statusLine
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
) {
    val status = vm.status
    val context = LocalContext.current
    val photoPermission = hasPhotoPermission(context)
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
            PhotosCard(photos = status?.photos.orEmpty(), permission = photoPermission, onRequestPermissions = onRequestPermissions)
            GlassesCard(
                status = status,
                onOpenGlassesApp = { vm.openGlassesApp(context) },
            )
            WidgetCard(onAddWidget = { vm.requestStatusWidget() })
        }
    }
}

@Composable
private fun BatteryCard(status: GlassesStatus?, refreshing: Boolean, onRefresh: () -> Unit) {
    ElevatedCard(
        shape = TileShape,
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                TextButton(onClick = onRefresh) { Text("Refresh") }
            }
        }
    }
}

@Composable
private fun PhotosCard(photos: List<PhotoItem>, permission: Boolean, onRequestPermissions: () -> Unit) {
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Recent imports", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "${photos.size} of 3",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!permission) {
                Text(
                    "Photo access is off, so imports can't be shown.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onRequestPermissions) { Text("Allow photo access") }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    paddedSlots(photos, 3).forEach { photo ->
                        PhotoTile(uri = photo?.uri, modifier = Modifier.weight(1f))
                    }
                }
                Text(
                    "Newest images from your gallery feed the widget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PhotoTile(uri: Uri?, modifier: Modifier = Modifier) {
    val bitmap = rememberPhotoBitmap(uri)
    Box(
        modifier.height(88.dp).clip(SmallTileShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = "Recent import",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                painterResource(R.drawable.ic_photo),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun rememberPhotoBitmap(uri: Uri?): Bitmap? {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri) {
        bitmap = if (uri == null) {
            null
        } else {
            withContext(Dispatchers.IO) { PhotosRepository(context).thumbnail(uri, 256) }
        }
    }
    return bitmap
}

@Composable
private fun GlassesCard(status: GlassesStatus?, onOpenGlassesApp: () -> Unit) {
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
            if (status?.audioDeviceNames?.isNotEmpty() == true) {
                Text(
                    "Audio · ${status.audioDeviceNames.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedButton(onClick = onOpenGlassesApp) {
                Icon(painterResource(R.drawable.ic_settings), contentDescription = null)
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
                Icon(painterResource(R.drawable.ic_widgets), contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add status widget")
            }
        }
    }
}

@Composable
private fun timeLabel(epochMs: Long?): String =
    remember(epochMs) {
        epochMs?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) } ?: "never"
    }
