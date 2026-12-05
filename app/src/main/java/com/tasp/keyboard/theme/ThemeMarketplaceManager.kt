package com.tasp.keyboard.theme

import android.content.Context

/**
 * Theme Marketplace - browse, download, and share custom keyboard themes.
 *
 * Users can discover community themes, preview them, download, and share
 * their own theme creations. All themes are JSON-based for easy sharing.
 */
data class MarketplaceTheme(
    val id: String,
    val name: String,
    val author: String,
    val description: String,
    val primaryColor: Int,
    val secondaryColor: Int,
    val textColor: Int,
    val accentColor: Int,
    val keyShape: String,
    val downloadCount: Int,
    val rating: Float,
    val isFree: Boolean,
    val priceInr: Int = 0,
    val previewImageUrl: String? = null,
    val themeJson: String? = null
)

class ThemeMarketplaceManager(private val context: Context) {

    private var marketplaceEnabled = true
    private var installedThemes = mutableSetOf<String>()
    private var favoriteThemes = mutableSetOf<String>()

    private val featuredThemes = listOf(
        MarketplaceTheme(
            id = "neon_cyber",
            name = "Neon Cyber",
            author = "TASP Team",
            description = "Neon glow theme with cyberpunk aesthetics",
            primaryColor = 0xFF00FFFF.toInt(),
            secondaryColor = 0xFF7B00FF.toInt(),
            textColor = 0xFF000000.toInt(),
            accentColor = 0xFFFF00FF.toInt(),
            keyShape = "SQUARE",
            downloadCount = 12500,
            rating = 4.8f,
            isFree = true
        ),
        MarketplaceTheme(
            id = "pastel_dreams",
            name = "Pastel Dreams",
            author = "KeyDesigner_99",
            description = "Soft pastel colors for gentle typing",
            primaryColor = 0xFFFFC8DD.toInt(),
            secondaryColor = 0xFFB388FF.toInt(),
            textColor = 0xFF37474F.toInt(),
            accentColor = 0xFF80DEEA.toInt(),
            keyShape = "SQUIRCLE",
            downloadCount = 8900,
            rating = 4.6f,
            isFree = true
        ),
        MarketplaceTheme(
            id = "dark_matrix",
            name = "Dark Matrix",
            author = "CodeWriter",
            description = "Green-on-black matrix inspired theme",
            primaryColor = 0xFF000000.toInt(),
            secondaryColor = 0xFF1A1A1A.toInt(),
            textColor = 0xFF00FF00.toInt(),
            accentColor = 0xFF00C853.toInt(),
            keyShape = "SQUARE",
            downloadCount = 15600,
            rating = 4.9f,
            isFree = true
        ),
        MarketplaceTheme(
            id = "sunset_beach",
            name = "Sunset Beach",
            author = "Traveler",
            description = "Warm sunset colors for evening typing",
            primaryColor = 0xFFFF6B00.toInt(),
            secondaryColor = 0xFFE85100.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFFF00.toInt(),
            keyShape = "PILLS",
            downloadCount = 7200,
            rating = 4.5f,
            isFree = true,
            priceInr = 29
        ),
        MarketplaceTheme(
            id = "royal_purple",
            name = "Royal Purple",
            author = "ThemeKing",
            description = "Elegant purple and gold theme",
            primaryColor = 0xFF6200EE.toInt(),
            secondaryColor = 0xFF3700B3.toInt(),
            textColor = 0xFFFFFFFF.toInt(),
            accentColor = 0xFFFFD600.toInt(),
            keyShape = "ROUNDED",
            downloadCount = 5400,
            rating = 4.7f,
            isFree = false,
            priceInr = 49
        )
    )

    fun isMarketplaceEnabled(): Boolean = marketplaceEnabled
    fun setMarketplaceEnabled(enabled: Boolean) { marketplaceEnabled = enabled }

    /**
     * Get all featured themes.
     */
    fun getFeaturedThemes(): List<MarketplaceTheme> = featuredThemes

    /**
     * Get theme by ID.
     */
    fun getTheme(id: String): MarketplaceTheme? =
        featuredThemes.find { it.id == id }

    /**
     * Check if a theme is installed.
     */
    fun isThemeInstalled(themeId: String): Boolean = installedThemes.contains(themeId)

    /**
     * Mark a theme as installed.
     */
    fun installTheme(themeId: String) {
        installedThemes.add(themeId)
    }

    /**
     * Check if a theme is favorited.
     */
    fun isThemeFavorited(themeId: String): Boolean = favoriteThemes.contains(themeId)

    /**
     * Toggle favorite status for a theme.
     */
    fun toggleFavorite(themeId: String) {
        if (favoriteThemes.contains(themeId)) {
            favoriteThemes.remove(themeId)
        } else {
            favoriteThemes.add(themeId)
        }
    }

    /**
     * Get all favorited themes.
     */
    fun getFavoriteThemes(): List<MarketplaceTheme> =
        featuredThemes.filter { favoriteThemes.contains(it.id) }

    /**
     * Get all installed themes.
     */
    fun getInstalledThemes(): List<MarketplaceTheme> =
        featuredThemes.filter { installedThemes.contains(it.id) }

    /**
     * Search themes by name or author.
     */
    fun searchThemes(query: String): List<MarketplaceTheme> {
        if (query.isBlank()) return featuredThemes
        val q = query.lowercase()
        return featuredThemes.filter {
            it.name.lowercase().contains(q) ||
            it.author.lowercase().contains(q) ||
            it.description.lowercase().contains(q)
        }
    }

    companion object {
        @Volatile
        private var instance: ThemeMarketplaceManager? = null

        fun getInstance(context: Context): ThemeMarketplaceManager {
            return instance ?: synchronized(this) {
                instance ?: ThemeMarketplaceManager(context).also { instance = it }
            }
        }
    }
}
