package com.tasp.keyboard.ui.icons

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.tasp.keyboard.R

/**
 * Loads TASP stroke vector icons and applies a solid tint.
 *
 * Source assets are Android Vector Drawables (`res/drawable/ic_tasp_*.xml`)
 * authored as 24×24 stroke SVGs (pathData compatible with SVG path syntax).
 * We do **not** ship emoji; chrome always uses these vectors.
 */
object TaspIcons {
    const val COLOR_SLATE = 0xFF0F172A.toInt()
    const val COLOR_ON_ACCENT = 0xFFFFFFFF.toInt()
    const val COLOR_ACCENT = 0xFF4F46E5.toInt()

    @DrawableRes val clipboard = R.drawable.ic_tasp_clipboard
    @DrawableRes val bolt = R.drawable.ic_tasp_bolt
    @DrawableRes val undo = R.drawable.ic_tasp_undo
    @DrawableRes val mic = R.drawable.ic_tasp_mic
    @DrawableRes val oneHand = R.drawable.ic_tasp_onehand
    @DrawableRes val settings = R.drawable.ic_tasp_settings

    /** Mutable tinted copy — safe to mutate bounds per draw. */
    fun tinted(context: Context, @DrawableRes id: Int, color: Int): Drawable? {
        val base = ContextCompat.getDrawable(context, id) ?: return null
        val d = DrawableCompat.wrap(base.mutate())
        DrawableCompat.setTint(d, color)
        return d
    }

    fun toolbarSlot(context: Context, index: Int, active: Boolean): Drawable? {
        val id = when (index) {
            0 -> clipboard
            1 -> bolt
            2 -> undo
            3 -> mic
            4 -> oneHand
            5 -> settings
            else -> return null
        }
        return tinted(context, id, if (active) COLOR_ON_ACCENT else COLOR_SLATE)
    }
}
