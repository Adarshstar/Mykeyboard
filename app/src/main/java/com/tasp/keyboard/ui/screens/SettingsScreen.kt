package com.tasp.keyboard.ui.screens

import androidx.compose.runtime.Composable
import com.tasp.keyboard.ui.components.Card
import com.tasp.keyboard.ui.components.NavRow
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.Section
import com.tasp.keyboard.ui.components.SwitchRow

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    numberRow: Boolean, onNumberRow: (Boolean) -> Unit,
    glide: Boolean, onGlide: (Boolean) -> Unit,
    glideTrail: Boolean = true, onGlideTrail: (Boolean) -> Unit = {},
    swipeDelete: Boolean, onSwipeDelete: (Boolean) -> Unit,
    haptics: Boolean, onHaptics: (Boolean) -> Unit,
    sound: Boolean, onSound: (Boolean) -> Unit,
    autocorrect: Boolean, onAutocorrect: (Boolean) -> Unit,
    suggestions: Boolean, onSuggestions: (Boolean) -> Unit,
    largeKeys: Boolean, onLargeKeys: (Boolean) -> Unit,
    heightLabel: String = "Normal",
    onCycleHeight: () -> Unit = {},
    oneHandLabel: String = "Off",
    onCycleOneHand: () -> Unit = {},
    languageLabel: String = "English",
    onCycleLanguage: () -> Unit = {},
    onOpenExpansions: () -> Unit = {},
    floating: Boolean = false,
    onFloating: (Boolean) -> Unit = {},
    doubleSpace: Boolean = true,
    onDoubleSpace: (Boolean) -> Unit = {},
    learnWords: Boolean = true,
    onLearnWords: (Boolean) -> Unit = {},
    localAi: Boolean = true,
    onLocalAi: (Boolean) -> Unit = {},
    microLmLabel: String = "Micro-LM"
) {
    ScreenScaffold(
        title = "Settings",
        subtitle = "Typing toggles apply live · layout on next open",
        onBack = onBack
    ) {
        Section("Language")
        Card {
            NavRow("Dictionary language", languageLabel, onClick = onCycleLanguage)
        }

        Section("Layout")
        Card {
            SwitchRow("Number row", "Digits above letters", numberRow, onNumberRow)
            SwitchRow("Large keys", "Bigger hit targets", largeKeys, onLargeKeys)
            NavRow("Keyboard height", heightLabel, onClick = onCycleHeight)
            NavRow("One-handed mode", oneHandLabel, onClick = onCycleOneHand)
            SwitchRow("Floating keyboard", "Compact panel with drag handle", floating, onFloating)
        }

        Section("Typing")
        Card {
            SwitchRow("Glide typing", "Slide across keys to type", glide, onGlide)
            SwitchRow("Glide trail", "Show path while sliding", glideTrail, onGlideTrail)
            SwitchRow("Swipe delete", "Swipe ⌫ left to delete word", swipeDelete, onSwipeDelete)
            SwitchRow("Autocorrect", "Fix nearby typos on space", autocorrect, onAutocorrect)
            SwitchRow("Suggestions", "Word strip above the keys", suggestions, onSuggestions)
            SwitchRow("Double-space period", "Space Space inserts .", doubleSpace, onDoubleSpace)
            SwitchRow("Learn new words", "Improve suggestions from your typing", learnWords, onLearnWords)
            NavRow("Device AI tier", microLmLabel, onClick = {})
            SwitchRow("Local AI (Micro-LM)", "Tiny on-device model · auto weak/mid/strong · no cloud weights", localAi, onLocalAi)
        }

        Section("Feedback")
        Card {
            SwitchRow("Haptics", "Vibrate lightly on key press", haptics, onHaptics)
            SwitchRow("Key sound", "System click on key press", sound, onSound)
        }

        Section("Voice")
        Card {
            NavRow(
                "Voice grammar",
                "Say: period · new line · delete last word · change X to Y",
                onClick = { /* reference only — mic is on the keyboard toolbar */ }
            )
        }

        Section("Shorthand")
        Card {
            NavRow(
                "Text expansion",
                "ty → Thank you · omw · btw — plus your own",
                onClick = onOpenExpansions
            )
        }
    }
}
