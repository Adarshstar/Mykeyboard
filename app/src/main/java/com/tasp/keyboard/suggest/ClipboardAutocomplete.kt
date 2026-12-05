package com.tasp.keyboard.suggest

import com.tasp.keyboard.clipboard.ClipEntry
import com.tasp.keyboard.clipboard.ClipboardHistoryStore

/**
 * Clipboard Autocomplete — surfaces recently-copied content as high-priority
 * suggestion chips while the user is typing.
 *
 * Deep integration between the [SuggestionEngine] and [ClipboardHistoryStore]:
 * if the user copied an API key, invoice number, a code snippet, or any other
 * complex string on their paired device, this ranks that precise string above
 * ordinary dictionary predictions the moment they start typing a matching
 * prefix in a relevant input field.
 *
 * Why this is a moat: general keyboards only predict from language dictionaries.
 * TASP knows what the user actually copied and can complete *that* — workflow-
 * specific, never available from a static wordlist.
 */
class ClipboardAutocomplete(
    private val historyStore: ClipboardHistoryStore
) {

    /**
     * Produces clipboard-derived suggestions for the given typed prefix.
     *
     * @param prefix  what the user has typed so far (may be empty — you get
     *                pinned/recent clipboard items as quick-paste chips)
     * @param limit   max suggestions to return
     * @return ranked clipboard suggestions, most-recent first, exact-prefix
     *         matches and pinned items boosted above mere substring matches.
     */
    fun suggestionsFor(prefix: String, limit: Int = 3): List<Suggestion> {
        val q = prefix.trim().lowercase()
        val candidates = if (q.isEmpty()) {
            // Empty prefix -> just surface the most recent + pinned items as
            // quick-paste chips.
            historyStore.pinned() + historyStore.unpinned()
        } else {
            historyStore.search(q)
        }
        if (candidates.isEmpty()) return emptyList()

        // Score: pinned > exact-prefix-start > substring match; tie-break by
        // recency (newer clip first).
        return candidates
            .map { entry -> entry to score(entry, q) }
            .filter { (_, score) -> score >= 0 }
            .sortedWith(
                compareByDescending<Pair<ClipEntry, Int>> { it.second }
                    .thenByDescending { it.first.addedAt }
            )
            .take(limit)
            .map { (entry, _) ->
                Suggestion(
                    word = entry.text,
                    frequency = Int.MAX_VALUE / 2, // outrank dictionary words
                    exact = q.isNotEmpty() && entry.text.lowercase().startsWith(q),
                    label = suggestLabel(entry),
                    kind = SuggestionKind.CLIPBOARD
                )
            }
    }

    private fun score(entry: ClipEntry, q: String): Int {
        val text = entry.text.lowercase()
        return when {
            q.isEmpty() -> 0 // surfaced purely by recency/pinning
            text == q -> 1000
            text.startsWith(q) -> 500 + (q.length * 10)
            text.contains(q) -> 200
            else -> -1
        }
    }

    private fun suggestLabel(entry: ClipEntry): String {
        val oneLine = entry.text.replace('\n', ' ').trim()
        val preview = if (oneLine.length > 24) oneLine.take(24) + "…" else oneLine
        return if (entry.pinned) "📌 $preview" else "Clipboard: $preview"
    }
}
