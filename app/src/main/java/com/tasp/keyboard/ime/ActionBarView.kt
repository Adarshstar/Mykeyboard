package com.tasp.keyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.tasp.keyboard.ui.icons.TaspIcons

/**
 * Stitch toolbar — plate #E9ECF2, white pills, **custom stroke SVG icons** (no emoji).
 *
 * Icons: [TaspIcons] → `res/drawable/ic_tasp_*.xml` (VectorDrawable pathData).
 * Active mic / one-hand: indigo chip + white-tinted icon.
 */
class ActionBarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var onClipboard: (() -> Unit)? = null
    var onVaultPaste: (() -> Unit)? = null
    var onUndo: (() -> Unit)? = null
    var onMic: (() -> Unit)? = null
    var onOneHand: (() -> Unit)? = null
    var onSettings: (() -> Unit)? = null
    var oneHandActive: Boolean = false
        set(value) { field = value; invalidate() }
    var micActive: Boolean = false
        set(value) { field = value; invalidate() }

    private val slots = Array(6) { RectF() }
    private var pressed = -1
    private val bg = Paint().apply { color = 0xFFE4E7ED.toInt() }
    private val chip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val chipPress = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE0E7FF.toInt() }
    private val chipActive = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF3D3BFF.toInt() }
    private val chipEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0x140F172A.toInt()
    }

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        val dens = resources.displayMetrics.density
        val height = (44 * dens).toInt()
        setMeasuredDimension(width, height)
        val gap = 7f * dens
        val side = 8f * dens
        val cw = (width - side * 2 - gap * 5) / 6f
        val top = 6f * dens
        val bot = height - 6f * dens
        repeat(6) { i ->
            slots[i].set(side + i * (cw + gap), top, side + i * (cw + gap) + cw, bot)
        }
    }

    override fun onDraw(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        val dens = resources.displayMetrics.density
        val iconPad = 10f * dens
        slots.forEachIndexed { i, r ->
            val active = (i == 3 && micActive) || (i == 4 && oneHandActive)
            val paint = when {
                i == pressed -> chipPress
                active -> chipActive
                else -> chip
            }
            val rr = r.height() / 2f
            c.drawRoundRect(r, rr, rr, paint)
            if (!active) c.drawRoundRect(r, rr, rr, chipEdge)

            // SVG vector → tinted Drawable → bounds inside chip
            TaspIcons.toolbarSlot(context, i, active)?.let { d ->
                d.setBounds(
                    (r.left + iconPad).toInt(),
                    (r.top + iconPad).toInt(),
                    (r.right - iconPad).toInt(),
                    (r.bottom - iconPad).toInt()
                )
                d.draw(c)
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x
        val y = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                pressed = slotAt(x, y)
                if (pressed >= 0) {
                    performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val up = slotAt(x, y)
                val which = if (event.actionMasked == MotionEvent.ACTION_UP) up else -1
                if (which >= 0 && which == pressed) {
                    when (which) {
                        0 -> onClipboard?.invoke()
                        1 -> onVaultPaste?.invoke()
                        2 -> onUndo?.invoke()
                        3 -> onMic?.invoke()
                        4 -> onOneHand?.invoke()
                        5 -> onSettings?.invoke()
                    }
                }
                pressed = -1
                invalidate()
            }
        }
        return true
    }

    private fun slotAt(x: Float, y: Float): Int {
        slots.forEachIndexed { i, r ->
            val px = r.width() * 0.12f
            val py = r.height() * 0.2f
            if (x >= r.left - px && x <= r.right + px && y >= r.top - py && y <= r.bottom + py) return i
        }
        return -1
    }
}
