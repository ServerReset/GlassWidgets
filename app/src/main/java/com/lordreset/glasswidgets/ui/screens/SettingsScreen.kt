package com.lordreset.glasswidgets.ui.screens

import android.content.Intent
import androidx.core.net.toUri
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.lordreset.glasswidgets.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import com.lordreset.glasswidgets.BuildConfig
import com.lordreset.glasswidgets.GlassWidgetsViewModel
import com.lordreset.glasswidgets.data.AppSettings
import com.lordreset.glasswidgets.data.AppUpdateState
import com.lordreset.glasswidgets.data.FontChoice
import com.lordreset.glasswidgets.data.FRAME_OPTIONS
import com.lordreset.glasswidgets.data.dateGroupLabel
import com.lordreset.glasswidgets.data.frameOption
import com.lordreset.glasswidgets.data.ThemeMode
import com.lordreset.glasswidgets.data.updateStatusLabel
import com.lordreset.glasswidgets.audio.GlassesSpeaker
import com.lordreset.glasswidgets.notifications.NotificationHistory
import com.lordreset.glasswidgets.notifications.NotificationSpeechSettings
import com.lordreset.glasswidgets.ui.components.AdaptiveState
import com.lordreset.glasswidgets.ui.components.AnimatedAlertDialog
import com.lordreset.glasswidgets.ui.components.LayoutMode
import com.lordreset.glasswidgets.ui.components.EmphasizedAccelerate
import com.lordreset.glasswidgets.ui.components.EmphasizedDecelerate
import com.lordreset.glasswidgets.ui.components.MotionMedium
import com.lordreset.glasswidgets.ui.components.MotionShort
import com.lordreset.glasswidgets.ui.components.SettingsGroup
import com.lordreset.glasswidgets.ui.components.SettingsRow
import com.lordreset.glasswidgets.ui.components.SettingsSectionTitle
import com.lordreset.glasswidgets.ui.components.SettingsSwitchRow

