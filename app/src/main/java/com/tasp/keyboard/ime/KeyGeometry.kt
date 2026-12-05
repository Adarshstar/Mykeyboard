package com.tasp.keyboard.ime

import android.graphics.RectF
import com.tasp.keyboard.layout.Handedness
import com.tasp.keyboard.layout.KeyboardLayouts
import com.tasp.keyboard.layout.KeyboardMode
import com.tasp.keyboard.layout.Language
import com.tasp.keyboard.layout.Languages

data class KeyRect(val rect: RectF, val char: Char)

data class KeyboardGeometry(
    val keyRects: List<KeyRect>,
    val shiftRect: RectF,
    val modeRect: RectF,
    val emojiRect: RectF,
    val backspaceRect: RectF,
    val spaceRect: RectF,
    val enterRect: RectF,
    val commaRect: RectF = RectF(),
    val periodRect: RectF = RectF()
)

/**
 * Gboard-inspired geometry:
 * - Optional number row
 * - Staggered QWERTY
 * - Shift + letters + Backspace on last letter row
 * - Bottom: ?123 | , | emoji | space | . | Enter (round)
 */
object KeyGeometry {
    private const val GAP_X = 5f
    private const val GAP_Y = 6.5f
    private const val SIDE_PAD = 5f

    fun compute(
        mode: KeyboardMode,
        width: Int,
        height: Int,
        language: Language = Languages.ENGLISH,
        showNumberRow: Boolean = true,
        handedness: Handedness = Handedness.NONE
    ): KeyboardGeometry {
        val rows = KeyboardLayouts.rowsFor(mode, language, showNumberRow)
        val hasLetterBottomSpecial =
            mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED
        // +1 bottom toolbar row
        val rowCount = rows.size + 1
        val usableW = width - SIDE_PAD * 2
        val rowH = height / rowCount.toFloat()
        val keyRects = mutableListOf<KeyRect>()

        var shiftRect = RectF()
        var backspaceRect = RectF()

        rows.forEachIndexed { rowIndex, row ->
            val isLastLetterRow = hasLetterBottomSpecial && rowIndex == rows.lastIndex
            val letterRows = if (showNumberRow) rowIndex - 1 else rowIndex
            val top = rowIndex * rowH

            if (isLastLetterRow) {
                // Gboard: [shift ~14%] [letters] [backspace ~14%]
                val sideW = usableW * 0.135f
                val midW = usableW - sideW * 2
                shiftRect = RectF(
                    SIDE_PAD + GAP_X / 2, top + GAP_Y / 2,
                    SIDE_PAD + sideW - GAP_X / 2, top + rowH - GAP_Y / 2
                )
                backspaceRect = RectF(
                    SIDE_PAD + usableW - sideW + GAP_X / 2, top + GAP_Y / 2,
                    SIDE_PAD + usableW - GAP_X / 2, top + rowH - GAP_Y / 2
                )
                val keyW = midW / row.length.toFloat()
                val baseX = SIDE_PAD + sideW
                row.forEachIndexed { col, c ->
                    val left = baseX + col * keyW
                    keyRects.add(
                        KeyRect(
                            RectF(
                                left + GAP_X / 2, top + GAP_Y / 2,
                                left + keyW - GAP_X / 2, top + rowH - GAP_Y / 2
                            ),
                            c
                        )
                    )
                }
            } else {
                val keyW = usableW / row.length.toFloat()
                val rowOffset = when {
                    showNumberRow && rowIndex == 0 -> 0f
                    letterRows == 1 -> keyW * 0.18f
                    else -> 0f
                }
                val centered = (usableW - (row.length * keyW + rowOffset)) / 2f
                val baseX = SIDE_PAD + centered.coerceAtLeast(0f) + rowOffset
                row.forEachIndexed { col, c ->
                    val left = baseX + col * keyW
                    keyRects.add(
                        KeyRect(
                            RectF(
                                left + GAP_X / 2, top + GAP_Y / 2,
                                left + keyW - GAP_X / 2, top + rowH - GAP_Y / 2
                            ),
                            c
                        )
                    )
                }
            }
        }

        val bottomTop = (rowCount - 1) * rowH
        fun slot(a: Float, b: Float) = RectF(
            SIDE_PAD + usableW * a + GAP_X / 2,
            bottomTop + GAP_Y / 2,
            SIDE_PAD + usableW * b - GAP_X / 2,
            height - GAP_Y / 2 - 2f
        )

        // If not letter mode, put shift/backspace on bottom sides
        if (!hasLetterBottomSpecial) {
            shiftRect = slot(0.00f, 0.12f)
            backspaceRect = slot(0.88f, 1.00f)
        }

        // Bottom toolbar — Gboard style
        return KeyboardGeometry(
            keyRects = keyRects,
            shiftRect = shiftRect,
            modeRect = slot(0.00f, 0.125f),
            commaRect = slot(0.125f, 0.22f),
            emojiRect = slot(0.22f, 0.32f),
            spaceRect = slot(0.32f, 0.72f),
            periodRect = slot(0.72f, 0.82f),
            enterRect = slot(0.82f, 0.95f),
            backspaceRect = backspaceRect
        )
    }
}
