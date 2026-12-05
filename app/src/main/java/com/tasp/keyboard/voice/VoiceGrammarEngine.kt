package com.tasp.keyboard.voice

/**
 * Advanced voice grammar — Gboard-style spoken punctuation + edit commands.
 *
 * Layers:
 * 1) Pure commands (delete last word, clear, stop, send, next…)
 * 2) Structured edits (change X to Y, delete X, capitalize X…)
 * 3) Inline punctuation tokens inside free dictation
 * 4) Plain text with light cleanup
 *
 * Runs fully on-device; no cloud.
 */
object VoiceGrammarEngine {

    sealed class Result {
        data class InsertText(val text: String) : Result()
        data object DeleteLastWord : Result()
        data object DeleteLastSentence : Result()
        data object ClearAll : Result()
        data object StopListening : Result()
        data object Send : Result()
        data object NextField : Result()
        data class DeleteWord(val word: String) : Result()
        data class ReplaceWord(val from: String, val to: String) : Result()
        data class CapitalizeWord(val word: String) : Result()
        data class LowercaseWord(val word: String) : Result()
        data class InsertEmoji(val name: String) : Result()
    }

    private val pureCommands = listOf(
        Regex("""^(delete last word|delete word|scratch that)$""", RegexOption.IGNORE_CASE) to Result.DeleteLastWord,
        Regex("""^(delete|backspace)$""", RegexOption.IGNORE_CASE) to Result.DeleteLastWord,
        Regex("""^(clear|delete last sentence)$""", RegexOption.IGNORE_CASE) to Result.DeleteLastSentence,
        Regex("""^(clear all|delete all|erase all)$""", RegexOption.IGNORE_CASE) to Result.ClearAll,
        Regex("""^(stop|stop listening|stop dictation)$""", RegexOption.IGNORE_CASE) to Result.StopListening,
        Regex("""^(send|send message)$""", RegexOption.IGNORE_CASE) to Result.Send,
        Regex("""^(next|next field)$""", RegexOption.IGNORE_CASE) to Result.NextField,
    )

    private val emojiMap = mapOf(
        "smiley" to "😊", "smile" to "😊", "grin" to "😁", "laugh" to "😂",
        "heart" to "❤️", "thumbs up" to "👍", "thumbs down" to "👎",
        "fire" to "🔥", "clap" to "👏", "wave" to "👋", "ok" to "👌",
        "cry" to "😢", "sad" to "😢", "wink" to "😉", "think" to "🤔",
        "party" to "🎉", "check" to "✅", "cross" to "❌", "star" to "⭐"
    )

