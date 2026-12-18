package com.lordreset.glasswidgets.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lordreset.glasswidgets.ui.theme.ChipShape

/** Shared page header: small eyebrow, big title, one-line explanation. */
@Composable
fun PageHeader(eyebrow: String, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            eyebrow.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(title, style = MaterialTheme.typography.displaySmall)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

enum class PillTone { NEUTRAL, GOOD, BUSY, DANGER }

/** Status is always text + a dot, never colour alone. Colours and text animate between states. */
@Composable
fun StatusPill(text: String, modifier: Modifier = Modifier, tone: PillTone = PillTone.NEUTRAL) {
    val colors = MaterialTheme.colorScheme
    val (targetContainer, targetContent) = when (tone) {
        PillTone.NEUTRAL -> colors.surfaceVariant to colors.onSurfaceVariant
        PillTone.GOOD -> colors.tertiaryContainer to colors.onTertiaryContainer
        PillTone.BUSY -> colors.secondaryContainer to colors.onSecondaryContainer
        PillTone.DANGER -> colors.errorContainer to colors.onErrorContainer
    }
    val container by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "pillContainer",
    )
    val content by animateColorAsState(
        targetValue = targetContent,
        animationSpec = tween(MotionMedium, easing = EmphasizedDecelerate),
        label = "pillContent",
    )
    Surface(shape = ChipShape, color = container, contentColor = content, modifier = modifier) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(content.copy(alpha = 0.8f)))
            Spacer(Modifier.width(6.dp))
            AnimatedContent(
                targetState = text,
                transitionSpec = {
                    (fadeIn(tween(MotionShort)) + scaleIn(initialScale = 0.92f))
                        .togetherWith(fadeOut(tween(MotionShort)) + scaleOut(targetScale = 0.92f))
                },
                label = "pillText",
            ) { label ->
                Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}
