# TASP Keyboard — New Feature Design (v1, 2026-11-01)

Author: Architect. Status: **final** — ready for coder execution, one feature at a time.

## Architecture patterns this design reuses (verified against codebase)

| Pattern | Where | How new features use it |
|---|---|---|
| Feature package `com.tasp.keyboard.<feature>` with singleton manager (`getInstance(context)`) | `security/PasswordManager.kt`, `ai/TypingStatsManager.kt` | Each feature gets one self-contained package |
| JSON file persistence via `util/JsonFileStore.kt` (`readTextOrNull` / `writeTextSafely`) | `clipboard/ClipboardHistoryStore.kt`, `ai/TypingStatsManager.kt` | All new stores follow this (no new infra) |
| SharedPreferences via `theme/TaspPreferences.kt` (`tasp_prefs`) | all toggles | New toggles added as `KEY_*` + getter/setter pairs |
| IME surface: `ime/TaspIME.kt` hosts `KeyboardView` (canvas-drawn) + `SuggestionStripView` + overlay views (`ClipboardHistoryView`, `QuickPhrasesView`) with alpha-animated swap | `ime/TaspIME.kt` `showClipboardHistory()` | Strip-based features hook `updateSuggestions()` / `staticSuggestionsFor()` |
| Suggestion model: `data class Suggestion(word, frequency, exact, label, kind: SuggestionKind)` in `suggest/Trie.kt` | `SuggestionKind { WORD, OTP, DRAFT_CONTINUATION }` | New kinds added to this enum |
| Compose settings: `ui/MainActivity.kt` switches on `activeScreen` string → screens in `ui/screens/`; `SettingsScreen` (in `MainSettingsScreen.kt`) uses `PremiumCard` / `PremiumFeatureRow` / `PrefToggle` / `TaspSectionDivider` / `PremiumDivider` / `PremiumButton` | `ui/screens/MainSettingsScreen.kt` | New screens added to the `when` + a `PremiumFeatureRow` entry |
| Premium gating: `PremiumSubscriptionManager.isFeatureAvailable(feature)` | `premium/PremiumSubscriptionManager.kt` | New premium features register a feature id |
| SAF for file I/O: `ActivityResultContracts.CreateDocument` / `OpenDocument` | `ui/MainActivity.kt` backup launchers | Theme import/export reuses the same pattern |

**Hard rules honored in every spec:** no hardcoded white text (use `Ink`/`InkSecondary`/`InkTertiary`/`Accent` from `ui/design`), no `fullWidth` buttons inside a `Row` without `Modifier.weight(1f)`, state read via lambdas/`by remember` (never once into a plain `val`), clipboard/keys/pairing codes never logged, minSdk 26 (all proposed APIs are ≤ API 26-safe; any newer API is guarded by `Build.VERSION.SDK_INT`).

---

## Feature list & ranking (value / effort)

| # | Feature | Value | Effort | Rank |
|---|---|---|---|---|
| F1 | Typing Insights Dashboard (WPM/accuracy/streaks/charts) | High | Low | **1 — IMPLEMENT FIRST** |
| F2 | Theme import / export / share | Medium | Low | 2 (quick win) |
| F3 | Password vault UI + strip autofill | High | Medium | 3 |
| F4 | Key remapping (user-editable key labels) | High | Medium-High | 4 |

> **Product direction note (owner):** English-only product. Hinglish transliteration (Roman → Devanagari) was removed from scope on 2026-11-01 because it outputs Devanagari, which conflicts with the English-only direction. All remaining features (F1–F4) are English-native and remain in scope.

**Top-2 rationale**
- **F1 Typing Insights:** the data pipeline already exists and is wired (`TypingStatsManager` is instantiated in `TaspIME.onCreate` and receives `recordKeystroke/recordWord/recordCorrection/recordSuggestionAccepted` on every event). What's missing is only computation (WPM/accuracy/streak) and a screen. Highest value-per-line-of-code in the whole backlog; retention feature (streaks) with zero new permissions.
- **F2 Theme import/export/share:** a self-contained quick win that reuses the existing SAF backup launcher pattern; lets users share and restore themes, no new infra.

---

## F1 — Typing Insights Dashboard  ⭐ IMPLEMENT FIRST

**Value prop:** "See your WPM, accuracy, and daily streak — a personal dashboard that makes you type better."

