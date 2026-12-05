package com.tasp.keyboard.ime

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.ColorUtils
import com.tasp.keyboard.layout.KeyboardLayouts
import com.tasp.keyboard.layout.KeyboardMode
import com.tasp.keyboard.theme.TaspTheme

/**
 * Draws keys. Split into:
 * - drawBase: static resting keyboard (cached to bitmap)
 * - drawPressedOverlay: only the pressed key (cheap per-frame)
 */
class KeyboardRenderer {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        isSubpixelText = true
        isFakeBoldText = true
    }
    private val r = 12f // ~8dp at typical density
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1f
        color = 0x140F172A
    }
    private val tmpRect = RectF()

    private var keyBg = 0
    private var keyPressed = 0
    private var modBgCached = 0
    private var textColor = 0
    private var textOnAccent = 0xFFFFFFFF.toInt()
    private var accentEnter = 0xFF3D3BFF.toInt()
    private var accentEnterPressed = 0xFF3730A3.toInt()
    private var bg = 0
    private var lastBg = 0

    fun bindTheme(theme: TaspTheme) {
        if (theme.background != lastBg) {
            lastBg = theme.background
            bg = theme.background
            keyBg = theme.keyBackground
            keyPressed = theme.keyPressedBackground
            textColor = theme.textColor
            modBgCached = 0xFFD5DAE6.toInt() // Stitch mod key
            if (theme.accentHint != 0) {
                accentEnter = theme.accentHint
                accentEnterPressed = ColorUtils.blendARGB(theme.accentHint, 0xFF000000.toInt(), 0.2f)
            }
        } else {
            bg = theme.background
            keyBg = theme.keyBackground
            keyPressed = theme.keyPressedBackground
            textColor = theme.textColor
            modBgCached = 0xFFD5DAE6.toInt() // Stitch mod key
        }
    }

    fun drawBase(canvas: Canvas, geometry: KeyboardGeometry, mode: KeyboardMode) {
        fill.color = bg
        canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), fill)

        val keys = geometry.keyRects
        for (i in keys.indices) {
            val key = keys[i]
            drawKey(canvas, key.rect, keyBg)
            drawLabel(canvas, key.char.toString(), key.rect, 38f, textColor)
        }

        val modBg = modBgCached
        val shiftBg = if (mode == KeyboardMode.SHIFTED) keyPressed else modBg

        drawKey(canvas, geometry.shiftRect, shiftBg)
        drawLabel(canvas, "⇧", geometry.shiftRect, 26f, textColor)

        drawKey(canvas, geometry.backspaceRect, modBg)
        drawLabel(canvas, "⌫", geometry.backspaceRect, 26f, textColor)

        if (!geometry.modeRect.isEmpty) {
            drawKey(canvas, geometry.modeRect, modBg)
            drawLabel(canvas, KeyboardLayouts.modeKeyLabel(mode), geometry.modeRect, 20f, textColor)
        }
        if (!geometry.commaRect.isEmpty) {
            drawKey(canvas, geometry.commaRect, keyBg)
            drawLabel(canvas, ",", geometry.commaRect, 32f, textColor)
        }
        if (!geometry.emojiRect.isEmpty) {
            drawKey(canvas, geometry.emojiRect, modBg)
            drawLabel(canvas, "em", geometry.emojiRect, 26f, textColor)
        }
        if (!geometry.periodRect.isEmpty) {
            drawKey(canvas, geometry.periodRect, keyBg)
            drawLabel(canvas, ".", geometry.periodRect, 32f, textColor)
        }

        drawKey(canvas, geometry.spaceRect, keyBg)
        drawLabel(canvas, "space", geometry.spaceRect, 18f, textColor)

        drawKey(canvas, geometry.enterRect, accentEnter)
        drawLabel(canvas, "⏎", geometry.enterRect, 26f, textOnAccent)
    }

    fun drawPressedOverlay(
        canvas: Canvas,
        geometry: KeyboardGeometry,
        mode: KeyboardMode,
        pressed: Char?
    ) {
        if (pressed == null) return
        val keys = geometry.keyRects
        for (i in keys.indices) {
            val key = keys[i]
            if (key.char == pressed || (pressed.isLetter() && key.char == pressed.lowercaseChar())) {
                drawKey(canvas, key.rect, keyPressed, pressed = true)
                val label = if (mode == KeyboardMode.SHIFTED) key.char.uppercaseChar().toString() else key.char.toString()
                drawLabel(canvas, label, key.rect, 38f, textColor)
                return
            }
        }
        when (pressed) {
            '⇧' -> {
                drawKey(canvas, geometry.shiftRect, keyPressed, pressed = true)
                drawLabel(canvas, "⇧", geometry.shiftRect, 26f, textColor)
            }
            '⌫' -> {
                drawKey(canvas, geometry.backspaceRect, keyPressed, pressed = true)
                drawLabel(canvas, "⌫", geometry.backspaceRect, 26f, textColor)
            }
            ' ' -> {
                drawKey(canvas, geometry.spaceRect, keyPressed, pressed = true)
                drawLabel(canvas, "space", geometry.spaceRect, 18f, textColor)
            }
            '\n' -> {
                drawKey(canvas, geometry.enterRect, accentEnterPressed, pressed = true)
                drawLabel(canvas, "⏎", geometry.enterRect, 26f, textOnAccent)
            }
        }
    }

    fun draw(canvas: Canvas, geometry: KeyboardGeometry, mode: KeyboardMode, pressed: Char?, theme: TaspTheme) {
        bindTheme(theme)
        drawBase(canvas, geometry, mode)
        drawPressedOverlay(canvas, geometry, mode, pressed)
    }

    private fun drawKey(canvas: Canvas, rect: RectF, color: Int, pressed: Boolean = false) {
        if (pressed) {
            tmpRect.set(rect)
            tmpRect.inset(2.5f, 3.5f)
            fill.color = color
            canvas.drawRoundRect(tmpRect, r, r, fill)
        } else {
            fill.color = color
            canvas.drawRoundRect(rect, r, r, fill)
            canvas.drawRoundRect(rect, r, r, edge)
        }
    }

    private fun drawLabel(canvas: Canvas, label: String, rect: RectF, size: Float, color: Int) {
        if (rect.isEmpty) return
        textPaint.textSize = size
        textPaint.color = color
        val y = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, rect.centerX(), y, textPaint)
    }
}
