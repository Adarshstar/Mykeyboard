package com.tasp.keyboard.suggest

class SymSpellIndex private constructor(
    private val deletesToWords: Map<String, List<Pair<String, Int>>>,
    private val maxEditDistance: Int
) {

    fun candidatesFor(typedWord: String): List<Pair<String, Int>> {
        val seen = LinkedHashSet<Pair<String, Int>>()
        for (variant in deletions(typedWord, maxEditDistance)) {
            deletesToWords[variant]?.let { seen.addAll(it) }
        }
        return seen.toList()
    }

    companion object {
        fun build(trie: Trie, maxEditDistance: Int = 2): SymSpellIndex {
            val map = HashMap<String, MutableList<Pair<String, Int>>>()
            for ((word, freq) in trie.allWords()) {
                for (variant in deletions(word, maxEditDistance)) {
                    map.getOrPut(variant) { mutableListOf() }.add(word to freq)
                }
            }
            return SymSpellIndex(map, maxEditDistance)
        }

        private fun deletions(s: String, maxDeletes: Int): Set<String> {
            val all = mutableSetOf(s)
            var frontier = setOf(s)
            repeat(maxDeletes) {
                val next = mutableSetOf<String>()
                for (str in frontier) {
                    if (str.isEmpty()) continue
                    for (i in str.indices) {
                        next.add(str.removeRange(i, i + 1))
                    }
                }
                all.addAll(next)
                frontier = next
            }
            return all
        }
    }
}
