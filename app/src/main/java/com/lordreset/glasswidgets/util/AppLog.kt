package com.lordreset.glasswidgets.util

import android.content.Context
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Severity of one [LogEntry]; matches android.util.Log's levels. */
enum class LogLevel { VERBOSE, DEBUG, INFO, WARN, ERROR }

data class LogEntry(
    val timeMs: Long,
    val level: LogLevel,
    val category: String,
    val message: String,
) {
    fun format(): String {
        val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date(timeMs))
        return "$stamp ${level.name.first()} $category: $message"
    }
}

/**
 * The app's single logging front door: everything interesting goes to logcat,
 * to an in-memory ring buffer the Diagnostics screen can show, copy and share,
 * and (once [attach] has run) to a capped file so the log survives restarts.
 * Categories are short prefixes ("Status", "Update", "Voice", ...) so a
 * captured report reads like a timeline.
 *
 * Never log secrets, tokens or full keystore material through here.
 */
object AppLog {
    private const val TAG = "GlassWidgets"
    private const val MAX_ENTRIES = 800
    private const val FILE_NAME = "glasswidgets.log"
    private const val MAX_FILE_BYTES = 256 * 1024

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())

    /** Newest last, capped at [MAX_ENTRIES]. */
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private var file: File? = null

    /**
     * Starts persisting to filesDir/glasswidgets.log and restores the previous
     * run's tail into the buffer. Idempotent; call once from app startup.
     */
    fun attach(context: Context) {
        if (file != null) return
        val target = File(context.filesDir, FILE_NAME)
        file = target
        runCatching {
            if (target.exists()) {
                val restored = target.readLines().mapNotNull(::parse)
                _entries.update { (restored + it).takeLast(MAX_ENTRIES) }
            }
        }.onFailure { Log.w(TAG, "could not restore log file", it) }
        Log.i(TAG, "logging to logcat + ${target.absolutePath} (${target.length()} bytes restored)")
    }

    fun v(category: String, message: String) = log(LogLevel.VERBOSE, category, message)
    fun d(category: String, message: String) = log(LogLevel.DEBUG, category, message)
    fun i(category: String, message: String) = log(LogLevel.INFO, category, message)
    fun w(category: String, message: String) = log(LogLevel.WARN, category, message)

    fun e(category: String, message: String, throwable: Throwable? = null) {
        log(LogLevel.ERROR, category, message + (throwable?.let { " · ${it.javaClass.simpleName}: ${it.message}" } ?: ""))
        throwable?.let { Log.e(TAG, "[$category] $message", it) }
    }

    /** Times [block], logs the duration and returns its result. */
    inline fun <T> timed(category: String, label: String, block: () -> T): T {
        val start = System.nanoTime()
        val result = block()
        val ms = (System.nanoTime() - start) / 1_000_000
        d(category, "$label took ${ms}ms")
        return result
    }

    fun clear() {
        _entries.value = emptyList()
        synchronized(this) { runCatching { file?.delete() } }
        Log.i(TAG, "log buffer cleared")
    }

    /** Everything in the buffer as one shareable text report. */
    fun report(): String = _entries.value.joinToString("\n") { it.format() }

    private fun log(level: LogLevel, category: String, message: String) {
        when (level) {
            LogLevel.VERBOSE -> Log.v(TAG, "[$category] $message")
            LogLevel.DEBUG -> Log.d(TAG, "[$category] $message")
            LogLevel.INFO -> Log.i(TAG, "[$category] $message")
            LogLevel.WARN -> Log.w(TAG, "[$category] $message")
            LogLevel.ERROR -> Log.e(TAG, "[$category] $message")
        }
        val entry = LogEntry(System.currentTimeMillis(), level, category, message)
        _entries.update { current ->
            if (current.size >= MAX_ENTRIES) (current.drop(current.size - MAX_ENTRIES + 1) + entry)
            else current + entry
        }
        persist(entry)
    }

    private fun persist(entry: LogEntry) {
        val target = file ?: return
        synchronized(this) {
            runCatching {
                val line = "${entry.timeMs}\t${entry.level.name}\t${entry.category}\t${entry.message.replace('\n', '⏎')}\n"
                target.appendText(line)
                if (target.length() > MAX_FILE_BYTES) {
                    val lines = target.readLines()
                    target.writeText(lines.takeLast(lines.size / 2).joinToString("\n", postfix = "\n"))
                }
            }
        }
    }

    private fun parse(line: String): LogEntry? {
        val parts = line.split("\t", limit = 4)
        if (parts.size < 4) return null
        val time = parts[0].toLongOrNull() ?: return null
        val level = runCatching { LogLevel.valueOf(parts[1]) }.getOrDefault(LogLevel.DEBUG)
        return LogEntry(time, level, parts[2], parts[3])
    }
}
