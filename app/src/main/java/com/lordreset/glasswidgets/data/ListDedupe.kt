package com.lordreset.glasswidgets.data

/**
 * Keeps the first item for each key, preserving order. Entries are stored
 * newest-first, so for notification history this keeps the newest copy.
 */
fun <T> dedupeBy(items: List<T>, key: (T) -> String): List<T> {
    val seen = HashSet<String>()
    return items.filter { seen.add(key(it)) }
}
