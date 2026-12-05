package com.tasp.keyboard.emoji

import android.content.Context

/** Persists recently used emoji (Gboard-style). */
object RecentEmojiStore {
    private const val PREF = "tasp_recent_emoji"
    private const val KEY = "recent"
    private const val MAX = 24

    fun list(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return EmojiData.recentDefault
        return raw.split('\u001f').filter { it.isNotBlank() }.ifEmpty { EmojiData.recentDefault }
    }

    fun record(context: Context, emoji: String) {
        if (emoji.isBlank() || emoji.startsWith("__")) return
        val cur = list(context).toMutableList()
        cur.remove(emoji)
        cur.add(0, emoji)
        while (cur.size > MAX) cur.removeAt(cur.lastIndex)
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, cur.joinToString("\u001f"))
            .apply()
    }
}
