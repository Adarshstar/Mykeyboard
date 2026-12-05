package com.tasp.keyboard.data

import android.content.Context
import android.util.Log
import com.tasp.keyboard.theme.TaspPreferences

/**
 * TASP 1.0.0 baseline — no backward compatibility with pre-1.0 installs.
 * Any older on-disk marker is discarded; product starts clean at schema 1.
 */
object SchemaMigrator {

    private const val PREFS = "tasp_schema"
    private const val KEY_VERSION = "schema_version"

    /** Fresh product baseline. Do not add legacy migration chains. */
    const val CURRENT = 1

    fun run(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val from = prefs.getInt(KEY_VERSION, -1)
        if (from == CURRENT) return

        // Pre-1.0.0 or unknown — apply 1.0 defaults only (no stepwise migrations).
        applyV1Defaults(context)
        prefs.edit().putInt(KEY_VERSION, CURRENT).apply()
        if (from > 0 && from != CURRENT) {
            Log.i("TaspSchema", "Reset schema $from → $CURRENT (1.0.0 baseline, no backward support)")
        } else {
            Log.i("TaspSchema", "Initialized schema $CURRENT (TASP 1.0.0)")
        }
    }

    private fun applyV1Defaults(context: Context) {
        // Features not in the 1.0 product surface stay off.
        runCatching {
            TaspPreferences.setAiCompletionEnabled(context, false)
            TaspPreferences.setSmartReplyEnabled(context, false)
            TaspPreferences.setCloudRelayEnabled(context, false)
            TaspPreferences.setCloudRelayUrl(context, "")
        }
        context.filesDir.resolve("clipboard").mkdirs()
        context.filesDir.resolve("history").mkdirs()
    }
}
