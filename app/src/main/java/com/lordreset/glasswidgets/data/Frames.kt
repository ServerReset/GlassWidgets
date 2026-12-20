package com.lordreset.glasswidgets.data

import androidx.annotation.DrawableRes
import com.lordreset.glasswidgets.R

/** One selectable eyewear render; [id] is the persisted key. */
data class FrameOption(
    val id: String,
    val label: String,
    @DrawableRes val drawable: Int,
)

/**
 * Every eyewear render the app can show: the three original companion-style
 * renders plus all ten pulled from Google's companion APK (its drawables are
 * obfuscated, so the extra frames carry index labels - the strip is visual).
 */
val FRAME_OPTIONS: List<FrameOption> = listOf(
    FrameOption("gentle_monster", "Gentle Monster", R.drawable.glasses_gm),
    FrameOption("warby_parker", "Warby Parker", R.drawable.glasses_wp),
    FrameOption("generic", "Generic", R.drawable.generic_glasses),
    FrameOption("frame_01", "Frame 1", R.drawable.frame_01),
    FrameOption("frame_02", "Frame 2", R.drawable.frame_02),
    FrameOption("frame_03", "Frame 3", R.drawable.frame_03),
    FrameOption("frame_04", "Frame 4", R.drawable.frame_04),
    FrameOption("frame_05", "Frame 5", R.drawable.frame_05),
    FrameOption("frame_06", "Frame 6", R.drawable.frame_06),
    FrameOption("frame_07", "Frame 7", R.drawable.frame_07),
    FrameOption("frame_08", "Frame 8", R.drawable.frame_08),
    FrameOption("frame_09", "Frame 9", R.drawable.frame_09),
    FrameOption("frame_10", "Frame 10", R.drawable.frame_10),
)

/** Enum names persisted before frames became a list. */
private val LEGACY_FRAME_IDS = mapOf(
    "GENTLE_MONSTER" to "gentle_monster",
    "WARBY_PARKER" to "warby_parker",
    "GENERIC" to "generic",
)

/** Resolves a persisted id (or legacy enum name) to a render, defaulting to the first. */
fun frameOption(id: String?): FrameOption {
    val resolved = id?.let { LEGACY_FRAME_IDS[it] ?: it }
    return FRAME_OPTIONS.firstOrNull { it.id == resolved } ?: FRAME_OPTIONS.first()
}
