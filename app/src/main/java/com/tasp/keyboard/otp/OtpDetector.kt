package com.tasp.keyboard.otp

/**
 * Extracts short verification codes from SMS or clipboard text.
 * Codes stay valid for [VALID_WINDOW_MS] after detection.
 */
object OtpDetector {

    private const val VALID_WINDOW_MS = 5 * 60 * 1000L

    @Volatile private var code: String? = null
    @Volatile private var detectedAtMillis: Long = 0L

    fun onSmsReceived(body: String) {
        val extracted = extractFromText(body) ?: return
        code = extracted
        detectedAtMillis = System.currentTimeMillis()
    }

    /** Remember a code seen in the vault / system clipboard. */
    fun rememberFromClipboard(text: String) {
        val extracted = extractFromText(text) ?: return
        code = extracted
        detectedAtMillis = System.currentTimeMillis()
    }

    fun currentCode(): String? {
        val c = code ?: return null
        if (System.currentTimeMillis() - detectedAtMillis > VALID_WINDOW_MS) return null
        return c
    }

    fun clear() {
        code = null
        detectedAtMillis = 0L
    }

    /** Public extractor for one-tap insert from the suggestion strip. */
    fun extractFromText(body: String): String? {
        if (body.isBlank()) return null
        val trimmed = body.trim()
        // Pure numeric code
        if (trimmed.length in 4..8 && trimmed.all { it.isDigit() }) return trimmed
        Regex("(?i)(code|otp|pin|verification|verify|passcode)\\D{0,12}(\\d{4,8})\\b")
            .find(body)?.groupValues?.getOrNull(2)?.let { return it }
        Regex("(?i)\\b(\\d{4,8})\\b\\D{0,20}(code|otp|pin|verification|verify|passcode)")
            .find(body)?.groupValues?.getOrNull(1)?.let { return it }
        Regex("(?i)\\bis:?\\s+(\\d{4,8})\\b")
            .find(body)?.groupValues?.getOrNull(1)?.let { return it }
        // Clipboard often is "Your code is 482913" without keyword adjacent
        if (body.length <= 80) {
            Regex("\\b(\\d{6,8})\\b").find(body)?.groupValues?.getOrNull(1)?.let { return it }
        }
        return null
    }

    fun looksLikeOtp(text: String): Boolean = extractFromText(text) != null
}
