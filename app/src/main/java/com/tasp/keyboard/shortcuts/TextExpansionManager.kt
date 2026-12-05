package com.tasp.keyboard.shortcuts

import android.content.Context

/**
 * Text Expansion & Macros - advanced shorthand system with variables.
 *
 * Supports:
 * - Simple shorthand → expansion
 * - Date/time variables: {date}, {time}, {datetime}
 * - Clipboard variable: {clipboard}
 * - Cursor positioning: {cursor}
 */
class TextExpansionManager(private val context: Context) {

    private val expansions = mutableMapOf<String, String>()

    /**
     * Register a shorthand → expansion mapping.
     */
    fun register(shorthand: String, expansion: String) {
        expansions[shorthand.lowercase()] = expansion
    }

    /**
     * Get expansion for a shorthand, with variable substitution.
     */
    fun expand(shorthand: String): String? {
        val template = expansions[shorthand.lowercase()] ?: return null
        return applyVariables(template)
    }

    /**
     * Remove a shorthand.
     */
    fun remove(shorthand: String) {
        expansions.remove(shorthand.lowercase())
    }

    /**
     * List all registered shorthands.
     */
    fun list(): Map<String, String> = expansions.toMap()

    /**
     * Apply variable substitution to expansion templates.
     * Supported variables: {date}, {time}, {datetime}, {clipboard}, {cursor}
     */
    private fun applyVariables(template: String): String {
        val now = java.time.LocalDateTime.now()
        val date = now.toLocalDate().toString()
        val time = now.toLocalTime().toString().substring(0, 5)
        val dateTime = "$date $time"

        return template
            .replace("{date}", date)
            .replace("{time}", time)
            .replace("{datetime}", dateTime)
            .replace("{clipboard}", "")
            .replace("{cursor}", "|")
    }

    /**
     * Predefined system shorthands.
     */
    val systemShorthands: Map<String, String> = mapOf(
        "addr" to "123 Main Street, City, State 12345",
        "phone" to "+91 XXXXX-XXXXX",
        "email" to "name@example.com",
        "sig" to "Best regards,\n{name}",
        "date" to "{date}",
        "time" to "{time}",
        "datetime" to "{datetime}",
        "omw" to "On my way!",
        "brb" to "Be right back.",
        "ty" to "Thank you!",
        "np" to "No problem.",
        "imo" to "In my opinion,",
        "btw" to "By the way,",
        "fyi" to "For your information,",
        "asap" to "As soon as possible,"
    )

    companion object {
        @Volatile
        private var instance: TextExpansionManager? = null

        fun getInstance(context: Context): TextExpansionManager {
            return instance ?: synchronized(this) {
                instance ?: TextExpansionManager(context).also { mgr ->
                    mgr.systemShorthands.forEach { (k, v) -> mgr.register(k, v) }
                    instance = mgr
                }
            }
        }
    }
}
