package com.lordreset.glasswidgets.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lordreset.glasswidgets.ui.components.AnimatedAlertDialog
import com.lordreset.glasswidgets.util.AppLog
import com.lordreset.glasswidgets.util.LogLevel

private enum class LogFilter(val label: String) {
    ALL("All"),
    DEBUG("Debug+"),
    WARN("Warn+"),
    ERRORS("Errors"),
    ;

    fun accepts(level: LogLevel): Boolean = when (this) {
        ALL -> true
        DEBUG -> level.ordinal >= LogLevel.DEBUG.ordinal
        WARN -> level.ordinal >= LogLevel.WARN.ordinal
        ERRORS -> level == LogLevel.ERROR
    }
}

/**
 * Everything the app logged this run, filterable and shareable - the in-app
 * companion to `adb logcat -s GlassWidgets`.
 */
@Composable
fun LogDialog(visible: Boolean, onDismiss: () -> Unit) {
    val entries by AppLog.entries.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var filter by remember { mutableStateOf(LogFilter.ALL) }
    val shown = entries.filter { filter.accepts(it.level) }

    LaunchedEffect(shown.size, filter, visible) {
        if (visible && shown.isNotEmpty()) listState.scrollToItem(shown.lastIndex)
    }

    AnimatedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Debug log", Modifier.weight(1f))
                Text(
                    "${shown.size}/${entries.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LogFilter.entries.forEach { option ->
                        FilterChip(
                            selected = filter == option,
                            onClick = { filter = option },
                            label = { Text(option.label, maxLines = 1) },
                        )
                    }
                }
                if (shown.isEmpty()) {
                    Text(
                        "Nothing logged yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        items(shown, key = { "${it.timeMs}-${it.category}-${it.message.hashCode()}" }) { entry ->
                            Text(
                                entry.format(),
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                modifier = Modifier.animateItem(),
                                color = when (entry.level) {
                                    LogLevel.ERROR -> MaterialTheme.colorScheme.error
                                    LogLevel.WARN -> MaterialTheme.colorScheme.tertiary
                                    LogLevel.INFO -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = {
            Row {
                TextButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(AppLog.report()))
                    },
                ) { Text("Copy") }
                TextButton(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, AppLog.report())
                        context.startActivity(Intent.createChooser(send, "Share log"))
                    },
                ) { Text("Share") }
                TextButton(onClick = { AppLog.clear() }) { Text("Clear") }
            }
        },
    )
}
