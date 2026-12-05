package com.tasp.keyboard.ime.compose

import android.content.Context
import android.content.Intent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.layout.KeyboardLayouts
import com.tasp.keyboard.suggest.PredictionService
import com.tasp.keyboard.gestures.GlideTypingManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import com.tasp.keyboard.layout.KeyboardMode
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.ui.MainActivity

/** Stitch premium WHITE + INDIGO design tokens */
private val Plate = Color(0xFFE9ECF2)
private val KeyRest = Color(0xFFFFFFFF)
private val KeyPressed = Color(0xFFDDE3EE)
private val ModKeyBg = Color(0xFFD5DBE6)
private val Label = Color(0xFF0F172A)
private val Dim = Color(0xFF64748B)
private val Accent = Color(0xFF4F46E5)
private val AccentDeep = Color(0xFF3730A3)
private val ChipBg = Color(0xFFFFFFFF)

private val KeyRadius = 8.dp
private val KeyH = 52.dp
private val NumKeyH = 44.dp
private val Gutter = 2.dp  // visual gap; hit still fills weight cell
private val SidePad = 4.dp

/**
 * Stitch-designed TASP keyboard surface in Jetpack Compose.
 * Matches: suggestion strip, action bar, number row, QWERTY, purple enter.
 */
@Composable
fun TaspComposeKeyboard(
    inputConnection: () -> InputConnection?,
    editorInfo: EditorInfo?,
    onRequestHide: () -> Unit = {}
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val prefsHaptic = remember { TaspPreferences.isHapticsEnabled(context) }
    remember { PredictionService.warmUp(context); true }

    var mode by remember { mutableStateOf(KeyboardMode.LETTERS) }
    var composing by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf(PredictionService.suggestions("")) }
    val showNumberRow = remember { TaspPreferences.isNumberRowEnabled(context) }
    val glideEnabled = remember { TaspPreferences.isGlideTypingEnabled(context) }
    val suggestionsPref = remember { TaspPreferences.isSuggestionsEnabled(context) }
    val glideManager = remember { GlideTypingManager.getInstance(context) }
    var glidePath by remember { mutableStateOf<List<Char>>(emptyList()) }
    var isGliding by remember { mutableStateOf(false) }

    fun haptic() {
        if (prefsHaptic) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun commitChar(c: String) {
        haptic()
        val ic = inputConnection() ?: return
        if (c.length == 1 && c[0].isLetter()) {
            composing += c
            ic.setComposingText(composing, 1)
            suggestions = if (suggestionsPref) PredictionService.suggestions(composing, 3) else emptyList()
            if (mode == KeyboardMode.SHIFTED) mode = KeyboardMode.LETTERS
        } else {
            if (composing.isNotEmpty()) {
                PredictionService.onWordCommitted(composing)
                ic.finishComposingText()
                composing = ""
            }
            ic.commitText(c, 1)
            suggestions = PredictionService.suggestions("")
        }
    }

    fun space() {
        haptic()
        val ic = inputConnection() ?: return
        if (composing.isNotEmpty()) {
            val word = composing
            PredictionService.onWordCommitted(word)
            // finishComposingText() already commits the composing span once.
            // Only append a space — never commitText(word) again (that caused "AdarshAdarsh").
            ic.finishComposingText()
            ic.commitText(" ", 1)
            composing = ""
        } else {
            ic.commitText(" ", 1)
        }
        suggestions = PredictionService.suggestions("")
    }

    fun backspace() {
        haptic()
        val ic = inputConnection() ?: return
        if (composing.isNotEmpty()) {
            composing = composing.dropLast(1)
            if (composing.isEmpty()) ic.finishComposingText()
            else ic.setComposingText(composing, 1)
        } else {
            ic.deleteSurroundingText(1, 0)
        }
    }

    /** Delete one word left of cursor (hold-delete acceleration target). */
    fun deleteWord() {
        haptic()
        val ic = inputConnection() ?: return
        if (composing.isNotEmpty()) {
            composing = ""
            ic.finishComposingText()
            // finish already removed composing; if editor still has the word as committed, fall through
            return
        }
        val before = ic.getTextBeforeCursor(64, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val n = before.length - (i + 1)
        if (n > 0) ic.deleteSurroundingText(n, 0)
    }

    fun enter() {
        haptic()
        val ic = inputConnection() ?: return
        if (composing.isNotEmpty()) {
            PredictionService.onWordCommitted(composing)
            ic.finishComposingText()
            composing = ""
        }
        val action = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
    }

    // Glide only commits after a real multi-key path (3+ distinct keys).
    // Single taps and short presses always type the exact letter — never auto-replace.
    fun finishGlide() {
        val path = glidePath
        isGliding = false
        glidePath = emptyList()
        if (!glideEnabled || path.size < 3) return
        val candidates = glideManager.decode(path)
        if (candidates.isEmpty()) return
        val word = candidates.first()
        val ic = inputConnection() ?: return
        // Clear any composing, commit glide word once
        if (composing.isNotEmpty()) {
            ic.finishComposingText()
            composing = ""
        }
        PredictionService.onWordCommitted(word)
        ic.commitText("$word ", 1)
        suggestions = candidates
        haptic()
    }

    fun onKeyTouchDown(c: Char) {
        if (!glideEnabled || !c.isLetter()) return
        glidePath = listOf(c.lowercaseChar())
        isGliding = false // only becomes true after move to another key
    }

    fun onKeyTouchMove(c: Char) {
        if (!glideEnabled || !c.isLetter()) return
        val lc = c.lowercaseChar()
        if (glidePath.isEmpty()) {
            glidePath = listOf(lc)
            return
        }
        if (glidePath.lastOrNull() != lc) {
            glidePath = glidePath + lc
            if (glidePath.size >= 2) isGliding = true
        }
    }

    fun pickSuggestion(word: String) {
        haptic()
        val ic = inputConnection() ?: return
        // commitText replaces the active composing region in one step
        PredictionService.onWordCommitted(word)
        ic.commitText("$word ", 1)
        composing = ""
        suggestions = PredictionService.suggestions("")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Plate)
            .padding(bottom = 10.dp)
    ) {
        // 1) Suggestion strip
        SuggestionStrip(
            words = suggestions,
            onPick = { pickSuggestion(it) }
        )

        // 2) Action bar
        ActionBar(
            onClipboard = {
                haptic()
                val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val text = clip?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (!text.isNullOrBlank()) {
                    inputConnection()?.commitText(text, 1)
                }
            },
            onSettings = {
                context.startActivity(
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        )

        // 3–5) Keys
        val rows = KeyboardLayouts.rowsFor(mode, showNumberRow = showNumberRow)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SidePad),
            verticalArrangement = Arrangement.spacedBy(Gutter)
        ) {
            val letterStart = if (showNumberRow) 1 else 0
            rows.forEachIndexed { index, row ->
                val isNumRow = showNumberRow && index == 0 &&
                    (mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED)
                val isLastLetter = (mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED) &&
                    index == rows.lastIndex
                val isARow = (mode == KeyboardMode.LETTERS || mode == KeyboardMode.SHIFTED) &&
                    index == letterStart + 1
                when {
                    isLastLetter -> {
                        // Stitch: Shift | z x c v b n m | Backspace
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Gutter)
                        ) {
                            KeyCap(
                                label = if (mode == KeyboardMode.SHIFTED) "⇧" else "⇧",
                                mod = Modifier.weight(1.35f),
                                height = KeyH,
                                background = if (mode == KeyboardMode.SHIFTED) KeyPressed else ModKeyBg,
                                onClick = {
                                    haptic()
                                    mode = when (mode) {
                                        KeyboardMode.LETTERS -> KeyboardMode.SHIFTED
                                        KeyboardMode.SHIFTED -> KeyboardMode.LETTERS
                                        else -> mode
                                    }
                                }
                            )
                            row.forEach { c ->
                                KeyCap(
                                    label = c.toString(),
                                    mod = Modifier.weight(1f),
                                    height = KeyH,
                                    onPressStart = { onKeyTouchDown(c); onKeyTouchMove(c) },
                                    onClick = {
                                        if (isGliding && glidePath.size >= 3) finishGlide()
                                        else {
                                            isGliding = false
                                            glidePath = emptyList()
                                            commitChar(c.toString())
                                        }
                                    }
                                )
                            }
                            KeyCap(
                                label = "⌫",
                                mod = Modifier.weight(1.35f),
                                height = KeyH,
                                background = ModKeyBg,
                                repeatOnLongPress = true,
                                onLongPress = { deleteWord() },
                                onClick = { backspace() }
                            )
                        }
                    }
                    else -> {
                        val sideWeight = if (isARow) 0.4f else 0f
                        KeyRow(
                            chars = row.toList(),
                            keyHeight = if (isNumRow) NumKeyH else KeyH,
                            sideWeight = sideWeight,
                            onKey = { commitChar(it.toString()) },
                            onKeyDown = { ch -> onKeyTouchDown(ch); onKeyTouchMove(ch) },
                            onGlideEnd = { finishGlide() },
                            isGlideActive = isGliding && glidePath.size >= 3
                        )
                    }
                }
            }

            // Bottom functional row
            BottomRow(
                mode = mode,
                onMode = {
                    haptic()
                    mode = KeyboardLayouts.nextMode(mode)
                },
                onEmoji = { commitChar("☺") },
                onSpace = { space() },
                onPeriod = { commitChar(".") },
                onEnter = { enter() }
            )
        }
    }
}

