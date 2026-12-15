package com.lordreset.glasswidgets.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.hasMediaPermission
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.PageHeader
import com.lordreset.glasswidgets.ui.theme.TileShape

@Composable
fun MediaScreen(
    vm: GlassWidgetsViewModel,
    adaptive: AdaptiveState,
    onRequestPermissions: () -> Unit,
) {
    val status = vm.status
    val context = LocalContext.current
    val glasses = status?.glassesMedia.orEmpty()
    val recent = status?.recentMedia.orEmpty()
    var viewer by remember { mutableStateOf<MediaItem?>(null) }

    val open: (MediaItem) -> Unit = { item ->
        if (item.isVideo) {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW)
                        .setDataAndType(Uri.parse(item.uri), "video/*")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                )
            }
        } else {
            viewer = item
        }
    }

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
                eyebrow = "Imports",
                title = "Media",
                subtitle = "Photos and videos from your glasses and phone.",
            )
            if (!hasMediaPermission(context)) {
                Card(
                    shape = TileShape,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Media access is off", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Allow photo and video access to see imports here and in the widget.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onRequestPermissions) { Text("Allow media access") }
                    }
                }
            } else {
                MediaSection(
                    title = "From the glasses",
                    items = glasses,
                    emptyText = "Nothing yet. Photos and videos the glasses send land in DCIM/Glasses.",
                    onOpen = open,
                )
                MediaSection(
                    title = "Recent imports",
                    items = recent,
                    emptyText = "No photos or videos in your gallery yet.",
                    onOpen = open,
                )
            }
        }
    }

    viewer?.let { item ->
        MediaViewer(item = item, onDismiss = { viewer = null })
    }
}

@Composable
private fun MediaSection(title: String, items: List<MediaItem>, emptyText: String, onOpen: (MediaItem) -> Unit) {
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "${items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (items.isEmpty()) {
                Text(
                    emptyText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                items.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { item ->
                            MediaTile(item = item, modifier = Modifier.weight(1f), onClick = { onOpen(item) })
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaViewer(item: MediaItem, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val bitmap = rememberMediaThumbnail(item)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF050608)) {
            Box(Modifier.fillMaxSize()) {
                if (bitmap != null) {
                    Image(
                        bitmap.asImageBitmap(),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                    )
                }
                Row(
                    Modifier.align(Alignment.TopStart).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        item.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
                TextButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("image/*")
                            .putExtra(Intent.EXTRA_STREAM, Uri.parse(item.uri))
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        context.startActivity(Intent.createChooser(send, "Share photo"))
                    },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_share), contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Share", color = Color.White)
                }
            }
        }
    }
}
