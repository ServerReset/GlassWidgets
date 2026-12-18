package com.lordreset.glasswidgets.ui.screens

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.MediaItem
import com.lordreset.glasswidgets.data.dateGroupLabel
import com.lordreset.glasswidgets.data.formatAddedDate
import com.lordreset.glasswidgets.data.gridColumnsFor
import com.lordreset.glasswidgets.data.formatBytes
import com.lordreset.glasswidgets.data.formatDuration
import com.lordreset.glasswidgets.data.hasMediaPermission
import com.lordreset.glasswidgets.data.mediaMatches
import com.lordreset.glasswidgets.data.sortMedia
import com.lordreset.glasswidgets.data.next
import com.lordreset.glasswidgets.data.MediaSort
import com.lordreset.glasswidgets.data.viewerAfterDelete
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.theme.SmallTileShape
import com.lordreset.glasswidgets.ui.theme.TileShape
import androidx.core.net.toUri
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.material.icons.outlined.OpenInNew

@Composable
fun MediaScreen(
    vm: GlassWidgetsViewModel,
    adaptive: AdaptiveState,
    onRequestPermissions: () -> Unit,
    initialItemUri: String? = null,
    onInitialItemConsumed: () -> Unit = {},
    sortOrder: MediaSort = MediaSort.NEWEST,
    onSortChange: (MediaSort) -> Unit = {},
) {
    val status = vm.status
    val context = LocalContext.current
    val glasses = status?.glassesMedia.orEmpty()
    val recent = status?.recentMedia.orEmpty()
    var selected by remember { mutableStateOf<MediaItem?>(null) }
    LaunchedEffect(initialItemUri, glasses, recent) {
        if (initialItemUri == null) return@LaunchedEffect
        val item = (glasses + recent).firstOrNull { it.uri == initialItemUri }
        if (item != null) {
            selected = item
            onInitialItemConsumed()
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var selection by remember { mutableStateOf<Set<String>>(emptySet()) }
    BackHandler(enabled = selection.isNotEmpty()) { selection = emptySet() }
    var viewerList by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var viewerIndex by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selected = null
            selection = emptySet()
            if (viewerList.isNotEmpty()) {
                val (rest, next) = viewerAfterDelete(viewerList, viewerIndex.coerceIn(0, viewerList.lastIndex))
                viewerList = rest
                viewerIndex = next
            }
            vm.refresh(scope)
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
            Text(
                "Media",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Photos and videos from your glasses and phone.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (hasMediaPermission(context)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text("Search imports") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                    )
                    IconButton(onClick = { vm.refresh(scope) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh imports")
                    }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = MediaSort.entries
                    options.forEachIndexed { index, sort ->
                        SegmentedButton(
                            selected = sortOrder == sort,
                            onClick = { onSortChange(sort) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        ) {
                            Text(
                                when (sort) {
                                    MediaSort.NEWEST -> "Newest"
                                    MediaSort.OLDEST -> "Oldest"
                                    MediaSort.NAME -> "Name"
                                },
                            )
                        }
                    }
                }
            }
            if (selection.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${selection.size} selected",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            // Select what is visible: with a search active that is the matches only.
                            val all = (glasses + recent).filter { mediaMatches(it, query) }.map { it.uri }.toSet()
                            selection = if (selection.isNotEmpty() && selection.size == all.size) emptySet() else all
                        },
                    ) {
                        val selectable = (glasses + recent).count { mediaMatches(it, query) }
                        Text(if (selection.isNotEmpty() && selection.size == selectable) "None" else "All")
                    }
                    IconButton(onClick = {
                        val items = (glasses + recent).filter { it.uri in selection }
                        if (items.isNotEmpty()) {
                            val send = Intent(Intent.ACTION_SEND_MULTIPLE)
                                .setType(
                                    when {
                                        items.all { it.isVideo } -> "video/*"
                                        items.none { it.isVideo } -> "image/*"
                                        else -> "*/*"
                                    },
                                )
                                .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri.toUri() }))
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            context.startActivity(Intent.createChooser(send, "Share ${items.size} imports"))
                        }
                    }) { Icon(Icons.Filled.Share, contentDescription = "Share selected") }
                    IconButton(onClick = {
                        val uris = (glasses + recent)
                            .filter { it.uri in selection }
                            .map { it.uri.toUri() }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
                            val sender = MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
                            deleteLauncher.launch(
                                androidx.activity.result.IntentSenderRequest.Builder(sender).build(),
                            )
                        }
                    }) { Icon(Icons.Filled.Delete, contentDescription = "Delete selected") }
                    IconButton(onClick = { selection = emptySet() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel selection")
                    }
                }
            }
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
                val matches = { list: List<MediaItem> ->
                    sortMedia(list.filter { mediaMatches(it, query) }, sortOrder)
                }
                MediaSection(
                    title = "From the glasses",
                    items = matches(glasses),
                    emptyText = if (query.isBlank()) "Nothing yet. Photos and videos the glasses send land in your gallery and appear here." else "No glasses imports match \"$query\".",
                    onOpen = { item ->
                        if (selection.isEmpty()) {
                            selected = item
                        } else {
                            selection = if (item.uri in selection) selection - item.uri else selection + item.uri
                        }
                    },
                    columns = gridColumnsFor(adaptive.widthDp),
                    isSelected = { it.uri in selection },
                    onLongPress = { item -> selection = selection + item.uri },
                )
                MediaSection(
                    title = "Recent imports",
                    items = matches(recent),
                    emptyText = if (query.isBlank()) "No photos or videos in your gallery yet." else "No imports match \"$query\".",
                    onOpen = { item ->
                        if (selection.isEmpty()) {
                            selected = item
                        } else {
                            selection = if (item.uri in selection) selection - item.uri else selection + item.uri
                        }
                    },
                    columns = gridColumnsFor(adaptive.widthDp),
                    isSelected = { it.uri in selection },
                    onLongPress = { item -> selection = selection + item.uri },
                )
            }
        }
    }

    selected?.let { item ->
        MediaDetailSheet(
            item = item,
            onDismiss = { selected = null },
            onDelete = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                {
                    requestDelete(context, item) { sender ->
                        deleteLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(sender).build(),
                        )
                    }
                }
            } else {
                null
            },
            onOpen = {
                selected = null
                val section = if (glasses.any { it.uri == item.uri }) glasses else recent
                val list = section.ifEmpty { listOf(item) }
                val index = list.indexOfFirst { it.uri == item.uri }.coerceAtLeast(0)
                if (item.isVideo) {
                    context.startActivity(VideoPlayerActivity.intent(context, item))
                } else {
                    viewerList = list
                    viewerIndex = index
                }
            },
        )
    }
    if (viewerList.isNotEmpty()) {
        MediaViewer(
            items = viewerList,
            index = viewerIndex.coerceIn(0, viewerList.lastIndex),
            onIndexChange = { viewerIndex = it },
            onDismiss = { viewerList = emptyList() },
            onDelete = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                {
                    val item = viewerList[viewerIndex.coerceIn(0, viewerList.lastIndex)]
                    requestDelete(context, item) { sender ->
                        deleteLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(sender).build(),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun MediaSection(
    title: String,
    items: List<MediaItem>,
    emptyText: String,
    onOpen: (MediaItem) -> Unit,
    columns: Int = 3,
    isSelected: (MediaItem) -> Boolean = { false },
    onLongPress: (MediaItem) -> Unit = {},
) {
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
                items.groupBy { dateGroupLabel(it.dateAddedEpochSec) }.forEach { (day, group) ->
                    Text(
                        day,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                    group.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { item ->
                            MediaTile(
                                item = item,
                                modifier = Modifier.weight(1f),
                                selected = isSelected(item),
                                onClick = { onOpen(item) },
                                onLongClick = { onLongPress(item) },
                            )
                        }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun MediaDetailSheet(item: MediaItem, onDismiss: () -> Unit, onDelete: (() -> Unit)?, onOpen: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MediaThumbSheet(item = item)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        item.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (item.isVideo) "Video" else "Photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            DetailRow("Folder", item.relativePath.ifBlank { "–" })
            DetailRow("Size", formatBytes(item.sizeBytes))
            if (item.isVideo) DetailRow("Duration", formatDuration(item.durationMs))
            DetailRow("Added", formatAddedDate(item.dateAddedEpochSec))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onOpen, modifier = Modifier.weight(1f)) {
                    Icon(
                        if (item.isVideo) Icons.Filled.PlayArrow else Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (item.isVideo) "Play video" else "View photo")
                }
                OutlinedButton(onClick = { shareMedia(context, item) }) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Share")
                }
            }
            OutlinedButton(onClick = { askGemini(context, item) }) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Ask Gemini")
            }
            OutlinedButton(onClick = { openExternally(context, item) }) {
                Icon(Icons.Outlined.OpenInNew, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Open with")
            }
            if (onDelete != null) {
                TextButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delete from device", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun MediaThumbSheet(item: MediaItem) {
    val bitmap = rememberMediaThumbnail(item)
    Box(
        Modifier.size(72.dp).clip(SmallTileShape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                if (item.isVideo) Icons.Filled.PlayArrow else Icons.Filled.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@RequiresApi(Build.VERSION_CODES.R)
private fun requestDelete(context: Context, item: MediaItem, launch: (IntentSender) -> Unit) {
    runCatching {
        val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(item.uri.toUri()))
        launch(request.intentSender)
    }
}

private fun askGemini(context: Context, item: MediaItem) {
    val kind = if (item.isVideo) "video" else "photo"
    val send = Intent(Intent.ACTION_SEND)
        .setType(if (item.isVideo) "video/*" else "image/*")
        .putExtra(Intent.EXTRA_STREAM, item.uri.toUri())
        .putExtra(Intent.EXTRA_TEXT, "What is in this $kind?")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .setPackage("com.google.android.apps.bard")
    runCatching { context.startActivity(send) }
        .onFailure { context.startActivity(Intent.createChooser(send, "Ask Gemini")) }
}

/** Hands the file to any installed app that can view it. */
private fun openExternally(context: Context, item: MediaItem) {
    val view = Intent(Intent.ACTION_VIEW)
        .setDataAndType(item.uri.toUri(), if (item.isVideo) "video/*" else "image/*")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(Intent.createChooser(view, "Open with")) }
}

private fun shareMedia(context: Context, item: MediaItem) {
    val send = Intent(Intent.ACTION_SEND)
        .setType(if (item.isVideo) "video/*" else "image/*")
        .putExtra(Intent.EXTRA_STREAM, item.uri.toUri())
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    context.startActivity(Intent.createChooser(send, if (item.isVideo) "Share video" else "Share photo"))
}

@Composable
private fun MediaViewer(
    items: List<MediaItem>,
    index: Int,
    onIndexChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val item = items[index]
    val bitmap = rememberMediaThumbnail(item, sizePx = 1280)
    var scale by remember(item.uri) { mutableFloatStateOf(1f) }
    val animatedScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "zoom",
    )
    var offset by remember(item.uri) { mutableStateOf(Offset.Zero) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = Color(0xFF050608)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.DirectionLeft -> {
                                onIndexChange(ZoomMath.steppedIndex(index, -1, items.size))
                                true
                            }
                            Key.DirectionRight -> {
                                onIndexChange(ZoomMath.steppedIndex(index, 1, items.size))
                                true
                            }
                            Key.Escape -> {
                                onDismiss()
                                true
                            }
                            Key.Plus, Key.Equals -> {
                                scale = ZoomMath.nextScale(scale, 1.25f)
                                true
                            }
                            Key.Minus -> {
                                scale = ZoomMath.nextScale(scale, 0.8f)
                                if (scale == 1f) offset = Offset.Zero
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap.asImageBitmap(),
                        contentDescription = item.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp)
                            .pointerInput(item.uri) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    var totalX = 0f
                                    var totalY = 0f
                                    var multiTouch = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.size > 1) multiTouch = true
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        totalX += change.positionChangeIgnoreConsumed().x
                                        totalY += change.positionChangeIgnoreConsumed().y
                                    }
                                    // Page only for a clean one-finger horizontal swipe at 1x; never consumes,
                                    // so pinch and pan keep working.
                                    if (!multiTouch && scale <= 1f && kotlin.math.abs(totalX) > 150f && kotlin.math.abs(totalY) < 140f) {
                                        onIndexChange(ZoomMath.steppedIndex(index, if (totalX < 0f) 1 else -1, items.size))
                                    }
                                }
                            }
                            .pointerInput(item.uri) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    scale = ZoomMath.nextScale(scale, zoom)
                                    offset = ZoomMath.nextOffset(scale, offset, pan, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                            .pointerInput(item.uri) {
                                detectTapGestures(
                                    onDoubleTap = { tap ->
                                        val target = ZoomMath.doubleTapTarget(scale)
                                        val center = Offset(size.width / 2f, size.height / 2f)
                                        offset = if (target == 1f) {
                                            Offset.Zero
                                        } else {
                                            ZoomMath.clampOffset(
                                                ZoomMath.doubleTapOffset(tap - center, scale, target, offset),
                                                target,
                                                size.width.toFloat(),
                                                size.height.toFloat(),
                                            )
                                        }
                                        scale = target
                                    },
                                )
                            }
                            .graphicsLayer {
                                scaleX = animatedScale
                                scaleY = animatedScale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                }
                Row(
                    Modifier.align(Alignment.TopStart).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${index + 1} of ${items.size} · ${item.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(enabled = index > 0, onClick = { onIndexChange(index - 1) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous",
                            tint = if (index > 0) Color.White else Color.White.copy(alpha = 0.3f),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(onClick = { shareMedia(context, item) }) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Share")
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { askGemini(context, item) }) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = "Ask Gemini",
                            tint = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    if (onDelete != null) {
                        Spacer(Modifier.width(8.dp))
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete",
                                tint = Color.White.copy(alpha = 0.8f),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(enabled = index < items.lastIndex, onClick = { onIndexChange(index + 1) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next",
                            tint = if (index < items.lastIndex) Color.White else Color.White.copy(alpha = 0.3f),
                        )
                    }
                }
            }
        }
    }
}