@Composable
private fun SuggestionStrip(words: List<String>, onPick: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        words.take(3).forEachIndexed { i, w ->
            val primary = i == 1 || words.size == 1
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (primary) Modifier
                            .shadow(3.dp, RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .border(1.dp, Accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                        else Modifier
                    )
                    .clickable { onPick(w) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (primary) "★ $w" else w,
                    color = if (primary) Accent else Dim,
                    fontSize = 15.sp,
                    fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
private fun ActionBar(onClipboard: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ActionIcon(Icons.Outlined.ContentPaste, onClipboard)
        ActionIcon(Icons.Outlined.Translate, {})
        ActionIcon(Icons.Outlined.Mic, {})
        ActionIcon(Icons.Outlined.Palette, {})
        ActionIcon(Icons.Outlined.Settings, onSettings)
        Box(modifier = Modifier.weight(1f)) { }
        Text(
            text = "TASP V2.4",
            color = Dim,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(ModKeyBg)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ActionIcon(icon: ImageVector, onClick: () -> Unit) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Dim,
        modifier = Modifier
            .size(22.dp)
            .clickable(onClick = onClick)
    )
}

@Composable
private fun KeyRow(
    chars: List<Char>,
    keyHeight: Dp,
    sideWeight: Float,
    onKey: (Char) -> Unit,
    onKeyDown: ((Char) -> Unit)? = null,
    onGlideEnd: (() -> Unit)? = null,
    isGlideActive: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Gutter),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (sideWeight > 0f) Box(modifier = Modifier.weight(sideWeight)) { }
        chars.forEach { c ->
            val isEdge = c.equals('a', true) || c.equals('l', true)
            KeyCap(
                label = c.toString(),
                mod = Modifier.weight(1f),
                height = keyHeight,
                edgeExpand = if (isEdge) 6.dp else 0.dp,
                onPressStart = { onKeyDown?.invoke(c) },
                onClick = {
                    if (isGlideActive) onGlideEnd?.invoke()
                    else onKey(c)
                }
            )
        }
        if (sideWeight > 0f) Box(modifier = Modifier.weight(sideWeight)) { }
    }
}

@Composable
private fun BottomRow(
    mode: KeyboardMode,
    onMode: () -> Unit,
    onEmoji: () -> Unit,
    onSpace: () -> Unit,
    onPeriod: () -> Unit,
    onEnter: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Gutter)
    ) {
        KeyCap(
            label = KeyboardLayouts.modeKeyLabel(mode),
            mod = Modifier.weight(1.15f),
            height = KeyH,
            background = ModKeyBg,
            textSize = 13.sp,
            onClick = onMode
        )
        KeyCap(
            label = "☺",
            mod = Modifier.weight(1f),
            height = KeyH,
            background = ModKeyBg,
            onClick = onEmoji
        )
        KeyCap(
            label = "EN · US",
            mod = Modifier.weight(3.6f),
            height = KeyH,
            textColor = Dim,
            textSize = 12.sp,
            onClick = onSpace
        )
        KeyCap(
            label = ".",
            mod = Modifier.weight(0.9f),
            height = KeyH,
            background = ModKeyBg,
            onClick = onPeriod
        )
        // Stitch purple enter
        KeyCap(
            label = "→",
            mod = Modifier.weight(1.25f),
            height = KeyH,
            background = Accent,
            textColor = Color.White,
            textSize = 20.sp,
            elevatedAccent = true,
            onClick = onEnter
        )
    }
}

