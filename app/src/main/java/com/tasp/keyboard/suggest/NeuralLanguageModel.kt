package com.tasp.keyboard.suggest

import com.tasp.keyboard.ai.MicroLm

/**
 * On-device neural language model integration for TASP.
 *
 * ## Industry map (2024–2026)
 * - **Gboard**: CIFG-LSTM (~1.4M params) via TFLite; federated training; neural search space
 *   replaces n-gram FST for long context (EMNLP Industry 2024).
 * - **Lexo / Lokey**: optional 270M–0.5B packs (Gemma/Qwen) via llama.cpp — 100–500 MB download.
 * - **WM Keyboard**: ~10–17 MB "context model" per language + optional SmolLM2 135M.
 *
 * ## TASP strategy (three tiers)
 * 1. **Always-on (this build)**: [MicroNeuralModel] — learned bigram/unigram Micro-LM,
 *    sub-ms, <1 MB RAM, no download. Implements the same *interface* as a full NN-LM.
 * 2. **Optional pack (STRONG devices)**: `files/ml/optional_pack.json` loaded by MicroLm.
 * 3. **Future downloadable NN**: TFLite/ONNX CIFG or word-level head (~5–30 MB) plugged
 *    in behind this interface without changing PredictionService.
 *
 * Shipping a 150–500 MB transformer in the base APK is rejected: kills install size and weak devices.
 */
interface NeuralLanguageModel {
    val isReady: Boolean
    /** Rank next-word candidates given prior tokens. Empty if model offline. */
    fun predictNext(contextWords: List<String>, limit: Int = 3): List<String>
    /** Soft-rescore suggestion list (identity when model not loaded). */
    fun rescore(prefix: String, candidates: List<String>): List<String>
}

/** Default: no neural model — zero memory, instant. */
object NullNeuralModel : NeuralLanguageModel {
    override val isReady: Boolean = false
    override fun predictNext(contextWords: List<String>, limit: Int): List<String> = emptyList()
    override fun rescore(prefix: String, candidates: List<String>): List<String> = candidates
}

/**
 * Neural-lite backend: MicroLm learned tables + optional STRONG pack.
 * Same call shape as a CIFG/TFLite model so PredictionService stays model-agnostic.
 */
object MicroNeuralModel : NeuralLanguageModel {
    override val isReady: Boolean
        get() = MicroLm.isWarmed()

    override fun predictNext(contextWords: List<String>, limit: Int): List<String> {
        if (!isReady) return emptyList()
        val prev = contextWords.lastOrNull()
        return MicroLm.predictNextWords(prev, limit)
    }

    override fun rescore(prefix: String, candidates: List<String>): List<String> {
        if (!isReady || candidates.isEmpty()) return candidates
        // Use last token of prefix as weak context when available
        val prev = prefix.trim().split(Regex("\\s+")).lastOrNull { it.isNotEmpty() }
        return MicroLm.rescoreCandidates(prev, candidates)
    }
}

/** Active model — swap to a TFLite backend later without touching the IME. */
object NeuralModels {
    @Volatile
    private var active: NeuralLanguageModel = MicroNeuralModel

    fun current(): NeuralLanguageModel = active

    fun set(model: NeuralLanguageModel) {
        active = model
    }
}
