package com.lordreset.glasswidgets.ui.components

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.Posture
import androidx.compose.material3.adaptive.allHorizontalHingeBounds
import androidx.compose.material3.adaptive.allVerticalHingeBounds
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.separatingHorizontalHingeBounds
import androidx.compose.material3.adaptive.separatingVerticalHingeBounds
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Material window width breakpoints (matches WindowSizeClass defaults). */
enum class LayoutMode { COMPACT, MEDIUM, EXPANDED }

fun layoutModeForWidth(widthDp: Float): LayoutMode = when {
    widthDp >= 840f -> LayoutMode.EXPANDED
    widthDp >= 600f -> LayoutMode.MEDIUM
    else -> LayoutMode.COMPACT
}

/** Fold posture distilled to what layouts need: which hinge, if any, content must avoid. */
data class HingeLayout(
    val isVerticalSeparating: Boolean = false,
    val isHorizontalSeparating: Boolean = false,
    val isTabletop: Boolean = false,
    val verticalWidth: Dp = 24.dp,
    val horizontalHeight: Dp = 24.dp,
    val label: String? = null,
) {
    val isFoldableHalfOpened: Boolean get() = isVerticalSeparating || isHorizontalSeparating || isTabletop
}

data class AdaptiveState(
    val mode: LayoutMode,
    val widthDp: Float,
    val heightDp: Float,
    val hinge: HingeLayout,
) {
    val isWide: Boolean get() = mode != LayoutMode.COMPACT
    val useRail: Boolean get() = mode == LayoutMode.EXPANDED
    /** Single-column cap that grows with the window so tablets and unfolded foldables fill instead of sitting in a phone-width strip. */
    val contentMaxWidth: Dp get() = contentMaxWidthForWidth(widthDp)
}

/** Standalone tier table (unit-testable without Compose). */
fun contentMaxWidthForWidth(widthDp: Float): Dp = when {
    widthDp >= 1600f -> 1180.dp
    widthDp >= 1200f -> 1040.dp
    widthDp >= 840f -> 900.dp
    widthDp >= 600f -> 760.dp
    else -> 680.dp
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun rememberAdaptiveState(): AdaptiveState {
    val info = LocalWindowInfo.current
    val density = LocalDensity.current
    val posture: Posture = currentWindowAdaptiveInfoV2().windowPosture
    val widthDp = with(density) { info.containerDpSize.width }
    val heightDp = with(density) { info.containerDpSize.height }

    val verticalRect = posture.separatingVerticalHingeBounds.firstOrNull()
        ?: posture.allVerticalHingeBounds.firstOrNull()
    val horizontalRect = posture.separatingHorizontalHingeBounds.firstOrNull()
        ?: posture.allHorizontalHingeBounds.firstOrNull()
    fun rectToDp(px: Float): Dp = with(density) { px.toDp() }.coerceIn(12.dp, 80.dp)

    val isVertical = verticalRect != null && posture.separatingVerticalHingeBounds.isNotEmpty()
    val isHorizontal = horizontalRect != null && posture.separatingHorizontalHingeBounds.isNotEmpty()
    val label = when {
        isVertical && posture.isTabletop -> "Fold · book + tabletop"
        isVertical -> "Fold · vertical hinge"
        isHorizontal || posture.isTabletop -> "Fold · tabletop"
        else -> null
    }
    return AdaptiveState(
        mode = layoutModeForWidth(widthDp.value),
        widthDp = widthDp.value,
        heightDp = heightDp.value,
        hinge = HingeLayout(
            isVerticalSeparating = isVertical,
            isHorizontalSeparating = isHorizontal,
            isTabletop = posture.isTabletop,
            verticalWidth = verticalRect?.let { rectToDp(it.width) } ?: 24.dp,
            horizontalHeight = horizontalRect?.let { rectToDp(it.height) } ?: 24.dp,
            label = label,
        ),
    )
}