### Files
- **Create** `app/src/main/java/com/tasp/keyboard/stats/TypingInsights.kt`
  - `object TypingInsights` — pure functions, no Android deps (unit-testable):
    - `fun wpm(words: Int, seconds: Int): Int` → `words / 5.0 / (seconds / 60.0)`, 0 when `seconds < 10` (noise guard).
    - `fun accuracy(keystrokes: Int, corrections: Int): Float` → `1f - corrections.toFloat() / keystrokes`, clamped 0..1, 1.0 when `keystrokes == 0`.
    - `fun streak(daily: Map<String, TypingStatsManager.DailyStats>, minWords: Int = 10): Int` — consecutive days ending today/yesterday with `wordsTyped >= minWords`.
    - `fun weeklySeries(daily: Map<String, DailyStats>, days: Int = 14): List<DayPoint>` where `data class DayPoint(val date: String, val words: Int, val wpm: Int)`.
- **Create** `app/src/main/java/com/tasp/keyboard/ui/screens/TypingStatsScreen.kt`
  - `@Composable fun TypingStatsScreen(onBack: () -> Unit)` — `TaspHeroHeader(title = "Typing insights", subtitle = "Your on-device typing stats")`, then `PremiumCard` sections:
    1. **Today** — 2×2 grid of stat tiles (words, WPM, accuracy %, streak 🔥) using `Row { Column(Modifier.weight(1f)) ... }` (no fullWidth buttons in Row).
    2. **Last 14 days** — bar chart drawn with `Canvas(Modifier.fillMaxWidth().height(140.dp))`: one bar per `DayPoint`, `Accent` fill, `InkTertiary` date labels every 3rd day. No chart library.
    3. **Top words** — `PremiumListItem` rows from `TypingStatsManager.getTopWords(10)` (word + count).
  - All colors from `ui/design` tokens (`Ink`, `InkSecondary`, `InkTertiary`, `Accent`, `GroundElevated2`).
- **Modify** `app/src/main/java/com/tasp/keyboard/ai/TypingStatsManager.kt`
  - Add: `fun getDailyStats(days: Int): Map<String, DailyStats>` (already has `dailyStats` map — expose a copy), `fun getTopWords(limit: Int): List<Pair<String, Int>>` (add a `wordCounts: MutableMap<String, Int>` incremented in `recordWord()`, persisted in the same `typing_stats.json` under key `"topWords"`), `fun getLifetimeTotals(): Triple<Int, Int, Int>` (keystrokes, corrections, words).
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/MainActivity.kt`
  - Add `"stats" -> TypingStatsScreen(onBack = { activeScreen.value = "settings" })` to the `when (activeScreen.value)` block.
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/screens/MainSettingsScreen.kt`
  - Add param `onOpenTypingStats: () -> Unit`; add `PremiumFeatureRow(title = "Typing insights", description = "WPM, accuracy, streaks and 14-day chart.", isAvailable = true)` + `PremiumDivider()` in the Features section; wire the row's click to `onOpenTypingStats`.

### Data model
- Reuses existing `filesDir/typing_stats.json`. New optional key `"topWords": {"word": count, ...}` (cap 200 entries, evict lowest). No new prefs, no new permissions.

### Implementation plan
1. Extend `TypingStatsManager` (topWords tracking + getters); keep JSON backward-compatible (`optJSONObject`).
2. Write `TypingInsights` pure functions + unit tests (wpm, accuracy clamp, streak across month boundary).
3. Build `TypingStatsScreen` with the Canvas bar chart; empty state via `TaspEmptyState` when no data.
4. Wire `MainActivity` + `SettingsScreen` row.
5. Verify: type in any app, open dashboard, confirm numbers move; check dark theme (no hardcoded white).

---

## F2 — Theme Import / Export / Share

**Value prop:** "Send your custom theme to a friend as one file; import theirs in one tap."

### Files
- **Create** `app/src/main/java/com/tasp/keyboard/theme/ThemeShareManager.kt`
  - `object ThemeShareManager`:
    - `fun exportTheme(context: Context, themeId: String): String?` — serialize `CustomThemeManager.getTheme(themeId)` to JSON (`{"taspTheme":1,"name":...,"colors":{...},"font":...}`); `null` if unknown id.
    - `fun importTheme(context: Context, json: String): String?` — validate `"taspTheme" == 1`, generate `id = "imported_" + System.currentTimeMillis()`, `CustomThemeManager.saveTheme(...)`, return new id; `null` on invalid input (never crash on malformed share).
    - `fun shareIntent(context: Context, json: String): Intent` — `ACTION_SEND`, `type = "text/plain"`, `EXTRA_TEXT = json`, `EXTRA_SUBJECT = "TASP theme"`.
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/screens/ThemeMarketplaceScreen.kt`
  - In the custom-themes section: per-theme `PremiumButton(text = "Share", fullWidth = false)` inside `Row { ... Modifier.weight(1f) }` (weight required — no bare fullWidth in Row), plus a top-level `PremiumOutlinedButton(text = "Import theme", fullWidth = true)` that calls a new `onImportTheme: () -> Unit` param.
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/MainActivity.kt`
  - Add `themeExportLauncher` (`CreateDocument("application/json")`, default name `tasp-theme.json`) and `themeImportLauncher` (`OpenDocument(arrayOf("application/json"))`) mirroring the existing backup launchers; pass callbacks into `ThemeMarketplaceScreen`; status line reuses the `backupStatus` pattern (a `themeStatus` state).

