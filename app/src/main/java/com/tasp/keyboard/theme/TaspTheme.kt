package com.tasp.keyboard.theme

import android.content.Context
import android.os.Build

/**
 * Keyboard surface theme.
 * @param isPro true = requires Pro plan (glass extras + marketplace).
 * @param glassStyle optional glass treatment for elevated/frosted rendering.
 */
data class TaspTheme(
    val id: String,
    val displayName: String,
    val background: Int,
    val keyBackground: Int,
    val keyPressedBackground: Int,
    val textColor: Int,
    val dimTextColor: Int,
    val isPro: Boolean = false,
    val glassStyle: GlassStyle = GlassStyle.NONE,
    val accentHint: Int = 0xFF8B5CF6.toInt()
)

enum class GlassStyle {
    NONE,
    FROSTED,
    TINTED,
    CRYSTAL,
    LIQUID
}

object TaspThemes {
    // —— Free ——
    val DARK = TaspTheme(
        id = "dark", displayName = "Dark",
        background = 0xFF0E0E10.toInt(),
        keyBackground = 0xFF2A2A2E.toInt(),
        keyPressedBackground = 0xFF3A3A40.toInt(),
        textColor = 0xFFF5F5F7.toInt(),
        dimTextColor = 0xFF8E8E93.toInt()
    )

    val LIGHT = TaspTheme(
        id = "light", displayName = "White Indigo",
        background = 0xFFE9ECF2.toInt(),
        keyBackground = 0xFFFFFFFF.toInt(),
        keyPressedBackground = 0xFFDDE3EE.toInt(),
        textColor = 0xFF0F172A.toInt(),
        dimTextColor = 0xFF64748B.toInt(),
        accentHint = 0xFF4F46E5.toInt()
    )

    val ELECTRIC = TaspTheme(
        id = "electric", displayName = "TASP Electric",
        background = 0xFF16142B.toInt(),
        keyBackground = 0xFF231F45.toInt(),
        keyPressedBackground = TaspColors.ELECTRIC_INDIGO_ARGB,
        textColor = 0xFFFFFFFF.toInt(),
        dimTextColor = 0xFF5C5580.toInt(),
        accentHint = TaspColors.ELECTRIC_INDIGO_ARGB
    )

    // —— Pro glass extras (advanced glassmorphism) ——
    val GLASS_FROSTED = TaspTheme(
        id = "glass_frosted", displayName = "Frosted Glass",
        background = 0xE6121216.toInt(),
        keyBackground = 0xCC2C2C34.toInt(),
        keyPressedBackground = 0xE63A3A44.toInt(),
        textColor = 0xFFF8F8FA.toInt(),
        dimTextColor = 0xFFA1A1AA.toInt(),
        isPro = true,
        glassStyle = GlassStyle.FROSTED,
        accentHint = 0xFF8B5CF6.toInt()
    )

    val GLASS_AMETHYST = TaspTheme(
        id = "glass_amethyst", displayName = "Amethyst Glass",
        background = 0xE6141020.toInt(),
        keyBackground = 0xCC2A2240.toInt(),
        keyPressedBackground = 0xE64C3B78.toInt(),
        textColor = 0xFFF5F3FF.toInt(),
        dimTextColor = 0xFFC4B5FD.toInt(),
        isPro = true,
        glassStyle = GlassStyle.TINTED,
        accentHint = 0xFFA78BFA.toInt()
    )

    val GLASS_CRYSTAL = TaspTheme(
        id = "glass_crystal", displayName = "Crystal",
        background = 0xCC1A1A22.toInt(),
        keyBackground = 0x99FFFFFF.toInt(),
        keyPressedBackground = 0xB3E8E8F0.toInt(),
        textColor = 0xFFF4F4F5.toInt(),
        dimTextColor = 0xFFD4D4D8.toInt(),
        isPro = true,
        glassStyle = GlassStyle.CRYSTAL,
        accentHint = 0xFFE4E4E7.toInt()
    )

    val GLASS_OBSIDIAN = TaspTheme(
        id = "glass_obsidian", displayName = "Obsidian Glass",
        background = 0xF208080A.toInt(),
        keyBackground = 0xD91C1C22.toInt(),
        keyPressedBackground = 0xE632323A.toInt(),
        textColor = 0xFFFAFAFA.toInt(),
        dimTextColor = 0xFF71717A.toInt(),
        isPro = true,
        glassStyle = GlassStyle.FROSTED,
        accentHint = 0xFF6366F1.toInt()
    )

