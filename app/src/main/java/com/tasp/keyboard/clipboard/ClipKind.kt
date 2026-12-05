package com.tasp.keyboard.clipboard

import java.util.regex.Pattern

/** Clip type for vault UI — [glyph] is a short Latin badge, never emoji. */
enum class ClipKind(val label: String, val glyph: String) {
    TEXT("Text", "Aa"),
    URL("Link", "URL"),
    EMAIL("Email", "@"),
    PHONE("Phone", "#"),
    OTP("Code", "OTP"),
    ADDRESS("Address", "Loc"),
    CODE("Snippet", "{ }");

    @Deprecated("Use glyph", ReplaceWith("glyph"))
    val emoji: String get() = glyph

    companion object {
        private val url = Pattern.compile(
            """(?i)\b((?:https?://|www\.)[^\s<>"']+|[a-z0-9.-]+\.[a-z]{2,}(?:/[^\s]*)?)"""
        )
        private val email = Pattern.compile(
            """(?i)\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}\b"""
        )
        private val phone = Pattern.compile(
            """(?:\+?\d{1,3}[\s-]?)?(?:\(?\d{2,4}\)?[\s-]?)?\d{3,4}[\s-]?\d{3,4}"""
        )
        private val otp = Pattern.compile(
            """(?i)(?:\b|^)(?:otp|code|pin|verification)?[\s:]*\b(\d{4,8})\b"""
        )
        private val codeSnippet = Pattern.compile(
            """[{};=<>]|function\s|class\s|import\s|def\s|#include|console\.|System\.out"""
        )

        fun detect(text: String): ClipKind {
            val t = text.trim()
            if (t.isEmpty()) return TEXT
            if (t.length <= 12 && t.all { it.isDigit() }) return OTP
            if (otp.matcher(t).find() && t.length <= 32) return OTP
            if (email.matcher(t).find() && t.length < 120) return EMAIL
            if (url.matcher(t).find() && !t.contains(' ') || t.startsWith("http")) return URL
            if (phone.matcher(t).find() && t.length <= 24 && t.count { it.isDigit() } >= 8) return PHONE
            if (t.length > 40 && codeSnippet.matcher(t).find()) return CODE
            if (t.contains('\n') && t.length > 60 && (
                    t.contains("Street", true) || t.contains("Road", true) ||
                        t.contains("Avenue", true) || t.contains("Pin", true)
                    )
            ) return ADDRESS
            return TEXT
        }
    }
}
