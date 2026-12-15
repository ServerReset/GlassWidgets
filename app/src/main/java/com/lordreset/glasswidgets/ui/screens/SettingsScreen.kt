package com.lordreset.glasswidgets.ui.screens

import android.content.Intent
import android.os.Build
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.lordreset.glasswidgets.BuildConfig
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.R
import com.lordreset.glasswidgets.data.AppSettings
import com.lordreset.glasswidgets.data.FontChoice
import com.lordreset.glasswidgets.data.ThemeMode
import com.lordreset.glasswidgets.notifications.NotificationSpeechSettings
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.PageHeader
import com.lordreset.glasswidgets.ui.theme.TileShape

@Composable
fun SettingsScreen(
    vm: GlassWidgetsViewModel,
    settings: AppSettings,
    adaptive: AdaptiveState,
    onShowShortcuts: () -> Unit,
) {
    val context = LocalContext.current
    var speakNotifications by remember { mutableStateOf(NotificationSpeechSettings.isEnabled(context)) }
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
                eyebrow = "GlassWidgets",
                title = "Settings",
                subtitle = "Looks, type and shortcuts.",
            )

            SettingsCard("Glasses audio") {
                SwitchRow(
                    title = "Speak notifications",
                    subtitle = "Reads new notifications aloud through the glasses",
                    checked = speakNotifications,
                    onCheckedChange = { checked ->
                        NotificationSpeechSettings.setEnabled(context, checked)
                        speakNotifications = checked
                        if (checked && !NotificationSpeechSettings.hasListenerAccess(context)) {
                            context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                        }
                    },
                )
                if (speakNotifications && !NotificationSpeechSettings.hasListenerAccess(context)) {
                    OutlinedButton(
                        onClick = { context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) },
                    ) { Text("Grant notification access") }
                }
            }

            SettingsCard("Appearance") {
                Text("Theme", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = listOf(ThemeMode.SYSTEM to "System", ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark")
                    options.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { vm.updateSettings { it.copy(themeMode = mode) } },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = { Text(label) },
                        )
                    }
                }
                SwitchRow(
                    title = "Material You colours",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Use wallpaper colours (Android 12+)"
                    } else {
                        "Needs Android 12+; the house palette is used here"
                    },
                    checked = settings.dynamicColor,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(dynamicColor = checked) } },
                )
            }

            SettingsCard("Type") {
                Text("Font", style = MaterialTheme.typography.titleSmall)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    val options = listOf(FontChoice.SYSTEM to "System", FontChoice.ATKINSON to "Atkinson")
                    options.forEachIndexed { index, (choice, label) ->
                        SegmentedButton(
                            selected = settings.font == choice,
                            onClick = { vm.updateSettings { it.copy(font = choice) } },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                            label = { Text(label) },
                        )
                    }
                }
                Text(
                    "Atkinson Hyperlegible (Braille Institute) is designed for low vision; the system font scales with your device setting either way.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SettingsCard("Keyboard") {
                ListItem(
                    headlineContent = { Text("Keyboard shortcuts") },
                    supportingContent = { Text("Tab switching and refresh") },
                    leadingContent = { Icon(Icons.Filled.Keyboard, contentDescription = null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = onShowShortcuts) { Text("Show shortcuts") }
            }

            SettingsCard("About") {
                Text("GlassWidgets ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Status widget companion for the Google Intelligent Eyewear. Battery, connection and imports come from Android XR's projected service; nothing is simulated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    if (vm.projectedServiceAvailable) {
                        "Android XR projected service · available on this phone"
                    } else {
                        "Android XR projected service · not available on this phone"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        shape = TileShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}
