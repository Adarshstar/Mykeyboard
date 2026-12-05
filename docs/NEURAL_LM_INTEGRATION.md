# Neural language model integration (TASP)

## Goal
Next-word and ranking quality closer to Gboard **without** shipping a 150–500 MB model in the base APK.

## What production keyboards do
| Product | Approach | Size |
|---------|----------|------|
| Gboard | CIFG-LSTM + federated learning; Neural Search Space over FST | ~few MB on-device LM + large lexicon |
| Lexo / Lokey | Optional Gemma/Qwen packs via llama.cpp | 100–500 MB download |
| WM Keyboard | Context model ~10–17 MB; optional SmolLM2 135M | Downloadable |

## TASP tiers
1. **MicroNeuralModel** (shipped) — MicroLm bigrams/unigrams, sub-ms, always on.
2. **Optional pack** — STRONG RAM only, `files/ml/optional_pack.json`.
3. **Future** — TFLite/ONNX CIFG (~5–30 MB) implementing `NeuralLanguageModel`.

## Code map
- `NeuralLanguageModel` / `MicroNeuralModel` / `NeuralModels` — plug point
- `PredictionService.suggestions` — calls `predictNext` + `rescore`
- `MicroLm` — learn on commit, persist to disk

## Latency rules
- Never run heavy inference on the IME input thread.
- Dict / trie remains the typing (prefix) path; neural ranks next-word after space.
