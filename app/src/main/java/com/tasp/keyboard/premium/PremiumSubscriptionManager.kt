package com.tasp.keyboard.premium

import android.content.Context

/**
 * Premium Subscription Manager - manage Pro and Lifetime subscriptions.
 *
 * Handles subscription tiers, feature gating, payment processing,
 * and premium feature access control.
 */
data class SubscriptionTier(
    val id: String,
    val name: String,
    val priceInr: Int,
    val billingPeriod: BillingPeriod,
    val features: List<String>,
    val isLifetime: Boolean = false
)

enum class BillingPeriod {
    MONTHLY, YEARLY, LIFETIME
}

data class SubscriptionStatus(
    val tier: SubscriptionTier?,
    val isActive: Boolean,
    val expiryDate: Long?,
    val autoRenew: Boolean
)

class PremiumSubscriptionManager(private val context: Context) {

    private var subscriptionStatus = SubscriptionStatus(
        tier = null,
        isActive = false,
        expiryDate = null,
        autoRenew = false
    )

    private val availableTiers = listOf(
        SubscriptionTier(
            id = "free",
            name = "Free",
            priceInr = 0,
            billingPeriod = BillingPeriod.MONTHLY,
            features = listOf(
                "Basic typing",
                "Standard themes (Dark, Light, Electric)",
                "Basic emoji",
                "Clipboard history (10 items)",
                "Basic autocorrect"
            )
        ),
        SubscriptionTier(
            id = "pro_monthly",
            name = "Pro Monthly",
            priceInr = 99,
            billingPeriod = BillingPeriod.MONTHLY,
            features = listOf(
                "All Free features",
                "Unlimited themes (50+)",
                "Advanced glass themes (Frosted, Amethyst, Crystal, Aurora, Liquid)",
                "AI Smart Compose",
                "Real-time translation (21 languages)",
                "Voice dictation",
                "Clipboard templates",
                "Keyboard shortcuts",
                "Typing games & stats",
                "Priority support",
                "No ads"
            )
        ),
        SubscriptionTier(
            id = "pro_yearly",
            name = "Pro Yearly",
            priceInr = 999,
            billingPeriod = BillingPeriod.YEARLY,
            features = listOf(
                "All Pro Monthly features",
                "2 months free",
                "Annual billing"
            )
        ),
        SubscriptionTier(
            id = "lifetime",
            name = "Lifetime",
            priceInr = 1499,
            billingPeriod = BillingPeriod.LIFETIME,
            features = listOf(
                "All Pro features forever",
                "No recurring payments",
                "Future premium features included",
                "Lifetime priority support"
            ),
            isLifetime = true
        ),
        SubscriptionTier(
            id = "ai_typing",
            name = "AI Typing Add-on",
            priceInr = 149,
            billingPeriod = BillingPeriod.MONTHLY,
            features = listOf(
                "AI Writing Assistant",
                "Grammar & tone suggestions",
                "AI text completion",
                "Smart reply engine",
                "Auto-correction learning"
            )
        ),
        SubscriptionTier(
            id = "cloud_relay",
            name = "Cloud Relay Add-on",
            priceInr = 69,
            billingPeriod = BillingPeriod.MONTHLY,
            features = listOf(
                "Cross-device clipboard sync",
                "Draft sync across devices",
                "Cloud backup & restore",
                "Multi-device pairing"
            )
        ),
        SubscriptionTier(
            id = "enterprise",
            name = "Enterprise",
            priceInr = 49999,
            billingPeriod = BillingPeriod.MONTHLY,
            features = listOf(
                "All Pro features",
                "Team management",
                "Centralized admin panel",
                "SSO integration",
                "Custom themes for org",
                "SLA guarantee",
                "Dedicated support"
            )
        )
    )

    fun getSubscriptionStatus(): SubscriptionStatus = subscriptionStatus
    fun setSubscriptionStatus(status: SubscriptionStatus) {
        subscriptionStatus = status
    }

    /**
     * Get all available subscription tiers.
     */
    fun getAvailableTiers(): List<SubscriptionTier> = availableTiers

    /**
     * Get tier by ID.
     */
    fun getTier(tierId: String): SubscriptionTier? =
        availableTiers.find { it.id == tierId }

    /**
     * Check if a feature is available for current subscription.
     */
    fun isFeatureAvailable(feature: String): Boolean {
        if (!subscriptionStatus.isActive || subscriptionStatus.tier == null) {
            // Free tier features only
            return availableTiers.first { it.id == "free" }.features.contains(feature)
        }
        return subscriptionStatus.tier!!.features.contains(feature)
    }

    /**
     * Get features locked for current user.
     */
    fun getLockedFeatures(): List<String> {
        val allFeatures = availableTiers.flatMap { it.features }.distinct()
        val availableFeatures = subscriptionStatus.tier?.features ?: availableTiers.first { it.id == "free" }.features
        return allFeatures.filter { !availableFeatures.contains(it) }
    }

    /**
     * Check if user is on Pro or higher.
     */
    fun isProOrHigher(): Boolean {
        return subscriptionStatus.isActive &&
            subscriptionStatus.tier != null &&
            (subscriptionStatus.tier!!.id == "pro_monthly" ||
            subscriptionStatus.tier!!.id == "pro_yearly" ||
            subscriptionStatus.tier!!.id == "lifetime" ||
            subscriptionStatus.tier!!.id == "enterprise")
    }

    /**
     * Check if subscription is expired.
     */
    fun isExpired(): Boolean {
        if (!subscriptionStatus.isActive) return true
        val expiry = subscriptionStatus.expiryDate ?: 0
        return System.currentTimeMillis() > expiry
    }

    companion object {
        @Volatile
        private var instance: PremiumSubscriptionManager? = null

        fun getInstance(context: Context): PremiumSubscriptionManager {
            return instance ?: synchronized(this) {
                instance ?: PremiumSubscriptionManager(context).also { instance = it }
            }
        }
    }
}
