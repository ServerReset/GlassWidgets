package com.lordreset.glasswidgets.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Material 3 Expressive motion curves. */
val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

/** Durations in milliseconds, matching Material's short/medium motion tokens. */
const val MotionShort = 150
const val MotionMedium = 300

private const val DialogExitMillis = 140

/**
 * An alert dialog that scales and fades in and out like Material's own
 * pop-ups instead of snapping into the window. The dialog stays composed
 * until the exit animation has finished, so dismissal is animated too:
 * call it with [visible] = false and it plays out before disappearing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedAlertDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
) {
    var composed by remember { mutableStateOf(visible) }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (visible) {
            composed = true
            shown = true
        } else {
            shown = false
            delay(DialogExitMillis.toLong())
            composed = false
        }
    }
    if (!composed) return
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        AnimatedVisibility(
            visible = shown,
            enter = scaleIn(
                initialScale = 0.9f,
                animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
            ) + fadeIn(tween(MotionMedium, easing = EmphasizedDecelerate)),
            exit = scaleOut(
                targetScale = 0.92f,
                animationSpec = tween(DialogExitMillis, easing = EmphasizedAccelerate),
            ) + fadeOut(tween(DialogExitMillis, easing = EmphasizedAccelerate)),
        ) {
            Surface(
                modifier = modifier.widthIn(min = 280.dp, max = 560.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
            ) {
                Column(Modifier.padding(24.dp)) {
                    ProvideTextStyle(MaterialTheme.typography.headlineSmall) { title() }
                    Column(Modifier.padding(top = 16.dp)) { text() }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        dismissButton?.invoke()
                        confirmButton()
                    }
                }
            }
        }
    }
}
