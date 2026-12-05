package com.tasp.keyboard.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.tasp.keyboard.premium.BillingManager
import com.tasp.keyboard.premium.LicenseSecurity
import com.tasp.keyboard.theme.TaspPreferences
import com.tasp.keyboard.ui.design.TaspTokens
import com.tasp.keyboard.ui.navigation.TaspBottomNav
import com.tasp.keyboard.ui.navigation.TaspRoutes
import com.tasp.keyboard.ui.screens.ClipboardScreen
import com.tasp.keyboard.ui.screens.HomeScreen
import com.tasp.keyboard.ui.screens.PairingScreen
import com.tasp.keyboard.ui.screens.ProScreen
import com.tasp.keyboard.ui.screens.SettingsScreen
import com.tasp.keyboard.ui.screens.SetupScreen
import com.tasp.keyboard.ui.splash.TaspSplashScreen
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val imeEnabledState = mutableStateOf(false)
    private val imeSelectedState = mutableStateOf(false)

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshImeState()
    }
    private val imeChangedReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) = refreshImeState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshImeState()
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS), false, settingsObserver
        )
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, settingsObserver
        )
        registerReceiver(imeChangedReceiver, IntentFilter(Intent.ACTION_INPUT_METHOD_CHANGED))

        setContent {
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = TaspTokens.Accent,
                    background = TaspTokens.Background,
                    surface = TaspTokens.Surface,
                    onPrimary = Color.White,
                    onBackground = TaspTokens.Label,
                    onSurface = TaspTokens.Label
                )
            ) {
                val ctx = this@MainActivity
                val billing = remember {
                    BillingManager(ctx) { }.also { it.start() }
                }
                var showSplash by remember { mutableStateOf(true) }
                var route by remember { mutableStateOf(TaspRoutes.HOME) }
                val imeEnabled by imeEnabledState
                val imeSelected by imeSelectedState
                var isPro by remember {
                    mutableStateOf(LicenseSecurity.isPro(ctx) || TaspPreferences.isProUnlocked(ctx))
                }

                var numberRow by remember { mutableStateOf(TaspPreferences.isNumberRowEnabled(ctx)) }
                var glide by remember { mutableStateOf(TaspPreferences.isGlideTypingEnabled(ctx)) }
                var glideTrail by remember { mutableStateOf(TaspPreferences.isGlideTrailEnabled(ctx)) }
                var swipeDelete by remember { mutableStateOf(TaspPreferences.isSwipeDeleteEnabled(ctx)) }
                var haptics by remember { mutableStateOf(TaspPreferences.isHapticsEnabled(ctx)) }
                var sound by remember { mutableStateOf(TaspPreferences.isSoundEnabled(ctx)) }
                var autocorrect by remember { mutableStateOf(TaspPreferences.isAutocorrectEnabled(ctx)) }
                var suggestions by remember { mutableStateOf(TaspPreferences.isSuggestionsEnabled(ctx)) }
                var largeKeys by remember { mutableStateOf(TaspPreferences.isLargeKeysEnabled(ctx)) }
                var learnWords by remember { mutableStateOf(TaspPreferences.isLearnWordsEnabled(ctx)) }
                var localAi by remember { mutableStateOf(TaspPreferences.isLocalAiEnabled(ctx)) }
                var heightScale by remember { mutableStateOf(TaspPreferences.keyboardHeightScale(ctx)) }
                var layoutTick by remember { mutableStateOf(0) }
                fun heightLabelOf(s: Float) = when {
                    s < 0.95f -> "Compact"
                    s < 1.15f -> "Normal"
                    s < 1.35f -> "Tall"
                    else -> "Extra tall"
                }
                var languageId by remember { mutableStateOf(TaspPreferences.languageId(ctx)) }
                val languages = remember { com.tasp.keyboard.layout.Languages.all(ctx) }

                LaunchedEffect(route) {
                    isPro = LicenseSecurity.isPro(ctx) || TaspPreferences.isProUnlocked(ctx)
                    refreshImeState()
                    while (route == TaspRoutes.SETUP || route == TaspRoutes.HOME) {
                        refreshImeState()
                        delay(800)
                    }
                }

                if (showSplash) {
                    TaspSplashScreen { showSplash = false }
                } else Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxSize()) {
                when (route) {
                    TaspRoutes.HOME -> HomeScreen(
                        imeEnabled = imeEnabled,
                        imeSelected = imeSelected,
                        onOpenSetup = { route = TaspRoutes.SETUP },
                        onOpenSystemImeSettings = { openImeSettings() },
                        onOpenSettings = { route = TaspRoutes.SETTINGS },
                        onOpenClipboard = { route = TaspRoutes.CLIPBOARD },
                        onOpenPairing = { route = TaspRoutes.PAIRING },
                        onOpenPro = { route = TaspRoutes.PRO }
                    )
                    TaspRoutes.SETUP -> SetupScreen(
                        imeEnabled = imeEnabled,
                        imeSelected = imeSelected,
                        onBack = { route = TaspRoutes.HOME },
                        onOpenImeSettings = { openImeSettings() },
                        onOpenInputPicker = { openInputPicker() }
                    )
                    TaspRoutes.SETTINGS -> SettingsScreen(
                        onBack = { route = TaspRoutes.HOME },
                        numberRow = numberRow,
                        onNumberRow = {
                            numberRow = it
                            TaspPreferences.setNumberRowEnabled(ctx, it)
                        },
                        glide = glide,
                        onGlide = {
                            glide = it
                            TaspPreferences.setGlideTypingEnabled(ctx, it)
                        },
                        glideTrail = glideTrail,
                        onGlideTrail = {
                            glideTrail = it
                            TaspPreferences.setGlideTrailEnabled(ctx, it)
                        },
                        swipeDelete = swipeDelete,
                        onSwipeDelete = {
                            swipeDelete = it
                            TaspPreferences.setSwipeDeleteEnabled(ctx, it)
                        },
                        haptics = haptics,
                        onHaptics = {
                            haptics = it
                            TaspPreferences.setHapticsEnabled(ctx, it)
                        },
                        sound = sound,
                        onSound = {
                            sound = it
                            TaspPreferences.setSoundEnabled(ctx, it)
                        },
                        autocorrect = autocorrect,
                        onAutocorrect = {
                            autocorrect = it
                            TaspPreferences.setAutocorrectEnabled(ctx, it)
                        },
                        suggestions = suggestions,
                        onSuggestions = {
                            suggestions = it
                            TaspPreferences.setSuggestionsEnabled(ctx, it)
                        },
                        largeKeys = largeKeys,
                        onLargeKeys = {
                            largeKeys = it
                            TaspPreferences.setLargeKeysEnabled(ctx, it)
                        },
                        heightLabel = heightLabelOf(heightScale),
                        onCycleHeight = {
                            val next = when {
                                heightScale < 0.95f -> 1.0f
                                heightScale < 1.15f -> 1.25f
                                heightScale < 1.35f -> 1.45f
                                else -> 0.85f
                            }
                            heightScale = next
                            TaspPreferences.setKeyboardHeightScale(ctx, next)
                        },
                        oneHandLabel = run {
                            layoutTick
                            when {
                                !TaspPreferences.isOneHandedEnabled(ctx) -> "Off"
                                TaspPreferences.isOneHandedLeft(ctx) -> "Left"
                                else -> "Right"
                            }
                        },
                        onCycleOneHand = {
                            TaspPreferences.cycleOneHanded(ctx)
                            layoutTick++
                        },
                        onOpenExpansions = { route = TaspRoutes.EXPANSIONS },
                        floating = com.tasp.keyboard.theme.TaspPreferences.isFloatingEnabled(ctx),
                        onFloating = { com.tasp.keyboard.theme.TaspPreferences.setFloatingEnabled(ctx, it) },
                        doubleSpace = com.tasp.keyboard.theme.TaspPreferences.isDoubleSpacePeriodEnabled(ctx),
                        onDoubleSpace = { com.tasp.keyboard.theme.TaspPreferences.setDoubleSpacePeriodEnabled(ctx, it) },
                        learnWords = learnWords,
                        onLearnWords = { TaspPreferences.setLearnWordsEnabled(ctx, it); learnWords = it },
                        localAi = localAi,
                        onLocalAi = { TaspPreferences.setLocalAiEnabled(ctx, it); localAi = it },
                        microLmLabel = com.tasp.keyboard.ai.MicroLm.describeTier(ctx),
                        languageLabel = languages.find { it.id == languageId }?.displayName ?: languageId,
                        onCycleLanguage = {
                            if (languages.isEmpty()) return@SettingsScreen
                            val idx = languages.indexOfFirst { it.id == languageId }.let { if (it < 0) 0 else it }
                            val next = languages[(idx + 1) % languages.size]
                            languageId = next.id
                            TaspPreferences.setLanguageId(ctx, next.id)
                            com.tasp.keyboard.suggest.PredictionService.loadLanguage(ctx, next.id)
                        }
                    )
                    TaspRoutes.CLIPBOARD -> ClipboardScreen()
                    TaspRoutes.PAIRING -> PairingScreen(onBack = { route = TaspRoutes.HOME })
                    TaspRoutes.EXPANSIONS -> com.tasp.keyboard.ui.screens.ExpansionsScreen(onBack = { route = TaspRoutes.SETTINGS })
                    TaspRoutes.PRO -> ProScreen(
                        onBack = { route = TaspRoutes.HOME },
                        billing = billing,
                        isPro = isPro,
                        onProChanged = {
                            isPro = LicenseSecurity.isPro(ctx) || TaspPreferences.isProUnlocked(ctx)
                        }
                    )
                }
                    }
                    // Global navigation — every primary screen
                    if (route != TaspRoutes.SETUP) {
                        TaspBottomNav(current = route) { route = it }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshImeState()
    }

    override fun onDestroy() {
        runCatching { contentResolver.unregisterContentObserver(settingsObserver) }
        runCatching { unregisterReceiver(imeChangedReceiver) }
        super.onDestroy()
    }

    private fun refreshImeState() {
        imeEnabledState.value = isImeEnabled()
        imeSelectedState.value = isImeSelected()
    }

    private fun isImeEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_INPUT_METHODS) ?: ""
        return enabled.split(':').any { it.contains(packageName) }
    }

    private fun isImeSelected(): Boolean {
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        return current.contains(packageName)
    }

    private fun openImeSettings() {
        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openInputPicker() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.showInputMethodPicker()
    }
}