package com.tasp.keyboard.expansion

import android.content.Context
import com.tasp.keyboard.util.readTextOrNull
import com.tasp.keyboard.util.writeTextSafely
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class QuickPhrasesStore private constructor(
    private val file: File,
    private val phrases: MutableList<QuickPhrase>
) {

    fun all(): List<QuickPhrase> = phrases.toList()

    fun byCategory(category: String): List<QuickPhrase> =
        phrases.filter { it.category == category }.toList()

    fun favorites(): List<QuickPhrase> =
        phrases.filter { it.favorite }.toList()

    fun add(phrase: QuickPhrase) {
        phrases.add(phrase)
        sortByUseAndFavorite()
    }

    fun remove(id: String) {
        phrases.removeAll { it.id == id }
    }

    fun toggleFavorite(id: String) {
        val index = phrases.indexOfFirst { it.id == id }
        if (index >= 0) {
            phrases[index] = phrases[index].copy(favorite = !phrases[index].favorite)
            sortByUseAndFavorite()
        }
    }

    fun recordUse(id: String) {
        val index = phrases.indexOfFirst { it.id == id }
        if (index >= 0) {
            val p = phrases[index]
            phrases[index] = p.copy(useCount = p.useCount + 1)
            sortByUseAndFavorite()
        }
    }

    fun clear() {
        phrases.clear()
    }

    private fun sortByUseAndFavorite() {
        phrases.sortByDescending { it.favorite }
        phrases.sortByDescending { it.useCount }
    }

    fun persistNow() {
        val arr = JSONArray()
        phrases.forEach { p ->
            arr.put(
                JSONObject(
                    mapOf(
                        "id" to p.id,
                        "category" to p.category,
                        "label" to p.label,
                        "text" to p.text,
                        "favorite" to p.favorite,
                        "useCount" to p.useCount
                    )
                )
            )
        }
        writeTextSafely(file, arr.toString())
    }

    companion object {
        private const val FILE_NAME = "quick_phrases.json"

        fun load(context: Context): QuickPhrasesStore {
            val file = File(context.filesDir, FILE_NAME)
            val phrases = mutableListOf<QuickPhrase>()
            readTextOrNull(file)?.let { text ->
                runCatching {
                    val arr = JSONArray(text)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        phrases.add(
                            QuickPhrase(
                                id = obj.getString("id"),
                                category = obj.getString("category"),
                                label = obj.getString("label"),
                                text = obj.getString("text"),
                                favorite = obj.optBoolean("favorite", false),
                                useCount = obj.optInt("useCount", 0)
                            )
                        )
                    }
                }
            }
            // Seed default phrases if none exist
            if (phrases.isEmpty()) {
                phrases.addAll(defaultPhrases)
            }
            return QuickPhrasesStore(file, phrases)
        }

        private val defaultPhrases = listOf(
            QuickPhrase("greeting", "Social", "Hi there", "Hi there!"),
            QuickPhrase("thanks", "Social", "Thanks", "Thanks!"),
            QuickPhrase("bye", "Social", "Goodbye", "Goodbye!"),
            QuickPhrase("running_late", "Social", "Running late", "Running late, be there in 10 minutes."),
            QuickPhrase("on_my_way", "Social", "On my way", "On my way!"),
            QuickPhrase("call_me", "Social", "Call me", "Can you call me when you get a chance?"),
            QuickPhrase("address_ask", "Social", "What's your address?", "What's your address?"),
            QuickPhrase("meeting_reminder", "Work", "Meeting reminder", "Don't forget our meeting today."),
            QuickPhrase("running_late_work", "Work", "Running late to meeting", "Running late to the meeting, be there in 5 minutes."),
            QuickPhrase("sending_file", "Work", "Sending file", "I'm sending you the file now."),
            QuickPhrase("availability", "Work", "When are you free?", "When are you free this week?"),
            QuickPhrase("thank_you_note", "Work", "Thank you", "Thank you for your help with this."),
            QuickPhrase("home_sweet_home", "Home", "On my way home", "On my way home!"),
            QuickPhrase("dinner_time", "Home", "What's for dinner?", "What's for dinner?"),
            QuickPhrase("grocery_reminder", "Home", "Don't forget groceries", "Don't forget to pick up groceries on your way home."),
            QuickPhrase("love_you", "Personal", "Love you", "Love you!"),
            QuickPhrase("thinking_of_you", "Personal", "Thinking of you", "Thinking of you."),
            QuickPhrase("good_night", "Personal", "Good night", "Good night, sleep well!"),
            QuickPhrase("good_morning", "Personal", "Good morning", "Good morning! Hope you have a great day.")
        )
    }
}