    /** Parse a final utterance into a grammar Result. */
    fun parse(spoken: String): Result {
        val raw = spoken.trim()
        if (raw.isEmpty()) return Result.InsertText("")

        val normalized = raw.replace(Regex("\\s+"), " ").trim()

        // 1) Pure commands
        for ((re, result) in pureCommands) {
            if (re.matches(normalized)) return result
        }

        // 2) Structured edits
        Regex("""^change (.+?) to (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            return Result.ReplaceWord(it.groupValues[1].trim(), it.groupValues[2].trim())
        }
        Regex("""^replace (.+?) with (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            return Result.ReplaceWord(it.groupValues[1].trim(), it.groupValues[2].trim())
        }
        Regex("""^delete (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            val w = it.groupValues[1].trim()
            if (w.isNotEmpty() && w.lowercase() !in setOf("last word", "word", "all")) {
                return Result.DeleteWord(w)
            }
        }
        Regex("""^capitalize (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            return Result.CapitalizeWord(it.groupValues[1].trim())
        }
        Regex("""^(lowercase|lower case) (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            return Result.LowercaseWord(it.groupValues[2].trim())
        }
        Regex("""^(all caps|uppercase) (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            return Result.InsertText(it.groupValues[2].trim().uppercase() + " ")
        }
        Regex("""^cap (.+)$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            val w = it.groupValues[1].trim()
            return Result.InsertText(w.replaceFirstChar { c -> c.titlecase() } + " ")
        }
        Regex("""^(?:insert )?(.+?) emoji$""", RegexOption.IGNORE_CASE).find(normalized)?.let {
            val name = it.groupValues[1].trim().lowercase()
            val emoji = emojiMap[name]
            if (emoji != null) return Result.InsertEmoji(name)
        }
        emojiMap.keys.forEach { name ->
            if (normalized.equals("$name emoji", ignoreCase = true) ||
                normalized.equals("insert $name emoji", ignoreCase = true)
            ) {
                return Result.InsertEmoji(name)
            }
        }

        // 3) Free dictation with inline punctuation grammar
        return Result.InsertText(applyInlinePunctuation(normalized))
    }

    /**
     * Replace spoken punctuation tokens inside a phrase.
     * "hello comma world period" → "hello, world."
     */
    fun applyInlinePunctuation(input: String): String {
        var s = " $input "
        val rules = listOf(
            Regex("""\s+period\s+""", RegexOption.IGNORE_CASE) to ". ",
            Regex("""\s+full stop\s+""", RegexOption.IGNORE_CASE) to ". ",
            Regex("""\s+dot\s+""", RegexOption.IGNORE_CASE) to ". ",
            Regex("""\s+comma\s+""", RegexOption.IGNORE_CASE) to ", ",
            Regex("""\s+exclamation (?:point|mark)\s+""", RegexOption.IGNORE_CASE) to "! ",
            Regex("""\s+question mark\s+""", RegexOption.IGNORE_CASE) to "? ",
            Regex("""\s+colon\s+""", RegexOption.IGNORE_CASE) to ": ",
            Regex("""\s+semicolon\s+""", RegexOption.IGNORE_CASE) to "; ",
            Regex("""\s+new paragraph\s+""", RegexOption.IGNORE_CASE) to "\n\n",
            Regex("""\s+new line\s+""", RegexOption.IGNORE_CASE) to "\n",
            Regex("""\s+next line\s+""", RegexOption.IGNORE_CASE) to "\n",
            Regex("""\s+space\s+""", RegexOption.IGNORE_CASE) to " ",
            Regex("""\s+ellipsis\s+""", RegexOption.IGNORE_CASE) to "… ",
            Regex("""\s+dash\s+""", RegexOption.IGNORE_CASE) to "— ",
            Regex("""\s+open quote\s+""", RegexOption.IGNORE_CASE) to "“",
            Regex("""\s+close quote\s+""", RegexOption.IGNORE_CASE) to "” ",
            Regex("""\s+open parenthesis\s+""", RegexOption.IGNORE_CASE) to "(",
            Regex("""\s+close parenthesis\s+""", RegexOption.IGNORE_CASE) to ") ",
        )
        for ((re, rep) in rules) {
            s = re.replace(s, rep)
        }
        // Sole punctuation tokens
        s = s.trim()
        when (s.lowercase()) {
            "period", "full stop", "dot" -> return "."
            "comma" -> return ","
            "exclamation point", "exclamation mark" -> return "!"
            "question mark" -> return "?"
            "new line", "next line" -> return "\n"
            "new paragraph" -> return "\n\n"
            "space" -> return " "
        }
        // Collapse spaces around newlines; tidy double spaces
        s = s.replace(Regex("[ \t]+\n"), "\n")
            .replace(Regex("\n[ \t]+"), "\n")
            .replace(Regex(" {2,}"), " ")
            .trim()
        // Capitalize after . ! ? if next letter lower
        s = Regex("""([.!?]\s+)([a-z])""").replace(s) {
            it.groupValues[1] + it.groupValues[2].uppercase()
        }
        // Leading capital for sentence start
        if (s.isNotEmpty() && s[0].isLowerCase()) {
            s = s.replaceFirstChar { it.titlecase() }
        }
        // Trailing space after plain words (not after newline)
        if (s.isNotEmpty() && !s.endsWith("\n") && !s.endsWith(" ")) {
            s += " "
        }
        return s
    }

    fun emojiFor(name: String): String = emojiMap[name.lowercase()] ?: "🙂"

    /** Human-readable catalog for Settings / help. */
    val catalog: List<Pair<String, String>> = listOf(
        "period / comma / question mark" to "Punctuation",
        "new line / new paragraph" to "Breaks",
        "delete last word" to "Remove last word",
        "clear" to "Delete last sentence",
        "clear all" to "Empty the field",
        "change X to Y" to "Replace a word",
        "delete X" to "Remove a specific word",
        "capitalize X" to "Capitalize a word",
        "smiley emoji" to "Insert emoji",
        "stop / send / next" to "Control dictation"
    )
}
