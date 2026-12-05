package com.tasp.keyboard.ime

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.tasp.keyboard.layout.KeyboardLayouts
import com.tasp.keyboard.layout.KeyboardMode
import com.tasp.keyboard.layout.Languages
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.theme.TaspThemes

/**
 * Canvas keyboard — Stitch white–indigo layout with expanded hitboxes and hold-delete.
 */
class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isClickable = true
        isFocusable = false
    }

    interface Listener {
        fun onChar(c: Char)
        fun onText(text: String) {}
        fun onBackspace()
        fun onDeleteWord()
        fun onSpace()
        fun onCursorDelta(deltaX: Int, deltaY: Int = 0) {}
        fun onGlideWord(word: String) {}
        fun onEnter()
    }

    var listener: Listener? = null
    private val renderer = KeyboardRenderer()
    private val hitGrid = FastHitGrid()

    /** Apple-style dynamic targets: boost likely next letters from LM. */
    fun setNextLetterWeights(weights: Map<Char, Float>) {
        hitGrid.setNextLetterWeights(weights)
    }

    fun clearNextLetterWeights() {
        hitGrid.clearNextLetterWeights()
    }
    private var cachedTheme: com.tasp.keyboard.theme.TaspTheme? = null
    private var lastPressedForDraw: Char? = null
    /** Static resting keyboard; rebuilt only on geometry/theme/mode change. */
    private var baseBitmap: android.graphics.Bitmap? = null
    private var baseCanvas: android.graphics.Canvas? = null
    private var baseDirty = true
    private var lastMeasureKey: String = ""
    private var glideTrailEnabled: Boolean = true
    private var lastMeasuredH: Int = 0
    private val platePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF8FAFC.toInt() }
    private val plateEdgePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2f
        color = 0x224F46E5
    }
    private val handlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFCBD5E1.toInt() }
    private val gutterPaint = android.graphics.Paint().apply { color = 0xFFE4E7ED.toInt() }
    private val plateRect = android.graphics.RectF()
    private val handleRect = android.graphics.RectF()
    private val glidePath = android.graphics.Path()
    private val blitPaint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    private var mode = KeyboardMode.LETTERS
    private var geometry = KeyGeometry.compute(mode, 1, 1)
    private var pressed: Char? = null
    private var stickyKey: KeyRect? = null
    private var candidateChar: Char? = null
    private var candidateHoldStartMs = 0L
    private val pressLinger = Runnable {
        pressed = null
        stickyKey = null
        postInvalidateOnAnimation()
    }
    private var backspaceDownX = 0f
    private var onBackspaceKey = false
    private var spaceScrub = false
    private var spaceDownX = 0f
    private var spaceLastX = 0f
    private var spaceLastY = 0f
    private var spaceMoved = false
    private var oneHandOffsetX = 0f
    private var floatingInsetX = 0f
    private var floatingInsetY = 0f
    private var contentWidth = 0
    private var contentHeight = 0
    private var emojiPanel = false
    private var emojiCategory = 0 // 0 = recent
    private var lastShiftTapMs = 0L
    private var shiftLocked = false
    private val emojiCells = mutableListOf<Pair<android.graphics.RectF, String>>()
    private val emojiBg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF1F5F9.toInt() }
    private val emojiChip = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    private val emojiText = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 36f
    }
    private val emojiBack = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3D3BFF.toInt()
    }
    private val emojiBackText = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 28f
        isFakeBoldText = true
    }
    private val glidePoints = mutableListOf<android.graphics.PointF>()
    private val glideKeys = mutableListOf<Char>()
    private var gliding = false
    private var longPressArmed = false
    private var longPressChar: Char? = null
    private var longPressAlts: List<Char> = emptyList()
    private var longPressIndex = 0
    private var longPressAnchor: android.graphics.RectF? = null
    private val longPressHandler = Handler(Looper.getMainLooper())
    private val longPressRunnable = Runnable { showLongPressPopup() }
    private val popupBg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
    }
    private val popupEdge = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 1.5f
        color = 0x140F172A
    }
    private val popupChip = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF3D3BFF.toInt()
    }
    private val popupText = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF0F172A.toInt()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 40f
        isFakeBoldText = true
    }
    private val popupTextOn = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = android.graphics.Paint.Align.CENTER
        textSize = 40f
        isFakeBoldText = true
    }
    private val trailPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x994F46E5.toInt()
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var repeating = false

    private val deleteRepeat = object : Runnable {
        override fun run() {
            if (!onBackspaceKey) return
            listener?.onBackspace()
            feedback(HapticFeedbackConstants.KEYBOARD_TAP, AudioManager.FX_KEYPRESS_DELETE)
            handler.postDelayed(this, 45L)
        }
    }

    fun applyPrefs() {
        lastMeasureKey = ""
        cachedTheme = null
        baseDirty = true
        glideTrailEnabled = try { TaspPreferences.isGlideTrailEnabled(context) } catch (_: Exception) { true }
        requestLayout()
        postInvalidateOnAnimation()
    }

    private fun ensureBaseBitmap(theme: com.tasp.keyboard.theme.TaspTheme) {
        val w = contentWidth.coerceAtLeast(1)
        val h = contentHeight.coerceAtLeast(1)
        val bmp = baseBitmap
        if (bmp == null || bmp.width != w || bmp.height != h || bmp.isRecycled) {
            bmp?.recycle()
            val nb = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
            baseBitmap = nb
            baseCanvas = android.graphics.Canvas(nb)
            baseDirty = true
        }
        if (baseDirty) {
            val c = baseCanvas ?: return
            renderer.bindTheme(theme)
            renderer.drawBase(c, geometry, mode)
            baseDirty = false
        }
    }

    private fun smoothInvalidate() {
        postInvalidateOnAnimation()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val fullW = MeasureSpec.getSize(widthMeasureSpec)
        // Snapshot prefs once — they are cached, but avoid repeated calls + geometry rebuild
        val floating = try { TaspPreferences.isFloatingEnabled(context) } catch (_: Exception) { false }
        val oneHand = try { TaspPreferences.isOneHandedEnabled(context) } catch (_: Exception) { false }
        val left = try { TaspPreferences.isOneHandedLeft(context) } catch (_: Exception) { false }
        val scale = try { TaspPreferences.keyboardHeightScale(context) } catch (_: Exception) { 1f }
        val large = try { TaspPreferences.isLargeKeysEnabled(context) } catch (_: Exception) { false }
        val numberRow = try { TaspPreferences.isNumberRowEnabled(context) } catch (_: Exception) { true }
        val langId = try { TaspPreferences.languageId(context) } catch (_: Exception) { "english" }
        val dens = resources.displayMetrics.density
        val key = "$fullW|$mode|$floating|$oneHand|$left|$scale|$large|$numberRow|$langId"
        if (key == lastMeasureKey && lastMeasuredH > 0 && geometry.keyRects.isNotEmpty()) {
            setMeasuredDimension(fullW, lastMeasuredH)
            return
        }
        lastMeasureKey = key
        floatingInsetX = if (floating) 12f * dens else 0f
        floatingInsetY = if (floating) 8f * dens else 0f
        val scaleW = when {
            floating -> 0.92f
            oneHand -> 0.72f
            else -> 1f
        }
        contentWidth = ((fullW - floatingInsetX * 2) * scaleW).toInt().coerceAtLeast(1)
        oneHandOffsetX = when {
            floating -> floatingInsetX + ((fullW - floatingInsetX * 2 - contentWidth) / 2f)
            !oneHand -> 0f
            left -> 0f
            else -> (fullW - contentWidth).toFloat()
        }
        val numberBoost = if (numberRow) 1.12f else 1f
        val largeBoost = if (large) 1.08f else 1f
        val floatBoost = if (floating) 0.82f else 1f
        contentHeight = (fullW * 0.64f * scale * numberBoost * largeBoost * floatBoost).toInt()
        val totalH = contentHeight + if (floating) (floatingInsetY * 2).toInt() else 0
        lastMeasuredH = totalH
        setMeasuredDimension(fullW, totalH)
        val lang = Languages.byId(langId, context)
        geometry = KeyGeometry.compute(mode, contentWidth, contentHeight, lang, numberRow)
        hitGrid.rebuild(geometry, contentWidth, contentHeight)
        cachedTheme = null
        baseDirty = true
    }

    override fun onDraw(canvas: android.graphics.Canvas) {
        val theme = cachedTheme ?: run {
            val pro = TaspPreferences.isProUnlocked(context)
            TaspThemes.resolve(TaspPreferences.themeId(context), context, pro).also { cachedTheme = it }
        }
        canvas.save()
        canvas.translate(oneHandOffsetX, floatingInsetY)
        if (floatingInsetY > 0f) {
            plateRect.set(-6f, -floatingInsetY + 2f, contentWidth + 6f, contentHeight + floatingInsetY - 2f)
            canvas.drawRoundRect(plateRect, 20f, 20f, platePaint)
            canvas.drawRoundRect(plateRect, 20f, 20f, plateEdgePaint)
            val hx = contentWidth / 2f
            handleRect.set(hx - 22f, -floatingInsetY + 6f, hx + 22f, -floatingInsetY + 10f)
            canvas.drawRoundRect(handleRect, 3f, 3f, handlePaint)
        }
        if (oneHandOffsetX > 0f || (contentWidth > 0 && contentWidth < width)) {
            canvas.drawRect(-oneHandOffsetX, 0f, 0f, height.toFloat(), gutterPaint)
            canvas.drawRect(contentWidth.toFloat(), 0f, width - oneHandOffsetX, height.toFloat(), gutterPaint)
        }
        if (emojiPanel) {
            drawEmojiPanel(canvas)
        } else {
            // Base bitmap (static) + pressed overlay only — dirty-rect style
            ensureBaseBitmap(theme)
            val base = baseBitmap
            if (base != null && !base.isRecycled) {
                canvas.drawBitmap(base, 0f, 0f, blitPaint)
                renderer.bindTheme(theme)
                renderer.drawPressedOverlay(canvas, geometry, mode, pressed)
            } else {
                renderer.draw(canvas, geometry, mode, pressed, theme)
            }
        }
        if (glideTrailEnabled && glidePoints.size >= 2) {
            glidePath.reset()
            glidePath.moveTo(glidePoints[0].x, glidePoints[0].y)
            for (i in 1 until glidePoints.size) glidePath.lineTo(glidePoints[i].x, glidePoints[i].y)
            canvas.drawPath(glidePath, trailPaint)
        }
        drawLongPressPopup(canvas)
        canvas.restore()
    }

    
    private fun cancelLongPressPopup() {
        longPressHandler.removeCallbacks(longPressRunnable)
        longPressArmed = false
    }

    private fun showLongPressPopup() {
        val ch = pressed ?: return
        val lang = Languages.byId(TaspPreferences.languageId(context), context)
        val digitSym = mapOf(
            '1' to "!½⅓¼",
            '2' to "@⅔",
            '3' to "#¾",
            '4' to "$€£",
            '5' to "%‰",
            '6' to "^",
            '7' to "&",
            '8' to "*",
            '9' to "(",
            '0' to ")",
            '.' to "…·•",
            ',' to ";",
            '-' to "—–_",
            '!' to "¡",
            '?' to "¿"
        )
        val fromDigits = digitSym[ch] ?: ""
        val fromLang = lang.accents[ch] ?: lang.accents[ch.lowercaseChar()] ?: ""
        val alts = (fromDigits + fromLang).map { it }.distinct()
        if (alts.isEmpty()) return
        longPressArmed = true
        longPressChar = ch
        longPressAlts = listOf(ch) + alts.take(8)
        longPressIndex = 0
        longPressAnchor = geometry.keyRects.find { it.char == ch || it.char == ch.lowercaseChar() }?.rect
        feedback(HapticFeedbackConstants.LONG_PRESS)
        postInvalidateOnAnimation()
    }

    
    private fun drawEmojiPanel(canvas: android.graphics.Canvas) {
        emojiCells.clear()
        val dens = resources.displayMetrics.density
        val pad = 6f * dens
        val tabH = 36f * dens
        val barH = 40f * dens
        val cols = 8
        val rows = 4
        val cats = com.tasp.keyboard.emoji.EmojiData.categories
        val catIdx = emojiCategory.coerceIn(0, cats.lastIndex)
        val list = if (cats[catIdx].id == "recent") {
            com.tasp.keyboard.emoji.RecentEmojiStore.list(context)
        } else {
            cats[catIdx].items
        }
        canvas.drawRoundRect(android.graphics.RectF(0f, 0f, contentWidth.toFloat(), contentHeight.toFloat()), 16f, 16f, emojiBg)
        // category tabs
        val tabW = (contentWidth - pad * 2) / cats.size
        cats.forEachIndexed { i, cat ->
            val x0 = pad + i * tabW
            val rect = android.graphics.RectF(x0 + 1f, pad, x0 + tabW - 1f, pad + tabH)
            if (i == catIdx) {
                canvas.drawRoundRect(rect, 12f, 12f, emojiBack)
                emojiBackText.textSize = 22f
                val y = rect.centerY() - (emojiBackText.descent() + emojiBackText.ascent()) / 2f
                canvas.drawText(cat.icon, rect.centerX(), y, emojiBackText)
            } else {
                canvas.drawRoundRect(rect, 12f, 12f, emojiChip)
                emojiText.textSize = 22f
                val y = rect.centerY() - (emojiText.descent() + emojiText.ascent()) / 2f
                canvas.drawText(cat.icon, rect.centerX(), y, emojiText)
            }
            emojiCells.add(rect to "__CAT_$i")
        }
        emojiText.textSize = 36f
        emojiBackText.textSize = 28f
        // grid
        val gridTop = pad + tabH + 4f * dens
        val gridBottom = contentHeight - barH
        val cellW = (contentWidth - pad * 2) / cols
        val cellH = (gridBottom - gridTop) / rows
        var i = 0
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                if (i >= list.size) break
                val e = list[i++]
                val x0 = pad + c * cellW
                val y0 = gridTop + r * cellH
                val rect = android.graphics.RectF(x0 + 2f, y0 + 2f, x0 + cellW - 2f, y0 + cellH - 2f)
                canvas.drawRoundRect(rect, 10f, 10f, emojiChip)
                val y = rect.centerY() - (emojiText.descent() + emojiText.ascent()) / 2f
                canvas.drawText(e, rect.centerX(), y, emojiText)
                emojiCells.add(rect to e)
            }
        }
        // ABC back
        val backR = android.graphics.RectF(pad, contentHeight - barH + 4f * dens, pad + 72f * dens, contentHeight - pad)
        canvas.drawRoundRect(backR, 14f, 14f, emojiBack)
        val by = backR.centerY() - (emojiBackText.descent() + emojiBackText.ascent()) / 2f
        canvas.drawText("ABC", backR.centerX(), by, emojiBackText)
        emojiCells.add(backR to "__BACK__")
        // delete
        val delR = android.graphics.RectF(contentWidth - pad - 56f * dens, contentHeight - barH + 4f * dens, contentWidth - pad, contentHeight - pad)
        canvas.drawRoundRect(delR, 14f, 14f, emojiChip)
        emojiText.textSize = 26f
        val dy = delR.centerY() - (emojiText.descent() + emojiText.ascent()) / 2f
        canvas.drawText("⌫", delR.centerX(), dy, emojiText)
        emojiCells.add(delR to "__DEL__")
        emojiText.textSize = 36f
    }

    private fun drawLongPressPopup(canvas: android.graphics.Canvas) {
        if (!longPressArmed || longPressAlts.isEmpty()) return
        val dens = resources.displayMetrics.density
        val cell = 48f * dens
        val gap = 4f * dens
        val pad = 8f * dens
        val totalW = longPressAlts.size * cell + (longPressAlts.size - 1) * gap + pad * 2
        val totalH = cell + pad * 2
        val anchor = longPressAnchor
        var left = (anchor?.centerX() ?: (width / 2f)) - totalW / 2f
        left = left.coerceIn(4f, (width - totalW - 4f).coerceAtLeast(4f))
        val top = ((anchor?.top ?: 80f) - totalH - 8f * dens).coerceAtLeast(4f)
        val rect = android.graphics.RectF(left, top, left + totalW, top + totalH)
        canvas.drawRoundRect(rect, 16f, 16f, popupBg)
        canvas.drawRoundRect(rect, 16f, 16f, popupEdge)
        longPressAlts.forEachIndexed { i, c ->
            val x0 = left + pad + i * (cell + gap)
            val r = android.graphics.RectF(x0, top + pad, x0 + cell, top + pad + cell)
            if (i == longPressIndex) canvas.drawRoundRect(r, 12f, 12f, popupChip)
            val paint = if (i == longPressIndex) popupTextOn else popupText
            val y = r.centerY() - (paint.descent() + paint.ascent()) / 2f
            canvas.drawText(c.toString(), r.centerX(), y, paint)
        }
    }

    private fun localX(x: Float) = x - oneHandOffsetX

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val lx = localX(event.x)
        val ly = event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                stopRepeat()
                onBackspaceKey = hitSpecial(geometry.backspaceRect, lx, ly)
                spaceScrub = hitSpecial(geometry.spaceRect, lx, ly)
                backspaceDownX = lx
                spaceDownX = lx
                spaceLastX = lx
                spaceLastY = ly
                spaceMoved = false
                stickyKey = hitGrid.hitKey(lx, ly)
                candidateChar = stickyKey?.char
                candidateHoldStartMs = android.os.SystemClock.uptimeMillis()
                pressed = stickyKey?.char
                if (pressed == null) {
                    when {
                        hitSpecial(geometry.shiftRect, lx, ly) -> pressed = '⇧'
                        onBackspaceKey -> pressed = '⌫'
                        spaceScrub -> pressed = ' '
                        hitSpecial(geometry.enterRect, lx, ly) -> pressed = '\n'
                    }
                }
                glidePoints.clear()
                glideKeys.clear()
                gliding = false
                if (!onBackspaceKey && !spaceScrub && pressed != null &&
                    TaspPreferences.isGlideTypingEnabled(context) &&
                    (mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED)
                ) {
                    gliding = true
                    glidePoints.add(android.graphics.PointF(lx, ly))
                    if (glidePoints.size > 48) {
                        // downsample oldest points for smooth trail without GC spike
                        val slim = ArrayList<android.graphics.PointF>(32)
                        var i = 0
                        while (i < glidePoints.size) {
                            slim.add(glidePoints[i])
                            i += 2
                        }
                        glidePoints.clear()
                        glidePoints.addAll(slim)
                    }
                    pressed?.let { glideKeys.add(it) }
                }
                if (onBackspaceKey) {
                    // Single delete immediately, then accelerate
                    listener?.onBackspace()
                    feedback(HapticFeedbackConstants.KEYBOARD_TAP, AudioManager.FX_KEYPRESS_DELETE)
                    handler.postDelayed(deleteRepeat, 280L)
                    repeating = true
                } else if (pressed != null && !spaceScrub) {
                    cancelLongPressPopup()
                    longPressHandler.postDelayed(longPressRunnable, 380L)
                }
                postInvalidateOnAnimation()
            }
            MotionEvent.ACTION_MOVE -> {
                if (onBackspaceKey && !hitSpecial(geometry.backspaceRect, lx, ly)) {
                    stopRepeat()
                    onBackspaceKey = false
                }
                if (spaceScrub) {
                    val dens = resources.displayMetrics.density
                    val step = 8f * dens
                    val dx = lx - spaceLastX
                    val dy = ly - spaceLastY
                    var moved = false
                    var ddx = 0
                    var ddy = 0
                    if (kotlin.math.abs(dx) >= step) {
                        ddx = if (dx > 0) 1 else -1
                        spaceLastX = lx
                        moved = true
                    }
                    if (kotlin.math.abs(dy) >= step * 1.2f) {
                        ddy = if (dy > 0) 1 else -1
                        spaceLastY = ly
                        moved = true
                    }
                    if (moved) {
                        listener?.onCursorDelta(ddx, ddy)
                        spaceMoved = true
                        feedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    postInvalidateOnAnimation()
                    return true
                }
                if (longPressArmed && longPressAlts.isNotEmpty()) {
                    val dens = resources.displayMetrics.density
                    val cell = 48f * dens
                    val gap = 4f * dens
                    val pad = 8f * dens
                    val totalW = longPressAlts.size * cell + (longPressAlts.size - 1) * gap + pad * 2
                    val anchor = longPressAnchor
                    var left = (anchor?.centerX() ?: (width / 2f)) - totalW / 2f
                    left = left.coerceIn(4f, (width - totalW - 4f).coerceAtLeast(4f))
                    val rel = (lx - left - pad).coerceAtLeast(0f)
                    val idx = (rel / (cell + gap)).toInt().coerceIn(0, longPressAlts.lastIndex)
                    if (idx != longPressIndex) {
                        longPressIndex = idx
                        feedback(HapticFeedbackConstants.CLOCK_TICK)
                        postInvalidateOnAnimation()
                    }
                    return true
                }
                if (gliding) {
                    glidePoints.add(android.graphics.PointF(lx, ly))
                    if (glidePoints.size > 48) {
                        val slim = ArrayList<android.graphics.PointF>(32)
                        var i = 0
                        while (i < glidePoints.size) { slim.add(glidePoints[i]); i += 2 }
                        glidePoints.clear()
                        glidePoints.addAll(slim)
                    }
                    val nextRect = resolveSticky(lx, ly)
                    if (nextRect != null && nextRect.char != stickyKey?.char) {
                        stickyKey = nextRect
                        candidateChar = nextRect.char
                        candidateHoldStartMs = android.os.SystemClock.uptimeMillis()
                    } else if (nextRect != null) {
                        stickyKey = nextRect
                    }
                    val nextKey = nextRect?.char
                    if (nextKey != null && glideKeys.lastOrNull() != nextKey) {
                        glideKeys.add(nextKey)
                    }
                    if (pressed != nextKey) {
                        pressed = nextKey
                        postInvalidateOnAnimation()
                    }
                    return true
                }
                val nextR = resolveSticky(lx, ly)
                if (nextR != null && nextR.char != stickyKey?.char) {
                    stickyKey = nextR
                    candidateChar = nextR.char
                    candidateHoldStartMs = android.os.SystemClock.uptimeMillis()
                } else if (nextR != null) {
                    stickyKey = nextR
                }
                val next = nextR?.char
                if (next != pressed) {
                    if (pressed != next) {
                        pressed = next
                        postInvalidateOnAnimation()
                    }
                }
            }
            MotionEvent.ACTION_UP -> {
                val wasBackspace = onBackspaceKey
                val dx = backspaceDownX - lx
                stopRepeat()
                cancelLongPressPopup()

                if (emojiPanel) {
                    val hit = emojiCells.firstOrNull { it.first.contains(lx, ly - floatingInsetY) }
                    when {
                        hit == null -> { }
                        hit.second == "__BACK__" -> {
                            emojiPanel = false
                            postInvalidateOnAnimation()
                        }
                        hit.second == "__DEL__" -> {
                            listener?.onBackspace()
                            feedback(HapticFeedbackConstants.KEYBOARD_TAP, AudioManager.FX_KEYPRESS_DELETE)
                        }
                        hit.second.startsWith("__CAT_") -> {
                            emojiCategory = hit.second.removePrefix("__CAT_").toIntOrNull() ?: 0
                            postInvalidateOnAnimation()
                        }
                        else -> {
                            listener?.onText(hit.second)
                            try { com.tasp.keyboard.emoji.RecentEmojiStore.record(context, hit.second) } catch (_: Exception) {}
                            feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        }
                    }
                    pressed = null
                    onBackspaceKey = false
                    spaceScrub = false
                    spaceMoved = false
                    gliding = false
                    glidePoints.clear()
                    glideKeys.clear()
                    return true
                }
                if (wasBackspace) {
                    if (dx > 48f && TaspPreferences.isSwipeDeleteEnabled(context)) {
                        feedback(HapticFeedbackConstants.LONG_PRESS)
                        listener?.onDeleteWord()
                    }
                    // single deletes already fired on DOWN / repeat
                } else if (longPressArmed && longPressAlts.isNotEmpty()) {
                    val pick = longPressAlts.getOrNull(longPressIndex) ?: longPressChar
                    if (pick != null) {
                        listener?.onChar(pick)
                        feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    }
                    cancelLongPressPopup()
                    longPressArmed = false
                    longPressAlts = emptyList()
                } else if (spaceScrub && spaceMoved) {
                    // cursor scrub consumed the gesture — no space insert
                } else if (gliding && glideKeys.size >= 2 && glidePoints.size >= 4) {
                    val pts = glidePoints.map { it.x to it.y }
                    val centers = geometry.keyRects.associate { it.char.lowercaseChar() to (it.rect.centerX() to it.rect.centerY()) }
                    val ranked = try {
                        com.tasp.keyboard.gestures.GlideTypingManager.getInstance(context)
                            .decode(glideKeys.toList(), pts, centers)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    val word = ranked.firstOrNull()
                        ?: glideKeys.map { it.lowercaseChar() }.distinct().joinToString("")
                    listener?.onGlideWord(word)
                    feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                } else {
                    handleUp(lx, ly)
                }
                // Brief press linger so the key flash is visible (smoother than instant clear)
                handler.removeCallbacks(pressLinger)
                handler.postDelayed(pressLinger, 48L)
                onBackspaceKey = false
                spaceScrub = false
                spaceMoved = false
                gliding = false
                glidePoints.clear()
                glideKeys.clear()
            }
            MotionEvent.ACTION_CANCEL -> {
                stopRepeat()
                handler.removeCallbacks(pressLinger)
                pressed = null
                stickyKey = null
                candidateChar = null
                candidateHoldStartMs = 0L
                onBackspaceKey = false
                spaceScrub = false
                spaceMoved = false
                postInvalidateOnAnimation()
            }
        }
        return true
    }

    private fun stopRepeat() {
        handler.removeCallbacks(deleteRepeat)
        repeating = false
    }

    /** Slightly expanded hitbox (Apple-style) beyond drawn key bounds. */
    /** Drawn key stays the same; hit target expands into gaps (Gboard/Apple fat-finger). */
    private fun resolveSticky(x: Float, y: Float): KeyRect? {
        val radius = geometry.keyRects.firstOrNull()?.rect?.width()?.times(0.95f) ?: 48f
        val raw = hitGrid.hitKey(x, y)
        val now = android.os.SystemClock.uptimeMillis()
        if (raw != null && raw.char != candidateChar) {
            candidateChar = raw.char
            candidateHoldStartMs = now
        } else if (raw != null && raw.char == candidateChar && candidateHoldStartMs == 0L) {
            candidateHoldStartMs = now
        }
        val hold = if (raw != null && raw.char != stickyKey?.char) now - candidateHoldStartMs else 0L
        val resolved = hitGrid.hitKeySticky(x, y, stickyKey, radius, hold, 32L)
        if (resolved != null && resolved.char == stickyKey?.char) {
            // still sticky — keep candidate timer only if still pointing at other
        }
        return resolved
    }

    private fun hitKey(rect: android.graphics.RectF, x: Float, y: Float): Boolean {
        if (rect.isEmpty) return false
        val padX = (rect.width() * 0.25f).coerceAtLeast(12f)
        val padY = (rect.height() * 0.40f).coerceAtLeast(16f)
        return x >= rect.left - padX && x <= rect.right + padX &&
            y >= rect.top - padY * 0.75f && y <= rect.bottom + padY * 1.35f
    }

    private fun hitSpecial(rect: android.graphics.RectF, x: Float, y: Float): Boolean {
        if (rect.isEmpty) return false
        val padX = (rect.width() * 0.16f).coerceAtLeast(14f)
        val padY = (rect.height() * 0.42f).coerceAtLeast(18f)
        return x >= rect.left - padX && x <= rect.right + padX &&
            y >= rect.top - padY * 0.8f && y <= rect.bottom + padY
    }

    private fun handleUp(x: Float, y: Float) {
        when {
            hitSpecial(geometry.spaceRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP, AudioManager.FX_KEYPRESS_SPACEBAR)
                listener?.onSpace()
            }
            hitSpecial(geometry.enterRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                listener?.onEnter()
            }
            hitSpecial(geometry.shiftRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                val now = System.currentTimeMillis()
                if (now - lastShiftTapMs < 400) {
                    shiftLocked = !shiftLocked
                    mode = if (shiftLocked) KeyboardMode.SHIFTED else KeyboardMode.LETTERS
                } else if (shiftLocked) {
                    shiftLocked = false
                    mode = KeyboardMode.LETTERS
                } else {
                    mode = if (mode == KeyboardMode.SHIFTED) KeyboardMode.LETTERS else KeyboardMode.SHIFTED
                }
                lastShiftTapMs = now
                baseDirty = true
                postInvalidateOnAnimation()
            }
            hitSpecial(geometry.modeRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                mode = KeyboardLayouts.nextMode(mode)
                baseDirty = true
                lastMeasureKey = "" // mode changes letter set
                requestLayout()
                postInvalidateOnAnimation()
            }
            hitSpecial(geometry.emojiRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                emojiPanel = true
                postInvalidateOnAnimation()
            }
            hitSpecial(geometry.commaRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                listener?.onChar(',')
            }
            hitSpecial(geometry.periodRect, x, y) -> {
                feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                listener?.onChar('.')
            }
            else -> {
                // Prefer sticky key (DOWN target) — Apple: commit what you pressed, not drift-UP
                val key = stickyKey ?: hitGrid.hitKey(x, y)
                if (key != null) {
                    feedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    var ch = key.char
                    if (mode == KeyboardMode.SHIFTED || shiftLocked) {
                        if (ch in 'a'..'z') ch = ch.uppercaseChar()
                        else ch = ch.uppercaseChar()
                        if (!shiftLocked && mode == KeyboardMode.SHIFTED) {
                            mode = KeyboardMode.LETTERS
                            baseDirty = true
                            postInvalidateOnAnimation()
                        }
                    }
                    listener?.onChar(ch)
                }
            }
        }
    }

    private fun feedback(haptic: Int, sound: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (TaspPreferences.isHapticsEnabled(context)) {
            val vibrator = context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? android.os.Vibrator
            if (vibrator != null && android.os.Build.VERSION.SDK_INT >= 26) {
                // Short crisp tick — closer to Gboard "key feel"
                val effect = android.os.VibrationEffect.createOneShot(12, 48)
                runCatching { vibrator.vibrate(effect) }
            } else {
                val h = when (haptic) {
                    HapticFeedbackConstants.KEYBOARD_TAP ->
                        if (android.os.Build.VERSION.SDK_INT >= 27)
                            HapticFeedbackConstants.KEYBOARD_PRESS
                        else haptic
                    else -> haptic
                }
                performHapticFeedback(h)
            }
        }
        if (sound != 0 && TaspPreferences.isSoundEnabled(context)) {
            try { audio.playSoundEffect(sound) } catch (_: Exception) {}
        }
    }

    override fun onDetachedFromWindow() {
        stopRepeat()
        handler.removeCallbacks(pressLinger)
        super.onDetachedFromWindow()
    }
}
