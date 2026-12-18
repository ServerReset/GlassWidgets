package com.lordreset.glasswidgets.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lordreset.glasswidgets.ui.components.AnimatedAlertDialog

private val shortcuts = listOf(
    "1 / 2 / 3" to "Status / Media / Settings",
    "Ctrl+R" to "Refresh the glasses status",
    "?" to "This dialog",
)

@Composable
fun ShortcutsDialog(visible: Boolean, onDismiss: () -> Unit) {
    AnimatedAlertDialog(
        visible = visible,
        onDismissRequest = onDismiss,
        title = { Text("Keyboard shortcuts") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shortcuts.forEach { (keys, meaning) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(keys, style = MaterialTheme.typography.labelLarge)
                        Text(
                            meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
