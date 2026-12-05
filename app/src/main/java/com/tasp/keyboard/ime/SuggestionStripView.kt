package com.tasp.keyboard.ime

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View

/** Stitch suggestion strip — plate #E9ECF2, white pills, first chip soft indigo */
class SuggestionStripView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var onPick: ((String) -> Unit)? = null
    var onLongPin: ((String) -> Unit)? = null
    private var words: List<String> = emptyList()
    private var vaultMode = false
    private var status: String = "Suggestions"
    private val chips = mutableListOf<RectF>()
    private val bg = Paint().apply { color = 0xFFE4E7ED.toInt() }
    private val chip = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val chipPrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEEF2FF.toInt() }
    private val chipVault = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFEEF2FF.toInt() }
    private val divider = Paint().apply { color = 0xFFD5DAE6.toInt(); strokeWidth = 1.5f }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0F172A.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 36f
        isSubpixelText = true
    }
    private val textPrimary = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3730A3.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 36f
        isFakeBoldText = true
        isSubpixelText = true
    }
    private val chipEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0x140F172A.toInt()
    }
    private val caption = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF64748B.toInt()
        textAlign = Paint.Align.CENTER
        textSize = 26f
    }
    private var downIndex = -1
    private var longFired = false
    private val handler = Handler(Looper.getMainLooper())
    private val longRunnable = Runnable {
        if (downIndex >= 0 && vaultMode) {
            words.getOrNull(downIndex)?.let {
                longFired = true
                onLongPin?.invoke(it)
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            }
        }
    }

    fun setWords(list: List<String>) {
        val next = list.take(3)
        if (!vaultMode && words == next) return
        words = next
        vaultMode = false
        postInvalidateOnAnimation()
    }

    fun setVaultClips(list: List<String>) {
        val next = list.take(3)
        if (vaultMode && words == next) return
        words = next
        vaultMode = true
        postInvalidateOnAnimation()
    }

    fun setStatus(text: String) {
        if (status == text) return
        status = text
        if (words.isEmpty()) postInvalidateOnAnimation()
    }

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        val dens = resources.displayMetrics.density
        val height = (50 * dens).toInt()
        setMeasuredDimension(width, height)
        chips.clear()
        val gap = 8f * dens
        val side = 8f * dens
        val cw = (width - side * 2 - gap * 2) / 3f
        val top = 6f * dens
        val bot = height - 6f * dens
        repeat(3) { i ->
            chips.add(RectF(side + i * (cw + gap), top, side + i * (cw + gap) + cw, bot))
        }
    }

    override fun onDraw(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)
        if (words.isEmpty()) {
            c.drawText(status, width / 2f, height / 2f + 8f, caption)
            return
        }
        words.forEachIndexed { i, w ->
            val r = chips.getOrNull(i) ?: return@forEachIndexed
            val rr = r.height() / 2f
            val isOtp = vaultMode && com.tasp.keyboard.otp.OtpDetector.looksLikeOtp(w)
            val face = when {
                vaultMode -> chipVault
                i == 0 -> chipPrimary
                else -> chip
            }
            c.drawRoundRect(r, rr, rr, face)
            c.drawRoundRect(r, rr, rr, chipEdge)
            if (i > 0) {
                val x = r.left - 3f * resources.displayMetrics.density
                c.drawLine(x, r.top + 8f, x, r.bottom - 8f, divider)
            }
            val paint = if (!vaultMode && i == 0) textPrimary else text
            val label = when {
                isOtp -> (com.tasp.keyboard.otp.OtpDetector.extractFromText(w) ?: w).take(10)
                vaultMode -> w.take(14)
                else -> w.take(18)
            }
            val y = r.centerY() - (paint.descent() + paint.ascent()) / 2f
            c.drawText(label, r.centerX(), y, paint)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> {
                downIndex = chips.indexOfFirst { r ->
                    val px = r.width() * 0.08f
                    val py = r.height() * 0.15f
                    e.x >= r.left - px && e.x <= r.right + px &&
                        e.y >= r.top - py && e.y <= r.bottom + py
                }
                longFired = false
                if (downIndex >= 0 && vaultMode) {
                    handler.postDelayed(longRunnable, 450L)
                }
                return downIndex >= 0
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longRunnable)
                val idx = downIndex
                downIndex = -1
                if (e.action == MotionEvent.ACTION_UP && idx >= 0 && !longFired) {
                    words.getOrNull(idx)?.let { onPick?.invoke(it) }
                }
                return true
            }
        }
        return true
    }
}
