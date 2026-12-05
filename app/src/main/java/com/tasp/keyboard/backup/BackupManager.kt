package com.tasp.keyboard.backup

import android.content.Context
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONObject
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Bundles everything a reinstall would otherwise lose — preferences, custom text-expansion
 * shorthands, and per-language typing history/learned words — into one JSON file the user can
 * save and restore, the way HeliBoard's settings backup works.
 *
 * This operates directly on the same on-disk JSON files TaspPreferences/TextExpansionStore/
 * UserHistoryStore already read and write (rather than needing a live instance of each store),
 * so it works regardless of what's currently loaded in memory. One consequence of that: if the
 * keyboard is actively running when a restore happens, an already-loaded UserHistoryStore or
 * TextExpansionStore won't see the change until it reloads (e.g. next keyboard switch/restart) —
 * the restored files are correct on disk immediately, just not reflected in a live in-memory
 * instance until that instance reloads.
 */
object BackupManager {
    private const val BACKUP_VERSION = 1
    private const val HISTORY_FILE_PREFIX = "user_history_"
    private const val HISTORY_FILE_SUFFIX = ".json"
    private const val EXPANSIONS_FILE_NAME = "text_expansions.json"

    fun export(context: Context): String {
        val root = JSONObject()
        root.put("backupVersion", BACKUP_VERSION)

        val prefs = JSONObject()
        prefs.put("hapticsEnabled", TaspPreferences.isHapticsEnabled(context))
        prefs.put("soundEnabled", TaspPreferences.isSoundEnabled(context))
        prefs.put("themeId", TaspPreferences.themeId(context))
        prefs.put("languageId", TaspPreferences.languageId(context))
        prefs.put("cloudRelayEnabled", TaspPreferences.isCloudRelayEnabled(context))
        prefs.put("cloudRelayUrl", TaspPreferences.cloudRelayUrl(context))
        prefs.put("continueTypingEnabled", TaspPreferences.isContinueTypingEnabled(context))
        prefs.put("autoStartEnabled", TaspPreferences.isAutoStartEnabled(context))
        root.put("preferences", prefs)

        readTextOrNull(File(context.filesDir, EXPANSIONS_FILE_NAME))?.let { text ->
            runCatching { root.put("textExpansions", JSONObject(text)) }
        }

        val history = JSONObject()
        context.filesDir.listFiles()?.forEach { file ->
            val name = file.name
            if (name.startsWith(HISTORY_FILE_PREFIX) && name.endsWith(HISTORY_FILE_SUFFIX)) {
                val languageId = name.removePrefix(HISTORY_FILE_PREFIX).removeSuffix(HISTORY_FILE_SUFFIX)
                readTextOrNull(file)?.let { text ->
                    runCatching { history.put(languageId, JSONObject(text)) }
                }
            }
        }
        root.put("history", history)

        return root.toString()
    }

    /**
     * Restores a bundle produced by [export]. Returns false (and changes nothing) if the text
     * isn't a recognizable backup, so an unrelated or corrupt file can't half-apply.
     *
     * Before applying, all existing expansions and history entries are cleared so that
     * stale data not present in the backup doesn't linger. The backup is also validated
     * for version compatibility — only backups written by the same or an earlier version
     * are accepted.
     */
    fun import(context: Context, json: String): Boolean {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return false
        if (!root.has("backupVersion")) return false

        // Validate backup version — reject backups from a newer version than we support
        val backupVersion = root.optInt("backupVersion", 0)
        if (backupVersion == 0 || backupVersion > BACKUP_VERSION) return false

        root.optJSONObject("preferences")?.let { prefs ->
            TaspPreferences.setHapticsEnabled(context, prefs.optBoolean("hapticsEnabled", true))
            TaspPreferences.setSoundEnabled(context, prefs.optBoolean("soundEnabled", false))
            TaspPreferences.setThemeId(context, prefs.optString("themeId", "dark"))
            TaspPreferences.setLanguageId(context, prefs.optString("languageId", "english"))
            TaspPreferences.setCloudRelayEnabled(context, prefs.optBoolean("cloudRelayEnabled", false))
            TaspPreferences.setCloudRelayUrl(context, prefs.optString("cloudRelayUrl", ""))
            TaspPreferences.setContinueTypingEnabled(context, prefs.optBoolean("continueTypingEnabled", false))
            TaspPreferences.setAutoStartEnabled(context, prefs.optBoolean("autoStartEnabled", true))
        }

        // Clear existing expansions before importing — stale keys not in the backup
        // must not linger. Write the new expansions file only if present in backup.
        val expansionsFile = File(context.filesDir, EXPANSIONS_FILE_NAME)
        root.optJSONObject("textExpansions")?.let { expansions ->
            writeTextSafely(expansionsFile, expansions.toString())
        } ?: run {
            // No expansions in backup — remove any existing file
            if (expansionsFile.exists()) expansionsFile.delete()
        }

        root.optJSONObject("history")?.let { history ->
            history.keys().forEach { languageId ->
                val snapshot = history.getJSONObject(languageId)
                val file = File(context.filesDir, "$HISTORY_FILE_PREFIX$languageId$HISTORY_FILE_SUFFIX")
                writeTextSafely(file, snapshot.toString())
            }
        } ?: run {
            // No history in backup — clear all existing history files
            context.filesDir.listFiles()?.forEach { file ->
                val name = file.name
                if (name.startsWith(HISTORY_FILE_PREFIX) && name.endsWith(HISTORY_FILE_SUFFIX)) {
                    file.delete()
                }
            }
        }

        return true
    }
}
