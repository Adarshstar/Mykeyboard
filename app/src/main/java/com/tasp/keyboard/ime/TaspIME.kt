package com.tasp.keyboard.ime

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.tasp.keyboard.ime.compose.TaspComposeKeyboard
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.suggest.PredictionService
import com.tasp.keyboard.ui.MainActivity

/**
 * TASP IME — prefers Compose keyboard (Stitch design); falls back to Canvas KeyboardView
 * if Compose composition fails so the keyboard always appears.
 */
class TaspIME : InputMethodService(), KeyboardView.Listener {

    private var keyboardView: KeyboardView? = null
    private var cachedInputView: View? = null
    private var suggestions: SuggestionStripView? = null
    private val prefsListener =
        android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            keyboardView?.applyPrefs()
            updateSuggestions()
        }
    private var prefsRegistered = false
    private val dictReadyChecker = object : Runnable {
        override fun run() {
            if (com.tasp.keyboard.suggest.PredictionService.isReady()) {
                updateSuggestions()
            } else {
                suggestHandler.postDelayed(this, 400L)
            }
        }
    }
    private var composeView: ComposeView? = null
    private var useCompose = false // Canvas is reliable; Compose optional
    private val composing = StringBuilder()
    private var lastSpaceMs = 0L
    /** After glide, next backspace deletes the whole word (Apple QuickPath parity). */
    private var lastInputWasGlide = false
    private val undoStack = ArrayDeque<String>()
    private var speechHelper: com.tasp.keyboard.voice.ImeSpeechHelper? = null
    private var actionBarRef: ActionBarView? = null
    /** Cycles through vault items on repeated ⚡ taps. */
    private var vaultPasteIndex = 0
    private val suggestHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var pendingSuggestPrefix: String? = null
    private val suggestRunnable = Runnable {
        val prefix = pendingSuggestPrefix ?: return@Runnable
        val before = runCatching {
            currentInputConnection?.getTextBeforeCursor(120, 0)?.toString().orEmpty()
        }.getOrDefault("")
        val words = com.tasp.keyboard.suggest.PredictionService.suggestions(prefix, 3, before, applicationContext)
        suggestions?.setWords(words)
    }
    private var editorInfo: EditorInfo? = null

    private val lifecycleOwner = object : LifecycleOwner {
        private val registry = LifecycleRegistry(this)
        override val lifecycle: Lifecycle get() = registry
        fun handle(event: Lifecycle.Event) = registry.handleLifecycleEvent(event)
    }

    private val savedStateOwner = object : SavedStateRegistryOwner {
        private val controller = SavedStateRegistryController.create(this)
        init { controller.performRestore(null) }
        override val lifecycle: Lifecycle get() = lifecycleOwner.lifecycle
        override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry
    }

    override fun onCreate() {
        // Background dictionary warm so first keystroke is not cold
        runCatching {
            Thread {
                try { PredictionService.warmUp(applicationContext) } catch (_: Exception) {}
            }.apply { name = "tasp-dict-warm"; isDaemon = true; priority = Thread.NORM_PRIORITY - 1 }.start()
        }

        super.onCreate()
        lifecycleOwner.handle(Lifecycle.Event.ON_CREATE)
        // Dictionary/MicroLm warmed by TaspApplication on a background thread
    }

    override fun onCreateInputView(): View {
        // Reuse the same view hierarchy — recreating ActionBar+Strip+Keyboard every show is multi-frame lag
        cachedInputView?.let { return it }

        lifecycleOwner.handle(Lifecycle.Event.ON_START)
        lifecycleOwner.handle(Lifecycle.Event.ON_RESUME)

        try {
            window?.window?.decorView?.let { decor ->
                decor.setViewTreeLifecycleOwner(lifecycleOwner)
                decor.setViewTreeSavedStateRegistryOwner(savedStateOwner)
            }
        } catch (_: Exception) { }

        val view = if (useCompose) {
            try {
                createComposeInputView()
            } catch (_: Throwable) {
                useCompose = false
                createLegacyInputView()
            }
        } else {
            createLegacyInputView()
        }
        cachedInputView = view
        return view
    }

    private fun createComposeInputView(): View {
        val density = resources.displayMetrics.density
        val minH = (280 * density).toInt()
        val view = ComposeView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            minimumHeight = minH
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(savedStateOwner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                TaspComposeKeyboard(
                    inputConnection = { currentInputConnection },
                    editorInfo = editorInfo,
                    onRequestHide = { requestHideSelf(0) }
                )
            }
        }
        composeView = view
        return view
    }

    private fun createLegacyInputView(): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFE4E7ED.toInt())
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
                val bar = ActionBarView(this).apply {
            oneHandActive = TaspPreferences.isOneHandedEnabled(applicationContext)
            onVaultPaste = {
                val store = com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(applicationContext)
                val ranked = buildList {
                    addAll(store.pinned())
                    addAll(store.fromPeers().filter { e -> none { it.text == e.text } })
                    addAll(store.all().filter { e -> none { it.text == e.text } })
                }
                if (ranked.isEmpty()) {
                    android.widget.Toast.makeText(this@TaspIME, "Vault empty", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    val entry = ranked[vaultPasteIndex % ranked.size]
                    vaultPasteIndex = (vaultPasteIndex + 1) % ranked.size
                    var text = entry.text
                    com.tasp.keyboard.otp.OtpDetector.extractFromText(text)?.let { text = it }
                    pushUndoSnapshot()
                    currentInputConnection?.commitText(text, 1)
                    composing.clear()
                    updateSuggestions()
                }
            }
            onClipboard = {
                val clip = getSystemService(CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val text = clip?.primaryClip?.getItemAt(0)?.coerceToText(this@TaspIME)?.toString()
                if (!text.isNullOrBlank()) {
                    // Hero: also land system clipboard into vault
                    runCatching {
                        com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(applicationContext).add(text)
                    }
                    pushUndoSnapshot()
                    currentInputConnection?.commitText(text, 1)
                    composing.clear()
                    updateSuggestions()
                } else {
                    android.widget.Toast.makeText(this@TaspIME, "Clipboard empty", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            onUndo = { performUndo() }
            onMic = { toggleVoice() }
            onOneHand = {
                // Tap: cycle one-hand. If already one-hand, next tap enables floating compact.
                val floating = TaspPreferences.isFloatingEnabled(applicationContext)
                if (floating) {
                    TaspPreferences.setFloatingEnabled(applicationContext, false)
                    android.widget.Toast.makeText(this@TaspIME, "Full keyboard", android.widget.Toast.LENGTH_SHORT).show()
                } else if (TaspPreferences.isOneHandedEnabled(applicationContext)) {
                    TaspPreferences.setOneHandedEnabled(applicationContext, false)
                    TaspPreferences.setFloatingEnabled(applicationContext, true)
                    android.widget.Toast.makeText(this@TaspIME, "Floating keyboard", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    TaspPreferences.cycleOneHanded(applicationContext)
                }
                oneHandActive = TaspPreferences.isOneHandedEnabled(applicationContext) ||
                    TaspPreferences.isFloatingEnabled(applicationContext)
                keyboardView?.applyPrefs()
                keyboardView?.requestLayout()
                keyboardView?.postInvalidateOnAnimation()
            }
            onSettings = {
                val i = android.content.Intent(this@TaspIME, com.tasp.keyboard.ui.MainActivity::class.java)
                i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(i)
            }
        }
        actionBarRef = bar
        col.addView(bar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val strip = SuggestionStripView(this).apply {
            onPick = { word ->
                pushUndoSnapshot()
                val otp = com.tasp.keyboard.otp.OtpDetector.extractFromText(word)
                val insert = if (otp != null && (
                        com.tasp.keyboard.theme.TaspPreferences.isOtpAutofillEnabled(applicationContext) ||
                            com.tasp.keyboard.otp.OtpDetector.looksLikeOtp(word)
                        )
                ) {
                    com.tasp.keyboard.otp.OtpDetector.clear()
                    otp
                } else {
                    word
                }
                val suffix = if (otp != null) "" else " "
                // commitText replaces active composing text — never finishComposing first
                currentInputConnection?.commitText(insert + suffix, 1)
                composing.clear()
                if (otp == null && insert.any { it.isLetter() }) {
                    PredictionService.onWordCommitted(insert.trim(), applicationContext)
                }
                updateSuggestions()
            }
            onLongPin = { text ->
                val store = com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(applicationContext)
                store.pin(text)
                store.persistNow()
                android.widget.Toast.makeText(this@TaspIME, "Pinned in Sync Clipboard", android.widget.Toast.LENGTH_SHORT).show()
                updateSuggestions()
            }
        }
        suggestions = strip
        col.addView(strip, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        val keys = KeyboardView(this).apply { listener = this@TaspIME }
        keyboardView = keys
        col.addView(keys, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        return col
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        editorInfo = info
        if (!prefsRegistered) {
            runCatching {
                com.tasp.keyboard.theme.TaspPreferences.registerChangeListener(applicationContext, prefsListener)
                prefsRegistered = true
            }
        }
        // Do NOT applyPrefs() every show — that clears measure cache and rebuilds geometry (lag).
        // Prefs listener already calls applyPrefs when settings change.
        composing.clear()
        keyboardView?.postInvalidateOnAnimation()
        suggestions?.setStatus(
            if (com.tasp.keyboard.suggest.PredictionService.isReady()) "Suggestions"
            else "Dictionary loading…"
        )
        suggestHandler.removeCallbacks(dictReadyChecker)
        // After first frame only
        suggestHandler.post {
            updateSuggestions()
            if (!com.tasp.keyboard.suggest.PredictionService.isReady()) {
                suggestHandler.postDelayed(dictReadyChecker, 400L)
            }
        }
        composeView?.let { cv ->
            cv.setContent {
                TaspComposeKeyboard(
                    inputConnection = { currentInputConnection },
                    editorInfo = editorInfo,
                    onRequestHide = { requestHideSelf(0) }
                )
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        // Never block keyboard hide on disk IO
        val app = applicationContext
        Thread({ com.tasp.keyboard.ai.MicroLm.persistNow(app) }, "microlm-flush").apply {
            isDaemon = true; priority = Thread.MIN_PRIORITY; start()
        }
        super.onFinishInputView(finishingInput)
    }

    override fun onDestroy() {
        speechHelper?.destroy()
        speechHelper = null
        try {
            lifecycleOwner.handle(Lifecycle.Event.ON_PAUSE)
            lifecycleOwner.handle(Lifecycle.Event.ON_STOP)
            lifecycleOwner.handle(Lifecycle.Event.ON_DESTROY)
        } catch (_: Exception) { }
        runCatching {
            if (prefsRegistered) {
                com.tasp.keyboard.theme.TaspPreferences.unregisterChangeListener(applicationContext, prefsListener)
                prefsRegistered = false
            }
        }
        super.onDestroy()
    }

    // —— Legacy KeyboardView.Listener ——
    override fun onText(text: String) {
        if (text.isEmpty()) return
        pushUndoSnapshot()
        currentInputConnection?.commitText(text, 1)
        composing.clear()
    }

    override fun onChar(c: Char) {
        lastInputWasGlide = false
        val ic = currentInputConnection
        if (c.isLetter()) {
            composing.append(c)
            ic?.setComposingText(composing, 1)
            updateSuggestions()
        } else {
            pushUndoSnapshot()
            flushComposing()
            ic?.commitText(c.toString(), 1)
        }
    }

    override fun onBackspace() {
        if (composing.isNotEmpty()) {
            lastInputWasGlide = false
            composing.deleteCharAt(composing.length - 1)
            if (composing.isEmpty()) currentInputConnection?.finishComposingText()
            else currentInputConnection?.setComposingText(composing, 1)
            updateSuggestions()
        } else if (lastInputWasGlide) {
            lastInputWasGlide = false
            onDeleteWord()
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
    }

    override fun onSpace() {
        if (composing.isEmpty()) {
            val now = android.os.SystemClock.uptimeMillis()
            if (TaspPreferences.isDoubleSpacePeriodEnabled(applicationContext) && now - lastSpaceMs < 450) {
                currentInputConnection?.deleteSurroundingText(1, 0)
                currentInputConnection?.commitText(". ", 1)
                lastSpaceMs = 0L
                return
            }
            lastSpaceMs = now
            currentInputConnection?.commitText(" ", 1)
            return
        }
        lastSpaceMs = 0L
        var word = composing.toString()
        // Text expansion
        val expanded = try {
            val store = com.tasp.keyboard.expansion.TextExpansionStore.load(applicationContext)
            store.expansionFor(word)
        } catch (_: Exception) { null } ?: try {
            com.tasp.keyboard.shortcuts.TextExpansionManager.getInstance(applicationContext).expand(word)
        } catch (_: Exception) { null }
        if (!expanded.isNullOrBlank()) {
            // commitText replaces the composing span — never finish+delete+commit (duplicates on OEMs)
            currentInputConnection?.commitText("$expanded ", 1)
            composing.clear()
            PredictionService.onWordCommitted(expanded, applicationContext)
            updateSuggestions()
            return
        }
        // Autocorrect if enabled and dictionary ready
        if (TaspPreferences.isSuggestionsEnabled(applicationContext) &&
            com.tasp.keyboard.suggest.PredictionService.isReady()
        ) {
            runCatching {
                val top = PredictionService.suggestions(word, 1, "", applicationContext).firstOrNull()
                if (!top.isNullOrBlank() && !top.equals(word, ignoreCase = true)) {
                    val isCompletion = top.startsWith(word, ignoreCase = true) && top.length > word.length
                    val isMildFix = TaspPreferences.isAutocorrectEnabled(applicationContext) &&
                        top.length >= 2 && kotlin.math.abs(top.length - word.length) <= 2
                    if (isCompletion || isMildFix) {
                        word = top
                    }
                }
            }
        }
        PredictionService.onWordCommitted(word, applicationContext)
        // Single commit of word+space replaces composing region (fixes AdarshAdarsh-style dupes)
        currentInputConnection?.commitText("$word ", 1)
        composing.clear()
        updateSuggestions()
    }

    override fun onCursorDelta(deltaX: Int, deltaY: Int) {
        val ic = currentInputConnection ?: return
        flushComposing()
        fun tap(key: Int, times: Int) {
            val n = times.coerceAtMost(8)
            repeat(n) {
                ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, key))
                ic.sendKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, key))
            }
        }
        when {
            deltaX < 0 -> tap(android.view.KeyEvent.KEYCODE_DPAD_LEFT, -deltaX)
            deltaX > 0 -> tap(android.view.KeyEvent.KEYCODE_DPAD_RIGHT, deltaX)
        }
        when {
            deltaY < 0 -> tap(android.view.KeyEvent.KEYCODE_DPAD_UP, -deltaY)
            deltaY > 0 -> tap(android.view.KeyEvent.KEYCODE_DPAD_DOWN, deltaY)
        }
    }



    override fun onDeleteWord() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(48, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        while (i >= 0 && before[i].isWhitespace()) i--
        while (i >= 0 && !before[i].isWhitespace()) i--
        val n = before.length - (i + 1)
        if (n > 0) ic.deleteSurroundingText(n, 0)
    }

    override fun onEnter() {
        flushComposing()
        currentInputConnection?.sendKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_ENTER)
        )
        currentInputConnection?.sendKeyEvent(
            android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_ENTER)
        )
    }



    private fun toggleVoice() {
        val helper = speechHelper ?: com.tasp.keyboard.voice.ImeSpeechHelper(
            applicationContext,
            onPartial = { },
            onFinal = { spoken -> applyVoiceGrammar(spoken) },
            onError = { msg ->
                android.widget.Toast.makeText(this@TaspIME, msg, android.widget.Toast.LENGTH_SHORT).show()
            },
            onListeningChanged = { listening ->
                actionBarRef?.micActive = listening
            }
        ).also { speechHelper = it }
        if (actionBarRef?.micActive == true) helper.stop() else helper.start()
    }

    private fun applyVoiceGrammar(spoken: String) {
        val result = com.tasp.keyboard.voice.VoiceGrammarEngine.parse(spoken)
        val ic = currentInputConnection
        when (result) {
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.InsertText -> {
                if (result.text.isEmpty()) return
                pushUndoSnapshot()
                flushComposing()
                ic?.commitText(result.text, 1)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.InsertEmoji -> {
                pushUndoSnapshot()
                flushComposing()
                ic?.commitText(com.tasp.keyboard.voice.VoiceGrammarEngine.emojiFor(result.name), 1)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.DeleteLastWord -> {
                pushUndoSnapshot()
                onDeleteWord()
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.DeleteLastSentence -> {
                pushUndoSnapshot()
                deleteLastSentence()
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.ClearAll -> {
                pushUndoSnapshot()
                val before = ic?.getTextBeforeCursor(10_000, 0)?.length ?: 0
                val after = ic?.getTextAfterCursor(10_000, 0)?.length ?: 0
                if (before + after > 0) ic?.deleteSurroundingText(before, after)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.StopListening -> {
                speechHelper?.stop()
                actionBarRef?.micActive = false
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.Send -> {
                onEnter()
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.NextField -> {
                ic?.performEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_NEXT)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.DeleteWord -> {
                pushUndoSnapshot()
                replaceInField(result.word, "")
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.ReplaceWord -> {
                pushUndoSnapshot()
                replaceInField(result.from, result.to)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.CapitalizeWord -> {
                pushUndoSnapshot()
                val cap = result.word.replaceFirstChar { it.titlecase() }
                replaceInField(result.word, cap)
            }
            is com.tasp.keyboard.voice.VoiceGrammarEngine.Result.LowercaseWord -> {
                pushUndoSnapshot()
                replaceInField(result.word, result.word.lowercase())
            }
        }
    }

    private fun deleteLastSentence() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(2_000, 0)?.toString() ?: return
        if (before.isEmpty()) return
        var i = before.length - 1
        // skip trailing whitespace
        while (i >= 0 && before[i].isWhitespace()) i--
        // walk back to previous . ! ? or start
        while (i >= 0 && before[i] !in ".!?") i--
        val start = i + 1
        val n = before.length - start
        if (n > 0) ic.deleteSurroundingText(n, 0)
    }

    private fun replaceInField(from: String, to: String) {
        val ic = currentInputConnection ?: return
        if (from.isBlank()) return
        val before = ic.getTextBeforeCursor(5_000, 0)?.toString() ?: ""
        val after = ic.getTextAfterCursor(5_000, 0)?.toString() ?: ""
        val full = before + after
        val idx = full.lowercase().lastIndexOf(from.lowercase())
        if (idx < 0) {
            // not found — insert "to" as fallback for change commands
            if (to.isNotEmpty()) ic.commitText("$to ", 1)
            return
        }
        // Move selection to the match and replace
        val end = idx + from.length
        // cursor is at before.length; adjust
        val cursor = before.length
        // delete from end of field back is hard without setSelection on all editors
        // Strategy: if match is entirely before cursor, deleteSurroundingText from cursor
        if (end <= cursor) {
            val deleteCount = cursor - idx
            ic.deleteSurroundingText(deleteCount, 0)
            // we deleted from idx to cursor; re-insert prefix after match + replacement
            val tail = before.substring(end, cursor)
            ic.commitText(to + tail, 1)
        } else {
            ic.commitText(to, 1)
        }
    }

    private fun pushUndoSnapshot() {
        val ic = currentInputConnection ?: return
        val before = ic.getTextBeforeCursor(256, 0)?.toString() ?: return
        if (before.isEmpty()) return
        undoStack.addLast(before)
        while (undoStack.size > 20) undoStack.removeFirst()
    }

    private fun performUndo() {
        val ic = currentInputConnection ?: return
        if (undoStack.isEmpty()) {
            // fallback: delete last word
            onDeleteWord()
            return
        }
        val prev = undoStack.removeLast()
        val now = ic.getTextBeforeCursor(256, 0)?.toString() ?: ""
        if (now.startsWith(prev)) {
            ic.deleteSurroundingText(now.length - prev.length, 0)
        } else if (now.length > prev.length) {
            ic.deleteSurroundingText(now.length - prev.length, 0)
        } else {
            onDeleteWord()
        }
    }

    private fun flushComposing() {
        if (composing.isEmpty()) return
        currentInputConnection?.finishComposingText()
        composing.clear()
        suggestions?.setWords(emptyList())
    }

    private fun updateSuggestions() {
        if (!TaspPreferences.isSuggestionsEnabled(applicationContext)) {
            suggestions?.setWords(emptyList())
            keyboardView?.clearNextLetterWeights()
            return
        }
        val prefix = composing.toString()
        // Apple dynamic targets: attract next likely letters while composing
        if (prefix.isNotEmpty()) {
            val before = runCatching {
                currentInputConnection?.getTextBeforeCursor(48, 0)?.toString().orEmpty()
            }.getOrDefault("")
            val prev = before.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.dropLast(1).lastOrNull()
            val weights = com.tasp.keyboard.suggest.PredictionService.nextLetterWeights(prefix, prev)
            keyboardView?.setNextLetterWeights(weights)
        } else {
            keyboardView?.clearNextLetterWeights()
        }
        if (prefix.isEmpty()) {
            suggestHandler.removeCallbacks(suggestRunnable)
            val dictReady = com.tasp.keyboard.suggest.PredictionService.isReady()
            suggestions?.setStatus(
                if (dictReady) "Suggestions · OTP · clipboard replies"
                else "Dictionary loading… · Micro-LM still works"
            )
            val clips = try {
                val liveOtp = com.tasp.keyboard.otp.OtpDetector.currentCode()
                val all = com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(applicationContext).all()
                val ranked = all.sortedByDescending { e ->
                    when (e.kind) {
                        com.tasp.keyboard.clipboard.ClipKind.OTP -> 5
                        com.tasp.keyboard.clipboard.ClipKind.URL -> 3
                        com.tasp.keyboard.clipboard.ClipKind.PHONE -> 3
                        com.tasp.keyboard.clipboard.ClipKind.EMAIL -> 2
                        else -> 1
                    } + (if (e.pinned) 2 else 0) + (if (e.fromPeer) 1 else 0)
                }.map { it.text }.toMutableList()
                if (!liveOtp.isNullOrBlank() && ranked.none {
                        com.tasp.keyboard.otp.OtpDetector.extractFromText(it) == liveOtp
                    }) {
                    ranked.add(0, liveOtp)
                }
                ranked.take(3)
            } catch (_: Exception) { emptyList() }

            val beforeField = runCatching {
                currentInputConnection?.getTextBeforeCursor(120, 0)?.toString().orEmpty()
            }.getOrDefault("")
            // Clipboard-aware: if field empty, treat latest non-OTP vault text as reply context
            val clipContext = try {
                com.tasp.keyboard.clipboard.ClipboardHistoryStore.load(applicationContext)
                    .all()
                    .firstOrNull { e ->
                        e.kind == com.tasp.keyboard.clipboard.ClipKind.TEXT ||
                            e.kind == com.tasp.keyboard.clipboard.ClipKind.EMAIL
                    }?.text.orEmpty()
            } catch (_: Exception) { "" }
            val before = when {
                beforeField.isNotBlank() -> beforeField
                clipContext.length in 4..200 -> clipContext
                else -> ""
            }

            val aiOn = runCatching {
                com.tasp.keyboard.theme.TaspPreferences.isLocalAiEnabled(applicationContext)
            }.getOrDefault(true)

            if (clips.isNotEmpty() && !aiOn) {
                suggestions?.setVaultClips(clips)
            } else if (clips.isNotEmpty() && before.isNotBlank() && aiOn) {
                // Mix: one AI reply + top vault chips (hero clipboard + local AI)
                val replies = com.tasp.keyboard.suggest.PredictionService.suggestions(
                    "", 2, before, applicationContext
                )
                val mixed = (replies + clips).distinct().take(3)
                // Prefer word chips so replies are tappable as insert (not vault pin mode)
                suggestions?.setWords(mixed)
            } else if (clips.isNotEmpty()) {
                suggestions?.setVaultClips(clips)
            } else {
                suggestions?.setWords(
                    com.tasp.keyboard.suggest.PredictionService.suggestions(
                        "", 3, before, applicationContext
                    )
                )
            }
            return
        }
        pendingSuggestPrefix = prefix
        suggestHandler.removeCallbacks(suggestRunnable)
        suggestHandler.postDelayed(suggestRunnable, 16L)
    }

    override fun onGlideWord(word: String) {
        if (word.isBlank()) return
        lastInputWasGlide = true
        val space = if (TaspPreferences.isGlideAutoSpaceEnabled(applicationContext)) " " else ""
        currentInputConnection?.commitText(word + space, 1)
        composing.clear()
        PredictionService.onWordCommitted(word, applicationContext)
        updateSuggestions()
    }
}


