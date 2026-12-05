# TASP Keyboard — Production readiness (1.0.24)

## Build
- `./gradlew :app:testDebugUnitTest` — unit contracts
- `./gradlew :app:assembleRelease` — R8 + resource shrink, signed (CI debug keystore until Play upload key)

## IME contracts (critical)
- **Commit:** one `commitText` replaces composing; never finish + delete + commit (OEM double-word bug)
- **Suggestions:** pick chip replaces composing; clear local `composing` after
- **Shift:** after capital letter, invalidate only — do not `applyPrefs()` (measure-cache wipe)

## Performance
- Input view cache, measure key, progressive dictionary (~8k ready), deferred suggestions
- MicroNeuralModel for next-word; trie for mid-word

## Design
- Stitch project `5388272751134141500` → `TaspTokens` + Canvas IME chrome

## Store checklist (operator)
- [ ] Play App Signing upload key (replace debug signing in `app/build.gradle.kts`)
- [ ] Privacy policy URL for INTERNET / nearby / microphone
- [ ] Data safety form: on-device dictation optional; clipboard local-first
- [ ] Content rating + target audience
- [ ] Internal testing track with this APK
