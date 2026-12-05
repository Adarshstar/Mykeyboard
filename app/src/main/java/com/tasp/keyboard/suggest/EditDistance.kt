package com.tasp.keyboard.suggest

object EditDistance {

    fun distance(a: String, b: String, proximity: KeyboardProximity = KeyboardProximity.QWERTY_DEFAULT): Int {
        val lenA = a.length
        val lenB = b.length
        val d = Array(lenA + 1) { IntArray(lenB + 1) }

        for (i in 0..lenA) d[i][0] = i
        for (j in 0..lenB) d[0][j] = j

        for (i in 1..lenA) {
            for (j in 1..lenB) {
                val subCost = proximity.substitutionCost(a[i - 1], b[j - 1])
                d[i][j] = minOf(
                    d[i - 1][j] + 1,
                    d[i][j - 1] + 1,
                    d[i - 1][j - 1] + subCost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d[i][j] = minOf(d[i][j], d[i - 2][j - 2] + 1)
                }
            }
        }
        return d[lenA][lenB]
    }
}
