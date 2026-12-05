# TASP-Board Codebase Audit

Date: 2026-11-02 · Owner-requested full check-up

## Repository Metrics

| Metric | Value |
|---|---|
| Total repo size | **18 MB** (`.git` = 5.8 MB) |
| Kotlin source files | **141** |
| Total Kotlin LOC | **16,485** |
| All source LOC (incl. XML config) | **17,257** |
| Feature packages | 35 |
| Gradle config | `settings.gradle.kts` (18) + `build.gradle.kts` (5) + `app/build.gradle.kts` (80) = 103 lines |
| XML resources | drawable:1, mipmap:1, values:3, xml:1 |
| Manifest | 127 lines |
| Unit tests | **0** ⚠️ |
| TODO/FIXME markers | 1 |

## Largest Files (maintainability hotspots)

| File | LOC |
|---|---|
| `MainSettingsScreen.kt` | 696 |
| `TaspIME.kt` (IME engine) | 534 |
| `Premiumium.kt` | 462 |
| `KeyboardView.kt` | 365 |
| `PairingActivity.kt` | 344 |
| `MainActivity.kt` | 330 |
| `TaspHeroHeader.kt` | 316 |
| `OnboardingScreen.kt` | 313 |

## Feature Inventory (28 user-facing)
Typing: canvas keyboard, gesture typing, handedness, key remapping, language layouts, haptics, text ops, focus.
AI: writing assistant, smart compose, autocorrect learner, translate, emoji.
Productivity: text expansion, shortcuts, OTP, password vault, typing stats, clipboard history.
Connectivity: E2E clipboard sync, pairing/device mgmt, collab/sharing, NFC, cloud relay.
Extras: themes + marketplace, TTS, voice, backup/restore. + premium/subscription tier.

## Health / Optimization Findings

### 1. No test coverage (highest risk)
- 0 unit tests despite 16.5k LOC. `TransliterationEngine`, `TypingInsights`, `PasswordVaultCrypto`, `KeyRemapStore`, `ThemeShareManager` are all pure-Kotlin and trivially unit-testable.
- **Action:** add JUnit tests for the pure logic modules (see below).

### 2. IME workspace is a monolith
- `TaspIME.kt` (534 lines) mixes input handling, suggestion orchestration, overlay management, lifecycle, and settings. It was already cleaned once but remains the most loaded file.
- **Action:** split overlay/UI controllers out of the IME service.

### 3. Resource colors are minimal
- `colors.xml` only has `ic_launcher_background`; theme colors are hardcoded in Compose. `themes.xml` uses wrong primary/accent. The design system lives in `TaspDesignTokens.kt` — resources should follow.
- **Action:** align `colors.xml` / `themes.xml` with `TaspDesignTokens`.

### 4. Known lint debt (~220 warnings)
- Deprecated `security-crypto`, `VIBRATOR_SERVICE`, `capitalize()`. Non-blocking but should be migrated (Keystore/DataStore).

### 5. No string resources
- All UI text is hardcoded in Kotlin. **Action:** move to `strings.xml` (enables i18n + the English-only polish).

### 6. Single-activity routing by string switch
- `MainActivity` uses `activeScreen` string `when`. Works, but a sealed class / navigation model would be type-safe.
- Low priority (functional, consistent).

## Top Priorities
1. Add unit tests for pure logic (fast win, big risk reduction).
2. `strings.xml` extraction (i18n-ready, required for premium polish).
3. Align `colors.xml`/`themes.xml` with `TaspDesignTokens`.
4. IME refactor: pull overlay controllers out of `TaspIME.kt`.
5. Full UI/UX redesign per `tasp-ui-redesign-plan` (Apple/Stripe/Linear + WCAG AA).