    val GLASS_AURORA = TaspTheme(
        id = "glass_aurora", displayName = "Aurora Glass",
        background = 0xE6101528.toInt(),
        keyBackground = 0xCC1E2A44.toInt(),
        keyPressedBackground = 0xE63B82F6.toInt(),
        textColor = 0xFFF0F9FF.toInt(),
        dimTextColor = 0xFF93C5FD.toInt(),
        isPro = true,
        glassStyle = GlassStyle.LIQUID,
        accentHint = 0xFF38BDF8.toInt()
    )

    val GLASS_LIQUID = TaspTheme(
        id = "glass_liquid", displayName = "Liquid Glass",
        background = 0xD9181820.toInt(),
        keyBackground = 0xB32A2A38.toInt(),
        keyPressedBackground = 0xCC8B5CF6.toInt(),
        textColor = 0xFFFFFFFF.toInt(),
        dimTextColor = 0xFFC4B5FD.toInt(),
        isPro = true,
        glassStyle = GlassStyle.LIQUID,
        accentHint = 0xFFA78BFA.toInt()
    )

    private val FREE = listOf(DARK, LIGHT, ELECTRIC)
    private val PRO_GLASS = listOf(
        GLASS_FROSTED, GLASS_AMETHYST, GLASS_CRYSTAL,
        GLASS_OBSIDIAN, GLASS_AURORA, GLASS_LIQUID
    )
    private val STATIC = FREE + PRO_GLASS

    fun dynamic(context: Context): TaspTheme? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        return try {
            TaspTheme(
                id = "dynamic", displayName = "Dynamic (Material You)",
                background = context.getColor(android.R.color.system_neutral1_900),
                keyBackground = context.getColor(android.R.color.system_neutral1_800),
                keyPressedBackground = context.getColor(android.R.color.system_accent1_700),
                textColor = context.getColor(android.R.color.system_neutral1_50),
                dimTextColor = context.getColor(android.R.color.system_neutral2_500),
                isPro = false
            )
        } catch (_: Exception) {
            null
        }
    }

    fun freeThemes(context: Context? = null): List<TaspTheme> {
        val dyn = context?.let { dynamic(it) }
        return if (dyn != null) listOf(dyn) + FREE else FREE
    }

    fun proGlassThemes(): List<TaspTheme> = PRO_GLASS

    /** Themes the user may apply given Pro status. */
    fun available(context: Context?, isPro: Boolean): List<TaspTheme> {
        val base = freeThemes(context)
        return if (isPro) base + PRO_GLASS else base
    }

    fun all(context: Context? = null): List<TaspTheme> {
        val dyn = context?.let { dynamic(it) }
        return if (dyn != null) listOf(dyn) + STATIC else STATIC
    }

    fun byId(id: String, context: Context? = null): TaspTheme {
        if (id == "dynamic" && context != null) dynamic(context)?.let { return it }
        return STATIC.find { it.id == id } ?: DARK
    }

    /** Resolve theme; non-Pro users fall back from locked glass themes to Dark. */
    fun resolve(id: String, context: Context?, isPro: Boolean): TaspTheme {
        val t = byId(id, context)
        return if (t.isPro && !isPro) DARK else t
    }

    fun isProTheme(id: String): Boolean = byId(id).isPro

    fun lerp(from: TaspTheme, to: TaspTheme, t: Float): TaspTheme {
        val evaluator = android.animation.ArgbEvaluator()
        fun c(a: Int, b: Int) = evaluator.evaluate(t, a, b) as Int
        return TaspTheme(
            id = to.id,
            displayName = to.displayName,
            background = c(from.background, to.background),
            keyBackground = c(from.keyBackground, to.keyBackground),
            keyPressedBackground = c(from.keyPressedBackground, to.keyPressedBackground),
            textColor = c(from.textColor, to.textColor),
            dimTextColor = c(from.dimTextColor, to.dimTextColor),
            isPro = to.isPro,
            glassStyle = to.glassStyle,
            accentHint = c(from.accentHint, to.accentHint)
        )
    }
}
