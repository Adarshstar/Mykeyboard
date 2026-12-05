# Mykeyboard

**Mykeyboard** is an Android keyboard (IME) focused on a **Clipboard Vault** that keeps multiple clips, supports multi-select paste, and can sync with **nearby paired devices**. It also includes text expansions, learning suggestions, glide typing, voice input, and adjustable key size / one-handed / floating modes.

> Status: active development (v1.x). Core typing and vault work; cross-network cloud relay is optional / evolving. Feedback welcome.

---

## Highlights

| Area | What you get |
|------|----------------|
| **Clipboard Vault** | Multi-item history, pin, kind detection (text / link / email / phone / OTP), multi-select copy |
| **Nearby device sync** | Pair devices and share clips over local transport when sync is running |
| **Typing** | Suggestions, autocorrect-style fixes, personal learning, glide typing, number row |
| **Power tools** | Text expansions, voice input, undo, emoji panel |
| **Comfort** | Customizable key height, large keys, one-handed mode, floating keyboard, strong hit targets |
| **Companion app** | Setup, settings, vault, pairing, expansions, Pro surface |

---

## UI Screenshots

_Add your screenshots here (drag & drop into `docs/screenshots/` and link them)._

### Keyboard
<!-- ![Keyboard main](docs/screenshots/keyboard-main.png) -->
```
docs/screenshots/keyboard-main.png
docs/screenshots/keyboard-suggestions.png
docs/screenshots/keyboard-emoji.png
```

### Companion app
<!-- ![Home](docs/screenshots/app-home.png) -->
```
docs/screenshots/app-home.png
docs/screenshots/app-setup.png
docs/screenshots/app-vault.png
docs/screenshots/app-settings.png
```

### Clipboard & pairing
```
docs/screenshots/clipboard-vault.png
docs/screenshots/pairing.png
```

---

## Setup & build

### Requirements

- Android Studio **Ladybug+** (or recent stable) / JDK **17+**
- Android SDK with **API 37** platform (or adjust `compileSdk` in Gradle)
- Device or emulator **API 26+**

### 1. Clone

```bash
git clone https://github.com/Adarshstar/Mykeyboard.git
cd Mykeyboard
```

### 2. Local config (required)

```bash
cp local.properties.example local.properties
# Edit local.properties → set sdk.dir to your Android SDK path
```

### 3. Optional secrets

This project builds **without** Firebase or paid API keys by default.

If you later add services, put keys only in **gitignored** files:

| File | Purpose |
|------|---------|
| `local.properties` | SDK path + optional `STITCH_API_KEY`, etc. |
| `keystore.properties` | Release signing passwords (never commit) |
| `google-services.json` | Firebase (only if you add it) |

### 4. Build

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Release (uses debug signing in CI until you configure a Play upload key):

```bash
./gradlew assembleRelease
```

### 5. Install & enable

1. Install the APK  
2. Open the app → Setup  
3. Enable the keyboard in system settings and select it as input method  

---

## Tech stack

- **Kotlin** + **Jetpack Compose** (companion UI)
- **Custom Canvas IME** (`InputMethodService`) for the keyboard surface
- **Coroutines** for async dictionary / sync work
- **Security Crypto** for trusted-device key material
- **Play Billing** library (Pro surface)
- **ZXing** + CameraX for pairing QR flows
- **Gradle** Kotlin DSL, R8 on release

Application ID in source: `com.tasp.keyboard` (internal package; repository name is **Mykeyboard**).

---

## Folder structure

```
Mykeyboard/
├── app/                    # Android application module
│   └── src/main/
│       ├── java/com/tasp/keyboard/
│       │   ├── ime/        # Keyboard view, IME service, hit testing
│       │   ├── suggest/    # Dictionary, trie, ranking, history
│       │   ├── clipboard/  # Vault, sync service, clip kinds
│       │   ├── pairing/    # Device trust, QR, codes
│       │   ├── transport/  # Local transport layer
│       │   ├── ui/         # Compose screens + navigation
│       │   └── ...
│       ├── assets/         # Dictionaries, layouts
│       └── res/            # Icons, values
├── design/                 # Design exports (icons, notes)
├── docs/                   # Extra docs + screenshot placeholders
├── relay-server/           # Optional relay experiments
├── desktop/                # Optional desktop companion experiments
├── .github/workflows/      # CI
├── README.md
├── SECURITY.md
└── local.properties.example
```

---

## Current status & looking for feedback

This is a **working v1-line keyboard** with a real IME, vault, and pairing hooks. Areas especially open to feedback:

- **UI/UX** of the companion app and keyboard chrome  
- **Clipboard sync** reliability and clarity (nearby vs future relay)  
- **Suggestion quality** and multilingual use  
- Accessibility and OEM quirks  

Please open a **GitHub Issue** for bugs or design ideas. PRs are welcome once an issue describes the change.

---

## License

Add a `LICENSE` file before wide distribution (for example Apache-2.0). Until then, © the repository owner; all rights reserved unless stated otherwise.

---

## Disclaimer

Cross-device clipboard features handle sensitive data. Review pairing and network behavior before production use. No warranty.
