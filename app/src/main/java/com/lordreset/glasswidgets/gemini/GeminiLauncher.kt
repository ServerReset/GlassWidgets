package com.lordreset.glasswidgets.gemini

import android.content.Context
import android.content.Intent

/**
 * Hands intelligence off to the Gemini app: the eyewear itself has no
 * assistant API, and on this phone Gemini lives in com.google.android.apps.bard.
 * Tries a text prompt first, then opening Gemini, then the system assistant.
 */
object GeminiLauncher {
    const val PACKAGE = "com.google.android.apps.bard"

    fun isInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(PACKAGE, 0) }.isSuccess

    fun ask(context: Context, prompt: String?): Boolean {
        val candidates = buildList {
            if (!prompt.isNullOrBlank()) {
                add(
                    Intent(Intent.ACTION_SEND)
                        .setType("text/plain")
                        .setPackage(PACKAGE)
                        .putExtra(Intent.EXTRA_TEXT, prompt),
                )
            }
            add(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(PACKAGE))
            add(Intent(Intent.ACTION_ASSIST))
        }
        return candidates.any { intent ->
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }.isSuccess
        }
    }
}