@Composable
fun SettingsScreen(
    vm: GlassWidgetsViewModel,
    settings: AppSettings,
    adaptive: AdaptiveState,
    onShowShortcuts: () -> Unit,
) {
    val context = LocalContext.current
    var speakNotifications by remember { mutableStateOf(NotificationSpeechSettings.isEnabled(context)) }
    var history by remember { mutableStateOf(NotificationHistory.entries(context)) }
    var showHistory by remember { mutableStateOf(false) }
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
            Text(
                "Looks, type and shortcuts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SettingsSectionTitle("Glasses audio")
            SettingsGroup {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Notifications,
                    label = "Speak notifications",
                    subtitle = "Reads new notifications aloud through the glasses",
                    checked = speakNotifications,
                    showDivider = speakNotifications && !NotificationSpeechSettings.hasListenerAccess(context),
                    onCheckedChange = { checked ->
                        NotificationSpeechSettings.setEnabled(context, checked)
                        speakNotifications = checked
                        if (checked && !NotificationSpeechSettings.hasListenerAccess(context)) {
                            context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                        }
                    },
                )
                if (speakNotifications && !NotificationSpeechSettings.hasListenerAccess(context)) {
                    SettingsRow(
                        icon = Icons.Outlined.Notifications,
                        label = "Grant notification access",
                        onClick = {
                            context.startActivity(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
                        },
                    )
                }
                SettingsRow(
                    icon = Icons.Outlined.History,
                    label = "Notification history",
                    showDivider = false,
                    onClick = {
                        history = NotificationHistory.entries(context)
                        showHistory = true
                    },
                    trailing = {
                        Text(
                            "${history.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                )
            }

            SettingsSectionTitle("Appearance")
            SettingsGroup {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.padding(end = 18.dp))
                        Text("Theme", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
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
                }
                SettingsSwitchRow(
                    icon = Icons.Outlined.Palette,
                    label = "Material You colours",
                    subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        "Use wallpaper colours (Android 12+)"
                    } else {
                        "Needs Android 12+; the house palette is used here"
                    },
                    checked = settings.dynamicColor,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    showDivider = false,
                    onCheckedChange = { checked -> vm.updateSettings { it.copy(dynamicColor = checked) } },
                )
            }

            SettingsSectionTitle("Type")
            SettingsGroup {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.TextFields, contentDescription = null, modifier = Modifier.padding(end = 18.dp))
                        Text("Font", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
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
            }

            SettingsSectionTitle("Frame")
            SettingsGroup {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.padding(end = 18.dp))
                        Text("Eyewear shown", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    }
                    val stripState = rememberLazyListState(
                        initialFirstVisibleItemIndex = FRAME_OPTIONS
                            .indexOfFirst { it.id == settings.frame }
                            .coerceAtLeast(0),
                    )
                    val haptics = LocalHapticFeedback.current
                    LazyRow(state = stripState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FRAME_OPTIONS, key = { it.id }) { option ->
                            val selected = settings.frame == option.id
                            val container by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                                animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
                                label = "frameTileContainer",
                            )
                            val border by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
                                label = "frameTileBorder",
                            )
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = container,
                                border = BorderStroke(2.dp, border),
                                modifier = Modifier
                                    .size(width = 104.dp, height = 64.dp)
                                    .clip(MaterialTheme.shapes.large)
                                    .semantics { this.selected = selected }
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.ToggleOn)
                                        vm.updateSettings { it.copy(frame = option.id) }
                                    },
                            ) {
                                Box(Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                                    Image(
                                        painterResource(option.drawable),
                                        contentDescription = option.label,
                                        contentScale = ContentScale.Fit,
                                    )
                                }
                            }
                        }
                    }
                    AnimatedContent(
                        targetState = frameOption(settings.frame),
                        transitionSpec = {
                            fadeIn(tween(MotionMedium, easing = EmphasizedDecelerate))
                                .togetherWith(fadeOut(tween(MotionShort, easing = EmphasizedAccelerate)))
                        },
                        label = "framePreview",
                    ) { option ->
                        Image(
                            painterResource(option.drawable),
                            contentDescription = "Selected eyewear",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(64.dp),
                        )
                    }
                    Text(
                        "The renders come from Google's own glasses app, so the picture matches the real eyewear.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SettingsSectionTitle("Keyboard")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Outlined.Keyboard,
                    label = "Keyboard shortcuts",
                    showDivider = false,
                    onClick = onShowShortcuts,
                    trailing = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                )
            }

            SettingsSectionTitle("Companion")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Outlined.OpenInNew,
                    label = "Open glasses app",
                    onClick = { vm.openGlassesApp(context) },
                )
                SettingsRow(
                    icon = Icons.Outlined.Code,
                    label = "Source code",
                    showDivider = false,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, "https://github.com/ServerReset/GlassWidgets".toUri()),
                            )
                        }
                    },
                )
            }

            SettingsSectionTitle("Updates")
            SettingsGroup {
                SettingsRow(
                    icon = Icons.Outlined.Update,
                    label = "App updates",
                    showDivider = false,
                    onClick = { vm.checkForUpdates(force = true) },
                    trailing = {
                        AnimatedContent(
                            targetState = updateStatusLabel(vm.updateState),
                            transitionSpec = {
                                fadeIn(tween(MotionShort)).togetherWith(fadeOut(tween(MotionShort)))
                            },
                            label = "updateLabel",
                        ) { label ->
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                )
                Column(Modifier.animateContentSize()) {
                    when (val state = vm.updateState) {
                    is AppUpdateState.Available -> Column(
                        Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(state.release.name, style = MaterialTheme.typography.titleSmall)
                        if (state.release.body.isNotBlank()) {
                            Text(
                                state.release.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { vm.downloadAndInstallUpdate() }) { Text("Download & install") }
                            TextButton(onClick = { vm.snoozeUpdate() }) { Text("Later") }
                        }
                    }
                    is AppUpdateState.Downloading -> Column(
                        Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LinearProgressIndicator(
                            progress = { state.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            "Downloading… ${state.percent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    is AppUpdateState.Failed -> Text(
                        state.message,
                        Modifier.padding(horizontal = 20.dp).padding(bottom = 14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    else -> Unit
                }
                }
            }

            SettingsSectionTitle("About")
            SettingsGroup {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${stringResource(R.string.app_name)} ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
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

    AnimatedAlertDialog(
        visible = showHistory,
        onDismissRequest = { showHistory = false },
            confirmButton = { TextButton(onClick = { showHistory = false }) { Text("Close") } },
            dismissButton = {
                var confirmingClear by remember { mutableStateOf(false) }
                TextButton(
                    onClick = {
                        if (confirmingClear) {
                            NotificationHistory.clear(context)
                            history = emptyList()
                            confirmingClear = false
                        } else {
                            confirmingClear = true
                        }
                    },
                ) { Text(if (confirmingClear) "Tap again to clear" else "Clear") }
            },
            title = { Text("Notifications") },
            text = {
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (history.isEmpty()) {
                        Text(
                            "Nothing yet. Notifications appear here once notification access is granted.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        var lastDay: String? = null
                        history.forEach { entry ->
                            val day = dateGroupLabel(entry.time / 1000)
                            Column(
                                Modifier.clickable(onClickLabel = "Speak") {
                                    GlassesSpeaker.sayOnce(context, "${entry.app}. ${entry.summary}")
                                },
                            ) {
                                if (day != lastDay) {
                                    Text(
                                        day,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    lastDay = day
                                }
                                Text(
                                    entry.app.ifBlank { "Notification" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    entry.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 3,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                                Text(
                                    java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                                        .format(java.util.Date(entry.time)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
        )
}
