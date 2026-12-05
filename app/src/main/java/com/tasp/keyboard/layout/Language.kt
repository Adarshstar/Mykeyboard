package com.tasp.keyboard.layout

import android.content.Context
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class Language(
    val id: String,
    val displayName: String,
    val letterRows: List<String>,
    val dictionaryAsset: String,
    val shiftedLetterRows: List<String>? = null,
    val accents: Map<Char, String> = emptyMap(),
    val isRtl: Boolean = false
)

object Languages {
    val ENGLISH = Language(
        id = "english",
        displayName = "English",
        letterRows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"),
        dictionaryAsset = "dictionaries/english_words.txt.gz",
        accents = mapOf(
            'a' to "àáâäæãåā",
            'e' to "èéêëēėę",
            'i' to "îïíīįì",
            'o' to "ôöòóœøōõ",
            'u' to "ûüùúū",
            'y' to "ÿý",
            'c' to "çćč",
            'n' to "ñń",
            's' to "śšş",
            'z' to "žźż",
            'd' to "ďđ",
            'l' to "ł",
            'r' to "ř",
            't' to "ťţ",
            'g' to "ğ",
            'A' to "ÀÁÂÄÆÃÅĀ",
            'E' to "ÈÉÊËĒĖĘ",
            'I' to "ÎÏÍĪĮÌ",
            'O' to "ÔÖÒÓŒØŌÕ",
            'U' to "ÛÜÙÚŪ",
            'C' to "ÇĆČ",
            'N' to "ÑŃ",
            'S' to "ŚŠŞ"
        )
    )

    private val byIdCache = ConcurrentHashMap<String, Language>()
    @Volatile private var allCache: List<Language>? = null

    fun byId(id: String, context: Context): Language {
        if (id == "english" || id.isBlank()) return ENGLISH
        byIdCache[id]?.let { return it }
        val loaded = runCatching { load(context, "$id.json") }.getOrNull() ?: ENGLISH
        byIdCache[id] = loaded
        return loaded
    }

    fun all(context: Context): List<Language> {
        allCache?.let { return it }
        val names = runCatching { context.assets.list("languages") }.getOrNull() ?: emptyArray()
        val languages = names.filter { it.endsWith(".json") }
            .map { name -> byId(name.removeSuffix(".json"), context) }
            .distinctBy { it.id }
        val list = if (languages.isEmpty()) listOf(ENGLISH) else languages
        allCache = list
        return list
    }

    private fun load(context: Context, fileName: String): Language {
        val json = context.assets.open("languages/$fileName").bufferedReader().use { it.readText() }
        val o = JSONObject(json)
        val letterRows = (0 until o.getJSONArray("letterRows").length()).map {
            o.getJSONArray("letterRows").getString(it)
        }
        val shiftedLetterRows = o.optJSONArray("shiftedLetterRows")?.let { arr ->
            (0 until arr.length()).map { arr.getString(it) }
        }
        val accents = o.optJSONObject("accents")?.let { obj ->
            obj.keys().asSequence().associate { key -> key[0] to obj.getString(key) }
        } ?: emptyMap()
        return Language(
            id = o.getString("id"),
            displayName = o.getString("displayName"),
            letterRows = letterRows,
            dictionaryAsset = o.getString("dictionaryAsset"),
            shiftedLetterRows = shiftedLetterRows,
            accents = accents,
            isRtl = o.optBoolean("isRtl", false)
        )
    }
}
