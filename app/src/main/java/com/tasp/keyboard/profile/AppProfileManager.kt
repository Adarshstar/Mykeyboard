package com.tasp.keyboard.profile

import android.content.Context

/**
 * App-Specific Profiles - different keyboard behavior per app.
 *
 * Configure different themes, autocorrect strictness, suggestions, and
 * behavior for different apps (WhatsApp vs Email vs Browser vs Notes).
 */
data class AppProfile(
    val packageName: String,
    val appName: String,
    val themeId: String = "dark",
    val autocorrectStrictness: Float = 0.5f, // 0.0 = loose, 1.0 = strict
    val suggestionsEnabled: Boolean = true,
    val smartComposeEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val numberRowEnabled: Boolean = false
)

class AppProfileManager(private val context: Context) {

    private val profiles = mutableMapOf<String, AppProfile>()

    /**
     * Get the profile for an app, falling back to defaults.
     */
    fun getProfile(packageName: String): AppProfile {
        return profiles[packageName] ?: AppProfile(packageName = packageName, appName = packageName)
    }

    /**
     * Set or update a profile for an app.
     */
    fun setProfile(profile: AppProfile) {
        profiles[profile.packageName] = profile
    }

    /**
     * Remove a profile for an app.
     */
    fun removeProfile(packageName: String) {
        profiles.remove(packageName)
    }

    /**
     * List all app profiles.
     */
    fun listProfiles(): List<AppProfile> = profiles.values.toList()

    /**
     * Detect the current foreground app's package name.
     */
    fun detectCurrentApp(): String {
        // Would use ActivityManager or UsageStatsManager in real implementation
        return "unknown"
    }

    companion object {
        @Volatile
        private var instance: AppProfileManager? = null

        fun getInstance(context: Context): AppProfileManager {
            return instance ?: synchronized(this) {
                instance ?: AppProfileManager(context).also { instance = it }
            }
        }
    }
}