### Data model
- None (themes already persisted by `CustomThemeManager`). No permissions (SAF only).

### Implementation plan
1. `ThemeShareManager` + unit test for round-trip export→import.
2. Wire launchers in `MainActivity`.
3. Add Share/Import UI in `ThemeMarketplaceScreen`.
4. Manual test: share to WhatsApp, import on same device, verify theme appears and is selectable.

---

## F3 — Password Vault UI + Suggestion-Strip Autofill

**Value prop:** "Generate, store, and autofill strong passwords — the natural companion to OTP autofill."

### Files
- **Create** `app/src/main/java/com/tasp/keyboard/security/PasswordVaultCrypto.kt`
  - Keystore-backed AES-GCM: `AndroidKeyStore` alias `tasp_vault_key` (256-bit AES), 12-byte IV prepended to ciphertext; `fun encrypt(plain: String): ByteArray`, `fun decrypt(blob: ByteArray): String?`. Follows the existing `crypto/` package patterns. On decrypt failure return `null` (device restored / key lost) — never crash.
- **Modify** `app/src/main/java/com/tasp/keyboard/security/PasswordManager.kt`
  - **Persist** (currently in-memory only!): on `savePassword`/`removePassword`, write `filesDir/password_vault.json` as `{"entries":[{"service":...,"username":...,"cipher":base64,"createdAt":...,"useCount":...}]}`; load in constructor. **Never log** service/username/password values.
  - Add `fun updatePassword(service, username, password)`, `fun listEntries(): List<StoredPassword>` (decrypt lazily, cache in memory), `fun recordUse(service)`.
- **Create** `app/src/main/java/com/tasp/keyboard/ui/screens/PasswordVaultScreen.kt`
  - `@Composable fun PasswordVaultScreen(onBack: () -> Unit)`:
    - `TaspHeroHeader(title = "Password vault", subtitle = "Encrypted on this device")`.
    - List of `PremiumListItem` (service + username, trailing chevron) → detail dialog: username field, password field with `PremiumButton(text = "Generate", fullWidth = false)` + strength meter (5 segments from `passwordStrength()`), Save/Cancel (`Row { Button(weight(1f)); Button(weight(1f)) }`).
    - Delete via `PremiumOutlinedButton`.
    - Empty state: `TaspEmptyState` with "Add your first password".
- **Modify** `app/src/main/java/com/tasp/keyboard/suggest/Trie.kt`
  - `SuggestionKind` += `PASSWORD`.
- **Modify** `app/src/main/java/com/tasp/keyboard/ime/TaspIME.kt`
  - In `staticSuggestionsFor(info)`: if `isPasswordField(info)` (existing helper) and vault non-empty, map up to 3 entries to `Suggestion(word = entry.password, frequency = entry.useCount, exact = false, label = entry.service, kind = SuggestionKind.PASSWORD)`. On tap, `commitSuggestion` commits and calls `recordUse`. **No `Log.*` of any vault value anywhere.**
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/MainActivity.kt` — `"vault" -> PasswordVaultScreen(onBack = { activeScreen.value = "settings" })`.
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/screens/MainSettingsScreen.kt` — `PremiumFeatureRow(title = "Password vault", description = "Generate and autofill strong passwords.", isAvailable = true)` + click → `onOpenVault`.

### Data model
- `filesDir/password_vault.json` (AES-GCM encrypted values; service names in clear for lookup). No new permissions (Keystore needs none).

### Implementation plan
1. `PasswordVaultCrypto` + round-trip test.
2. Persistence in `PasswordManager` (keep existing API; migrate in-memory map from file on load).
3. `PasswordVaultScreen` (list + add/edit dialog + generate + strength).
4. Strip autofill hook in `TaspIME` (password fields only).
5. Wire `MainActivity` + settings row.
6. Audit: grep for `Log.` in touched files — zero vault/clipboard content logged.

