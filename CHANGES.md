# Changelog

## 1.0.36 — Stronger suggestion engine
- Multi-signal rank: dict freq + personal unigram + bigram + length-fit + streak
- Wider candidate pool (×10) and trie visit budget 4k
- Typing path always merges expansion + autocorrect tip + dict + local AI, then neural rescore
- Next-word from personal bigrams with dict frequency backfill

## 1.0.35 — Apple hitbox + ranking weights
