package com.tasp.keyboard.theme

import android.content.Context

/**
 * Dark Mode Auto-Switch - automatically switch keyboard theme based on time or system setting.
 */
class DarkModeManager(private val context: Context) {

    private var autoDarkModeEnabled = false
    private var darkModeStartHour = 20 // 8 PM
    private var darkModeEndHour = 7 // 7 AM
    private var followSystemTheme = true

    fun isAutoDarkModeEnabled(): Boolean = autoDarkModeEnabled
    fun setAutoDarkModeEnabled(enabled: Boolean) { autoDarkModeEnabled = enabled }

    fun getDarkModeStartHour(): Int = darkModeStartHour
    fun setDarkModeStartHour(hour: Int) { darkModeStartHour = hour }

    fun getDarkModeEndHour(): Int = darkModeEndHour
    fun setDarkModeEndHour(hour: Int) { darkModeEndHour = hour }

    fun isFollowSystemTheme(): Boolean = followSystemTheme
    fun setFollowSystemTheme(follow: Boolean) { followSystemTheme = follow }

    /**
     * Determine if dark mode should be active based on current time.
     */
    fun shouldUseDarkMode(currentHour: Int): Boolean {
        if (!autoDarkModeEnabled) return false
        if (currentHour >= darkModeStartHour || currentHour < darkModeEndHour) {
            return true
        }
        return false
    }

    companion object {
        @Volatile
        private var instance: DarkModeManager? = null

        fun getInstance(context: Context): DarkModeManager {
            return instance ?: synchronized(this) {
                instance ?: DarkModeManager(context).also { instance = it }
            }
        }
    }
}
