package com.tasp.keyboard.suggest

/**
 * Frequency-ranked trie optimized for short-prefix suggestion queries.
 * DFS is visit-budgeted so common prefixes on 100k-word trees stay interactive.
 */
class Trie {
    private class Node {
        val children = HashMap<Char, Node>(4)
        var isWord = false
        var frequency = 0
    }

    private val root = Node()
    @Volatile var wordCount: Int = 0
        private set

    fun insert(word: String, frequency: Int) {
        var node = root
        for (c in word) {
            node = node.children.getOrPut(c) { Node() }
        }
        if (!node.isWord) wordCount++
        node.isWord = true
        if (frequency > node.frequency) node.frequency = frequency
    }

    fun contains(word: String): Boolean {
        val node = walk(word) ?: return false
        return node.isWord
    }

    fun frequencyOf(word: String): Int? {
        val node = walk(word) ?: return null
        return if (node.isWord) node.frequency else null
    }

    /**
     * Top-[limit] matches by frequency under [prefix].
     * Caps node visits so suggestion latency stays bounded on large dictionaries.
     */
    fun wordsWithPrefix(prefix: String, limit: Int = 5): List<Suggestion> {
        if (limit <= 0) return emptyList()
        val startNode = walk(prefix) ?: return emptyList()
        val heap = java.util.PriorityQueue<Suggestion>(limit + 1, compareBy { it.frequency })
        val budget = intArrayOf(4_000)
        collectTopK(startNode, prefix, limit, heap, budget)
        return heap.sortedByDescending { it.frequency }
    }

    private fun collectTopK(
        node: Node,
        prefix: String,
        limit: Int,
        heap: java.util.PriorityQueue<Suggestion>,
        budget: IntArray
    ) {
        if (budget[0]-- <= 0) return
        if (node.isWord) {
            val weakest = heap.peek()
            if (heap.size < limit) {
                heap.add(Suggestion(prefix, node.frequency, exact = true))
            } else if (weakest != null && node.frequency > weakest.frequency) {
                heap.poll()
                heap.add(Suggestion(prefix, node.frequency, exact = true))
            }
        }
        for ((c, child) in node.children) {
            if (budget[0] <= 0) return
            collectTopK(child, prefix + c, limit, heap, budget)
        }
    }

    fun allWords(): Sequence<Pair<String, Int>> = sequence {
        yieldAll(walkAll(root, ""))
    }

    private fun walkAll(node: Node, prefix: String): Sequence<Pair<String, Int>> = sequence {
        if (node.isWord) yield(prefix to node.frequency)
        for ((c, child) in node.children) {
            yieldAll(walkAll(child, prefix + c))
        }
    }

    private fun walk(prefix: String): Node? {
        var node = root
        for (c in prefix) {
            node = node.children[c] ?: return null
        }
        return node
    }
}

enum class SuggestionKind { WORD, OTP, DRAFT_CONTINUATION, PASSWORD, CLIPBOARD }

data class Suggestion(
    val word: String,
    val frequency: Int,
    val exact: Boolean,
    val label: String? = null,
    val kind: SuggestionKind = SuggestionKind.WORD
)
