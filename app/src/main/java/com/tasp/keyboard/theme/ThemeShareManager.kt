package com.tasp.keyboard.theme

import android.content.Context
import android.content.Intent
import org.json.JSONObject

/**
 * ThemeShareManager — export / import / share custom themes as a portable JSON file.
 *
 * Serialization format (v1):
 *   {
 *     "taspTheme": 1,
 *     "id": "...",
 *     "name": "...",
 *     "background": "#RRGGBB",
 *     "keyBackground": "#RRGGBB",
 *     "keyPressedBackground": "#RRGGBB",
 *     "textColor": "#RRGGBB",
 *     "dimTextColor": "#RRGGBB",
 *     "accentColor": "#RRGGBB",
 *     "keyCornerRadius": 12.0,
 *     "keyBorderWidth": 0.0,
 *     "keyBorderColor": "#RRGGBB"
 *   }
 *
 * Nothing here logs theme contents or writes secrets — the payload is the
 * theme the user explicitly chose to share.
 */
object ThemeShareManager {

    private const val FORMAT_VERSION = 1
    private const val KEY_FORMAT = "taspTheme"
    private const val COLOR_PREFIX = "#"

    /** Serialize a theme to JSON; returns null if the theme id is unknown. */
    fun exportTheme(context: Context, themeId: String): String? {
        val theme = CustomThemeManager.getInstance(context).getTheme(themeId) ?: return null
        return runCatching {
            JSONObject()
                .put(KEY_FORMAT, FORMAT_VERSION)
                .put("id", theme.id)
                .put("name", theme.name)
                .put("background", toHex(theme.background))
                .put("keyBackground", toHex(theme.keyBackground))
                .put("keyPressedBackground", toHex(theme.keyPressedBackground))
                .put("textColor", toHex(theme.textColor))
                .put("dimTextColor", toHex(theme.dimTextColor))
                .put("accentColor", toHex(theme.accentColor))
                .put("keyCornerRadius", theme.keyCornerRadius.toDouble())
                .put("keyBorderWidth", theme.keyBorderWidth.toDouble())
                .put("keyBorderColor", toHex(theme.keyBorderColor))
                .toString()
        }.getOrNull()
    }

    /**
     * Import a theme from JSON; returns the new theme id, or null if the
     * payload is malformed / not a TASP theme. Never throws on bad input.
     */
    fun importTheme(context: Context, json: String): String? {
        val parsed = runCatching { JSONObject(json) }.getOrNull() ?: return null
        if (parsed.optInt(KEY_FORMAT, 0) != FORMAT_VERSION) return null

        val name = parsed.optString("name").takeIf { it.isNotBlank() } ?: "Imported theme"
        val background = fromHex(parsed.optString("background")) ?: return null
        val keyBackground = fromHex(parsed.optString("keyBackground")) ?: background
        val keyPressed = fromHex(parsed.optString("keyPressedBackground")) ?: background
        val textColor = fromHex(parsed.optString("textColor")) ?: 0xFFFFFFFF.toInt()
        val dimText = fromHex(parsed.optString("dimTextColor")) ?: 0x99FFFFFF.toInt()
        val accent = fromHex(parsed.optString("accentColor")) ?: background
        val cornerRadius = parsed.optDouble("keyCornerRadius", 12.0).toFloat()
        val borderWidth = parsed.optDouble("keyBorderWidth", 0.0).toFloat()
        val borderColor = fromHex(parsed.optString("keyBorderColor")) ?: 0x00000000

        val newId = "imported_" + System.currentTimeMillis()
        val theme = CustomTheme(
            id = newId,
            name = name,
            background = background,
            keyBackground = keyBackground,
            keyPressedBackground = keyPressed,
            textColor = textColor,
            dimTextColor = dimText,
            accentColor = accent,
            keyCornerRadius = cornerRadius,
            keyBorderWidth = borderWidth,
            keyBorderColor = borderColor
        )
        CustomThemeManager.getInstance(context).saveTheme(theme)
        return newId
    }

    /** An ACTION_SEND intent for sharing a theme string. */
    fun shareIntent(context: Context, json: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, json)
            putExtra(Intent.EXTRA_SUBJECT, "TASP theme")
        }
    }

    private fun toHex(color: Int): String {
        val argb = color.toLong() and 0xFFFFFFFFL
        return COLOR_PREFIX + argb.toString(16).padStart(8, '0').uppercase()
    }

    /** Parse "#RRGGBB" or "#AARRGGBB" into an ARGB int; null on malformed input. */
    private fun fromHex(hex: String?): Int? {
        if (hex == null || !hex.startsWith(COLOR_PREFIX)) return null
        val raw = hex.removePrefix(COLOR_PREFIX)
        return when (raw.length) {
            6 -> runCatching { 0xFF000000.toInt() or raw.toInt(16) }.getOrNull()
            8 -> runCatching { raw.toLong(16).toInt() }.getOrNull()
            else -> null
        }
    }
}