---

## F4 — Key Remapping (user-editable key labels)

**Value prop:** "Make any key do what you want — swap QWERTY↔DVORAK, put your emoji key where you like it."

### Files
- **Create** `app/src/main/java/com/tasp/keyboard/layout/KeyRemapStore.kt`
  - `class KeyRemapStore private constructor(file: File, private val remaps: MutableMap<String, String>)` with `companion object { fun load(context: Context) }` (JSON file `filesDir/key_remap.json`, pattern of `ClipboardHistoryStore`).
  - Key format: `"$mode:$rowIndex:$colIndex"` (e.g. `LETTERS:0:3` = the `e` key).
  - API: `fun resolve(mode: KeyboardMode, row: Int, col: Int, defaultChar: Char): Char`, `fun set(mode, row, col, char: Char)`, `fun clear(mode, row, col)`, `fun resetAll()`, `fun count(): Int`. Persist on every mutation (`writeTextSafely`).
- **Create** `app/src/main/java/com/tasp/keyboard/ui/screens/KeyRemapScreen.kt`
  - `@Composable fun KeyRemapScreen(onBack: () -> Unit)`:
    - Mode tabs (LETTERS / SYMBOLS_1 / SYMBOLS_2) via `KeyboardLayouts.rowsFor(mode)`.
    - Grid of keys drawn as `Row { Box(Modifier.weight(1f)) }` per row (weights — no fullWidth-in-Row violation); remapped keys show a small `Accent` dot badge.
    - Tap a key → `AlertDialog` with a compact char grid (all letters/digits/symbols for that mode + "Reset" option) → `KeyRemapStore.set(...)`.
    - Footer: `PremiumOutlinedButton(text = "Reset all remaps", fullWidth = true)`.
- **Modify** `app/src/main/java/com/tasp/keyboard/ime/KeyboardView.kt`
  - Hold `private var remapStore: KeyRemapStore` (loaded in `applyPreferences()`); in `handleTap(x, y)` after resolving the key position, dispatch `onKey(remapStore.resolve(mode, row, col, defaultChar))` instead of the raw char.
- **Modify** `app/src/main/java/com/tasp/keyboard/ime/KeyboardRenderer.kt`
  - Accept an optional `remapLabel: (row: Int, col: Int) -> String?` so remapped keys render their new label (fallback to default).
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/MainActivity.kt` — `"remap" -> KeyRemapScreen(onBack = { activeScreen.value = "settings" })`.
- **Modify** `app/src/main/java/com/tasp/keyboard/ui/screens/MainSettingsScreen.kt` — `PremiumFeatureRow(title = "Key remapping", description = "Customize what each key types.", isAvailable = true)` + click.

### Data model
- `filesDir/key_remap.json`: `{"LETTERS:0:3":"d", ...}`. No new permissions.

### Implementation plan
1. `KeyRemapStore` + unit tests (resolve/set/clear/reset, JSON round-trip, corrupt file → empty map).
2. `KeyRemapScreen` (grid + char-picker dialog + reset).
3. Hook `KeyboardView.handleTap` + `KeyboardRenderer` label override.
4. Wire `MainActivity` + settings row.
5. Manual test: remap `e→d`, type in any app, verify output and rendered label; verify gesture typing still uses the *physical* layout (remap applies to taps only — document this in the screen subtitle).

---

## Cross-feature notes for the coder

- **Order of implementation:** F1 → F2 → F3 → F4 (each is a self-contained diff; none depends on another).
- **Every new screen** must use `TaspTheme` tokens only (no `Color.White`/`Color(0xFF...)` literals for text), read prefs via lambdas (`read = { ... }`) so toggles stay live, and pass `contentDescription` on icon-only buttons.
- **Every new `Row` with buttons** uses `Modifier.weight(1f)` per button; `fullWidth = true` only for standalone buttons.
- **Logging:** `Log.*` calls in `ime/` and `security/` must never include typed text, clipboard content, passwords, or pairing codes.
- **minSdk 26:** nothing in these specs requires > API 26; if a coder reaches for `TextClock`, `Spline`, or `Canvas.drawRoundRect` variants, guard with `Build.VERSION.SDK_INT`.
- **Premium:** all four features ship free (they are retention/differentiation features). If the product team wants to gate F3/F4 later, add the feature id to `PremiumSubscriptionManager` tiers and flip `isAvailable` — the `PremiumFeatureRow` lock icon already handles the UI.
