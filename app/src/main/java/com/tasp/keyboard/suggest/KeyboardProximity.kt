package com.tasp.keyboard.suggest

class KeyboardProximity(letterRows: List<String>) {

    private val positions: Map<Char, Pair<Int, Int>> = buildMap {
        letterRows.forEachIndexed { row, chars ->
            chars.forEachIndexed { col, c -> put(c, row to col) }
        }
    }

    fun substitutionCost(a: Char, b: Char): Int {
        if (a == b) return 0
        val posA = positions[a] ?: return 3
        val posB = positions[b] ?: return 3
        val rowDiff = kotlin.math.abs(posA.first - posB.first)
        val colDiff = kotlin.math.abs(posA.second - posB.second)
        return when {
            rowDiff == 0 && colDiff == 1 -> 1
            rowDiff <= 1 && colDiff <= 1 -> 1
            rowDiff == 0 -> 2
            else -> 3
        }
    }

    companion object {

        val QWERTY_DEFAULT = KeyboardProximity(listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"))
    }
}
