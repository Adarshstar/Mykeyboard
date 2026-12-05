package com.tasp.keyboard.ime

import android.graphics.RectF
import kotlin.math.hypot

/**
 * Always-on Apple / Gboard-style fat-finger hit testing.
 *
 * - Visual key ≠ touch target (expanded into gaps; extra pad below)
 * - Undershoot bias: scoring center sits above visual center
 * - Optional next-letter weights (LM): likely next keys attract touches
 * - Sticky hysteresis + row-lock so fingers don't jitter between keys
 */
class FastHitGrid {
    private var cell = 48f
    private var cols = 1
    private var rows = 1
    private val buckets = HashMap<Int, MutableList<KeyRect>>(64)
    private var specials: List<Pair<RectF, Char>> = emptyList()
    private var padX = 16f
    private var padY = 18f
    private var undershootBiasY = 0.16f
    /** char → attraction multiplier (1f = neutral). Set from composing LM. */
    private var nextWeights: Map<Char, Float> = emptyMap()

    fun setNextLetterWeights(weights: Map<Char, Float>) {
        nextWeights = weights
    }

    fun clearNextLetterWeights() {
        nextWeights = emptyMap()
    }

    fun rebuild(geometry: KeyboardGeometry, width: Int, height: Int) {
        buckets.clear()
        if (width <= 0 || height <= 0) return
        cell = (width / 10f).coerceIn(32f, 72f)
        cols = ((width / cell).toInt() + 1).coerceAtLeast(1)
        rows = ((height / cell).toInt() + 1).coerceAtLeast(1)
        // Always-on fat targets ~32% / ~40% of cell (stronger than 1.0.33)
        padX = (cell * 0.32f).coerceAtLeast(14f)
        padY = (cell * 0.40f).coerceAtLeast(16f)
        undershootBiasY = 0.16f
        for (k in geometry.keyRects) {
            indexRect(k.rect, k)
        }
        specials = listOf(
            geometry.shiftRect to '⇧',
            geometry.backspaceRect to '⌫',
            geometry.modeRect to '?',
            geometry.commaRect to ',',
            geometry.emojiRect to '☺',
            geometry.periodRect to '.',
            geometry.spaceRect to ' ',
            geometry.enterRect to '\n'
        ).filter { !it.first.isEmpty }
    }

    private fun indexRect(r: RectF, key: KeyRect) {
        val left = r.left - padX
        val right = r.right + padX
        val top = r.top - padY
        val bottom = r.bottom + padY * 1.25f
        val c0 = (left / cell).toInt().coerceIn(0, cols - 1)
        val c1 = (right / cell).toInt().coerceIn(0, cols - 1)
        val r0 = (top / cell).toInt().coerceIn(0, rows - 1)
        val r1 = (bottom / cell).toInt().coerceIn(0, rows - 1)
        for (ry in r0..r1) {
            for (cx in c0..c1) {
                buckets.getOrPut(ry * cols + cx) { ArrayList(8) }.add(key)
            }
        }
    }

    private fun weightFor(ch: Char): Float {
        val w = nextWeights[ch.lowercaseChar()] ?: nextWeights[ch] ?: 1f
        return w.coerceIn(0.55f, 1.85f)
    }

    /** Lower is better. Weighted by inverse next-letter attraction. */
    private fun score(x: Float, y: Float, r: RectF, ch: Char): Float {
        val cx = r.centerX()
        val cy = r.centerY() - r.height() * undershootBiasY
        val dx = x - cx
        val dy = y - cy
        val dist2 = dx * dx + dy * dy
        return dist2 / weightFor(ch)
    }

    fun hitKey(x: Float, y: Float): KeyRect? {
        val cx = (x / cell).toInt().coerceIn(0, cols - 1)
        val ry = (y / cell).toInt().coerceIn(0, rows - 1)
        var best: KeyRect? = null
        var bestScore = Float.MAX_VALUE
        for (dy in -1..1) {
            for (dx in -1..1) {
                val cc = (cx + dx).coerceIn(0, cols - 1)
                val rr = (ry + dy).coerceIn(0, rows - 1)
                val list = buckets[rr * cols + cc] ?: continue
                for (k in list) {
                    val r = k.rect
                    val extraBottom = padY * 0.55f
                    if (x >= r.left - padX && x <= r.right + padX &&
                        y >= r.top - padY * 0.7f && y <= r.bottom + padY + extraBottom
                    ) {
                        val s = score(x, y, r, k.char)
                        if (s < bestScore) {
                            bestScore = s
                            best = k
                        }
                    }
                }
            }
        }
        return best
    }

    fun hitSpecial(x: Float, y: Float): Char? {
        var best: Char? = null
        var bestDist = Float.MAX_VALUE
        for ((r, ch) in specials) {
            val isSpace = ch == ' '
            val px = if (isSpace) (r.width() * 0.08f).coerceAtLeast(10f)
            else (r.width() * 0.20f).coerceAtLeast(16f)
            val py = if (isSpace) (r.height() * 0.48f).coerceAtLeast(18f)
            else (r.height() * 0.40f).coerceAtLeast(16f)
            if (x >= r.left - px && x <= r.right + px &&
                y >= r.top - py * 0.75f && y <= r.bottom + py * 1.15f
            ) {
                val cx = r.centerX()
                val cy = r.centerY() - r.height() * 0.1f
                val d = (x - cx) * (x - cx) + (y - cy) * (y - cy)
                if (d < bestDist) {
                    bestDist = d
                    best = ch
                }
            }
        }
        return best
    }

    fun hitKeySticky(
        x: Float,
        y: Float,
        sticky: KeyRect?,
        switchRadiusPx: Float,
        holdMs: Long = 0L,
        minHoldMs: Long = 32L
    ): KeyRect? {
        val next = hitKey(x, y) ?: return sticky
        if (sticky == null) return next
        if (next.char == sticky.char) return sticky

        val sameRow = kotlin.math.abs(next.rect.centerY() - sticky.rect.centerY()) <
            (sticky.rect.height() * 0.55f)
        // Stickier: need stronger evidence to leave current key (Apple always-on)
        val distFactor = if (sameRow) 0.82f else 0.70f
        val radius = if (sameRow) switchRadiusPx * 1.05f else switchRadiusPx * 1.25f

        val midX = (sticky.rect.centerX() + next.rect.centerX()) * 0.5f
        val midY = (sticky.rect.centerY() + next.rect.centerY()) * 0.5f
        val distFromSticky = hypot(x - sticky.rect.centerX(), y - sticky.rect.centerY())
        val nearMid = hypot(x - midX, y - midY) < radius * 0.4f
        val farEnough = distFromSticky > radius
        val stickyScore = score(x, y, sticky.rect, sticky.char)
        val nextScore = score(x, y, next.rect, next.char)
        val clearlyCloser = nextScore < stickyScore * distFactor
        val heldLongEnough = holdMs >= minHoldMs

        return if ((nearMid || farEnough) && clearlyCloser && heldLongEnough) next else sticky
    }
}
