package com.tasp.keyboard.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object TaspPreferences {
    private const val PREFS_NAME = "tasp_prefs_secure"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_THEME = "theme_id"
    private const val KEY_LANGUAGE = "language_id"
    private const val KEY_CLOUD_RELAY_ENABLED = "cloud_relay_enabled"
    private const val KEY_CLOUD_RELAY_URL = "cloud_relay_url"
    private const val KEY_CONTINUE_TYPING_ENABLED = "continue_typing_enabled"
    private const val KEY_AUTO_START = "auto_start_enabled"
    private const val KEY_FIRST_LAUNCH = "first_launch"
    private const val KEY_STATS_TRACKING = "stats_tracking_enabled"
    private const val KEY_LEARN_WORDS = "learn_words_enabled"
    private const val KEY_OTP_AUTOFILL = "otp_autofill_enabled"
    private const val KEY_TEXT_EXPANSION = "text_expansion_enabled"
    private const val KEY_PRO_UNLOCKED = "pro_unlocked"
    private const val KEY_LOCAL_AI = "local_ai_enabled"

    @Volatile private var cachedPrefs: SharedPreferences? = null

    /** Cached — EncryptedSharedPreferences.create is expensive (100ms+). */
    private fun prefs(context: Context): SharedPreferences {
        cachedPrefs?.let { return it }
        synchronized(this) {
            cachedPrefs?.let { return it }
            val created = try {
                val masterKey = MasterKey.Builder(context.applicationContext)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build()
                EncryptedSharedPreferences.create(
                    context.applicationContext,
                    PREFS_NAME,
                    masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
                )
            } catch (_: Exception) {
                context.applicationContext.getSharedPreferences(PREFS_NAME + "_fallback", Context.MODE_PRIVATE)
            }
            cachedPrefs = created
            return created
        }
    }

    /** IME listens so Settings toggles apply without killing the input process. */
    fun registerChangeListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        runCatching { prefs(context).registerOnSharedPreferenceChangeListener(listener) }
    }

    fun unregisterChangeListener(context: Context, listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        runCatching { prefs(context).unregisterOnSharedPreferenceChangeListener(listener) }
    }

    fun isHapticsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_HAPTICS, true)
    fun setHapticsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_HAPTICS, enabled).apply()

    fun isSoundEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SOUND, false)
    fun setSoundEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SOUND, enabled).apply()

    fun themeId(context: Context): String = prefs(context).getString(KEY_THEME, "light") ?: "light"
    fun setThemeId(context: Context, id: String) =
        prefs(context).edit().putString(KEY_THEME, id).apply()

    fun languageId(context: Context): String = prefs(context).getString(KEY_LANGUAGE, "english") ?: "english"
    fun setLanguageId(context: Context, id: String) =
        prefs(context).edit().putString(KEY_LANGUAGE, id).apply()

    fun isCloudRelayEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_CLOUD_RELAY_ENABLED, false)
    fun setCloudRelayEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_CLOUD_RELAY_ENABLED, enabled).apply()

    fun cloudRelayUrl(context: Context): String = prefs(context).getString(KEY_CLOUD_RELAY_URL, "") ?: ""
    fun setCloudRelayUrl(context: Context, url: String) =
        prefs(context).edit().putString(KEY_CLOUD_RELAY_URL, url).apply()

    fun isContinueTypingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CONTINUE_TYPING_ENABLED, false)
    fun setContinueTypingEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_CONTINUE_TYPING_ENABLED, enabled).apply()

    fun isAutoStartEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_START, true)
    fun setAutoStartEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_AUTO_START, enabled).apply()

    fun isFirstLaunch(context: Context): Boolean = prefs(context).getBoolean(KEY_FIRST_LAUNCH, true)
    fun setFirstLaunchDone(context: Context) =
        prefs(context).edit().putBoolean(KEY_FIRST_LAUNCH, false).apply()

    fun isStatsTrackingEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_STATS_TRACKING, true)
    fun setStatsTrackingEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_STATS_TRACKING, enabled).apply()

    fun isLearnWordsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LEARN_WORDS, true)
    fun setLearnWordsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_LEARN_WORDS, enabled).apply()

    fun isOtpAutofillEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_OTP_AUTOFILL, true)
    fun setOtpAutofillEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_OTP_AUTOFILL, enabled).apply()

    fun isTextExpansionEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_TEXT_EXPANSION, true)
    fun setTextExpansionEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_TEXT_EXPANSION, enabled).apply()

    fun isProUnlocked(context: Context): Boolean = prefs(context).getBoolean(KEY_PRO_UNLOCKED, false)
    fun setProUnlocked(context: Context, unlocked: Boolean) =
        prefs(context).edit().putBoolean(KEY_PRO_UNLOCKED, unlocked).apply()



    private const val KEY_GLIDE_TYPING = "glide_typing_enabled"
    private const val KEY_NUMBER_ROW = "number_row_enabled"
    private const val KEY_SWIPE_DELETE = "swipe_delete_enabled"

    fun isGlideTypingEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_GLIDE_TYPING, false)
    fun setGlideTypingEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_GLIDE_TYPING, enabled).apply()

    fun isNumberRowEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_NUMBER_ROW, true)
    fun setNumberRowEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()

    fun isSwipeDeleteEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SWIPE_DELETE, true)
    fun setSwipeDeleteEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SWIPE_DELETE, enabled).apply()


    private const val KEY_AI_COMPLETION = "ai_completion_enabled"
    private const val KEY_VOICE_DICTATION = "voice_dictation_enabled"
    private const val KEY_VOICE_COMMANDS = "voice_commands_enabled"
    private const val KEY_FOCUS_MODE = "focus_mode_enabled"
    private const val KEY_ANIMATIONS = "animations_enabled"
    private const val KEY_TRANSLATION = "translation_enabled"
    private const val KEY_LARGE_KEYS = "large_keys_enabled"
    private const val KEY_HIGH_CONTRAST = "high_contrast_enabled"
    private const val KEY_SMART_REPLY = "smart_reply_enabled"

    fun isAiCompletionEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AI_COMPLETION, false)
    fun setAiCompletionEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_AI_COMPLETION, enabled).apply()

    fun isVoiceDictationEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_VOICE_DICTATION, false)
    fun setVoiceDictationEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_VOICE_DICTATION, enabled).apply()

    fun isVoiceCommandsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_VOICE_COMMANDS, false)
    fun setVoiceCommandsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_VOICE_COMMANDS, enabled).apply()

    fun isFocusModeEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_FOCUS_MODE, false)
    fun setFocusModeEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_FOCUS_MODE, enabled).apply()

    fun isAnimationsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ANIMATIONS, true)
    fun setAnimationsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_ANIMATIONS, enabled).apply()

    fun isTranslationEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_TRANSLATION, false)
    fun setTranslationEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_TRANSLATION, enabled).apply()

    fun isLargeKeysEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LARGE_KEYS, false)
    fun setLargeKeysEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_LARGE_KEYS, enabled).apply()

    fun isHighContrastEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_HIGH_CONTRAST, false)
    fun setHighContrastEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_HIGH_CONTRAST, enabled).apply()

    fun isSmartReplyEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SMART_REPLY, false)
    fun setSmartReplyEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SMART_REPLY, enabled).apply()


    private const val KEY_GLIDE_TRAIL = "glide_trail_enabled"
    private const val KEY_GLIDE_AUTO_SPACE = "glide_auto_space"
    private const val KEY_GESTURES_MASTER = "gestures_master_enabled"

    fun isGlideTrailEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_GLIDE_TRAIL, true)
    fun setGlideTrailEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_GLIDE_TRAIL, enabled).apply()

    fun isGlideAutoSpaceEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_GLIDE_AUTO_SPACE, true)
    fun setGlideAutoSpaceEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_GLIDE_AUTO_SPACE, enabled).apply()

    fun isGesturesMasterEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_GESTURES_MASTER, true)
    fun setGesturesMasterEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_GESTURES_MASTER, enabled).apply()

    fun isGestureTypeEnabled(context: Context, type: String): Boolean =
        prefs(context).getBoolean("gesture_" + type, true)
    fun setGestureTypeEnabled(context: Context, type: String, enabled: Boolean) =
        prefs(context).edit().putBoolean("gesture_" + type, enabled).apply()


    private const val KEY_VAULT_LOCK = "vault_biometric_lock"

    fun isVaultLockEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_VAULT_LOCK, false)
    fun setVaultLockEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_VAULT_LOCK, enabled).apply()


    private const val KEY_AUTOCORRECT = "autocorrect_enabled"
    private const val KEY_DOUBLE_SPACE_PERIOD = "double_space_period"
    private const val KEY_KEYBOARD_HEIGHT = "keyboard_height_scale"
    private const val KEY_FLOATING = "floating_keyboard"
    private const val KEY_ONE_HANDED = "one_handed_enabled"
    private const val KEY_ONE_HANDED_LEFT = "one_handed_left"

    fun isAutocorrectEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTOCORRECT, true)
    fun setAutocorrectEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_AUTOCORRECT, enabled).apply()

    fun isDoubleSpacePeriodEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_DOUBLE_SPACE_PERIOD, true)
    fun setDoubleSpacePeriodEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_DOUBLE_SPACE_PERIOD, enabled).apply()

    /** 0.75 .. 1.35 relative keyboard height */
    fun keyboardHeightScale(context: Context): Float =
        prefs(context).getFloat(KEY_KEYBOARD_HEIGHT, 1.15f).coerceIn(0.85f, 1.55f)
    fun setKeyboardHeightScale(context: Context, scale: Float) =
        prefs(context).edit().putFloat(KEY_KEYBOARD_HEIGHT, scale.coerceIn(0.85f, 1.55f)).apply()

    fun isFloatingEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_FLOATING, false)
    fun setFloatingEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_FLOATING, enabled).apply()
    fun toggleFloating(context: Context): Boolean {
        val next = !isFloatingEnabled(context)
        setFloatingEnabled(context, next)
        return next
    }

    fun isOneHandedEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ONE_HANDED, false)
    fun setOneHandedEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_ONE_HANDED, enabled).apply()

    /** true = left side, false = right side */
    fun isOneHandedLeft(context: Context): Boolean = prefs(context).getBoolean(KEY_ONE_HANDED_LEFT, false)
    fun setOneHandedLeft(context: Context, left: Boolean) =
        prefs(context).edit().putBoolean(KEY_ONE_HANDED_LEFT, left).apply()

    fun cycleOneHanded(context: Context) {
        val on = isOneHandedEnabled(context)
        val left = isOneHandedLeft(context)
        when {
            !on -> { setOneHandedEnabled(context, true); setOneHandedLeft(context, false) } // start right
            on && !left -> setOneHandedLeft(context, true) // switch to left
            else -> setOneHandedEnabled(context, false) // off
        }
    }

    fun isThemeKey(key: String?): Boolean = key == KEY_THEME

    fun addThemeChangeListener(
        context: Context,
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        prefs(context).registerOnSharedPreferenceChangeListener(listener)
    }

    fun removeThemeChangeListener(
        context: Context,
        listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener
    ) {
        prefs(context).unregisterOnSharedPreferenceChangeListener(listener)
    }

    
    private const val KEY_ANALYTICS = "analytics_opt_in"

    fun isAnalyticsOptIn(context: Context): Boolean = prefs(context).getBoolean(KEY_ANALYTICS, false)
    fun setAnalyticsOptIn(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_ANALYTICS, enabled).apply()

    private const val KEY_SUGGESTIONS = "suggestions_enabled"
    private const val KEY_NEXT_WORD = "next_word_prediction"
    private const val KEY_CLIPBOARD_SYNC = "clipboard_sync_enabled"

    fun isSuggestionsEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_SUGGESTIONS, true)
    fun isLocalAiEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_LOCAL_AI, true)
    fun setLocalAiEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_LOCAL_AI, enabled).apply()
    fun setSuggestionsEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_SUGGESTIONS, enabled).apply()

    fun isNextWordPredictionEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_NEXT_WORD, true)
    fun setNextWordPredictionEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_NEXT_WORD, enabled).apply()

    fun isClipboardSyncEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_CLIPBOARD_SYNC, true)
    fun setClipboardSyncEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit().putBoolean(KEY_CLIPBOARD_SYNC, enabled).apply()
}

