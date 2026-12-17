package com.lordreset.glasswidgets.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.core.content.edit

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class FontChoice { SYSTEM, ATKINSON }

/** Which real eyewear render to show (matching the user's frame). */
enum class FrameChoice { GENTLE_MONSTER, WARBY_PARKER, GENERIC }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val font: FontChoice = FontChoice.SYSTEM,
    val frame: FrameChoice = FrameChoice.GENTLE_MONSTER,
    val mediaSort: MediaSort = MediaSort.NEWEST,
)

/** SharedPreferences-backed app appearance settings; the single source of truth is a StateFlow. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit {
            putString(KEY_THEME, next.themeMode.name)
            putBoolean(KEY_DYNAMIC, next.dynamicColor)
            putString(KEY_FONT, next.font.name)
            putString(KEY_FRAME, next.frame.name)
            putString(KEY_SORT, next.mediaSort.name)
        }
    }

    private fun read(): AppSettings = AppSettings(
        themeMode = prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC, true),
        font = prefs.getString(KEY_FONT, null)?.let { runCatching { FontChoice.valueOf(it) }.getOrNull() } ?: FontChoice.SYSTEM,
        frame = prefs.getString(KEY_FRAME, null)?.let { runCatching { FrameChoice.valueOf(it) }.getOrNull() } ?: FrameChoice.GENTLE_MONSTER,
        mediaSort = prefs.getString(KEY_SORT, null)?.let { runCatching { MediaSort.valueOf(it) }.getOrNull() } ?: MediaSort.NEWEST,
    )

    private companion object {
        const val PREFS = "glasswidgets_settings"
        const val KEY_THEME = "theme"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_FONT = "font"
        const val KEY_FRAME = "frame"
        const val KEY_SORT = "media_sort"
    }
}