@Composable
private fun KeyCap(
    label: String,
    mod: Modifier = Modifier,
    height: Dp = KeyH,
    background: Color = KeyRest,
    textColor: Color = Label,
    textSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    elevatedAccent: Boolean = false,
    repeatOnLongPress: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    onPressStart: (() -> Unit)? = null,
    /** Apple-style: expand hit beyond visual. Edge keys (A/L) use larger expand. */
    edgeExpand: Dp = 0.dp,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg = if (pressed && !elevatedAccent) KeyPressed else background

    // Apple / Gboard hit model:
    // - Outer Box = full weighted cell + optional edge expansion (invisible hit)
    // - Inner face = slightly inset visual key (what the user sees)
    // - Gaps between keys still belong to nearest cell via weight layout
    Box(
        modifier = mod
            .height(if (height < 48.dp) 48.dp else height)
            // Expand hit area outward for edge keys (A, L) like iOS keyboard
            .padding(
                start = if (edgeExpand > 0.dp) -edgeExpand else 0.dp,
                end = if (edgeExpand > 0.dp) -edgeExpand else 0.dp
            )
            .pointerInput(repeatOnLongPress, onClick, onLongPress) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        onPressStart?.invoke()
                        val up = withTimeoutOrNull(400) { waitForUpOrCancellation() }
                        if (up != null) {
                            onClick()
                        } else if (repeatOnLongPress) {
                            var ticks = 0
                            var delayMs = 70L
                            while (true) {
                                onClick()
                                ticks++
                                if (ticks == 15) delayMs = 40L
                                if (ticks >= 28 && ticks % 4 == 0) onLongPress?.invoke()
                                val released = withTimeoutOrNull(delayMs) { waitForUpOrCancellation() }
                                if (released != null) break
                            }
                        } else {
                            onLongPress?.invoke()
                            waitForUpOrCancellation()
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Visual face: inset so hit > drawn key (Apple pattern)
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(horizontal = 2.dp, vertical = 2.dp)
                .then(
                    if (elevatedAccent)
                        Modifier.shadow(4.dp, RoundedCornerShape(KeyRadius), ambientColor = AccentDeep, spotColor = AccentDeep)
                    else Modifier
                )
                .clip(RoundedCornerShape(KeyRadius))
                .background(bg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = textSize,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
