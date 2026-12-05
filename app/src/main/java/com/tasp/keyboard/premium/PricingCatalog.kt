package com.tasp.keyboard.premium

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Display-price catalog. Play Console remains source of truth for charged amounts;
 * these are localized list prices for the paywall UI before/while Billing is connected.
 *
 * Base amounts are defined in USD; other currencies use approximate market multipliers
 * suitable for positioning (not live FX).
 */
object PricingCatalog {

    enum class PlanId { PRO_MONTHLY, PRO_YEARLY, LIFETIME }

    data class Plan(
        val id: PlanId,
        val productId: String,
        val title: String,
        val subtitle: String,
        val features: List<String>,
        val baseUsd: Double
    )

    val plans = listOf(
        Plan(
            id = PlanId.PRO_MONTHLY,
            productId = "tasp_pro_monthly",
            title = "Pro Monthly",
            subtitle = "Cancel anytime",
            features = listOf(
                "AI completion & smart reply",
                "Voice dictation & commands",
                "Live translation",
                "Cloud relay & unlimited themes",
                "Advanced glass themes (Frosted, Amethyst, Crystal, Liquid)",
                "Priority support"
            ),
            baseUsd = 2.99
        ),
        Plan(
            id = PlanId.PRO_YEARLY,
            productId = "tasp_pro_yearly",
            title = "Pro Yearly",
            subtitle = "Best value · 2 months free",
            features = listOf(
                "Everything in Pro Monthly",
                "Lower effective monthly price",
                "Annual billing"
            ),
            baseUsd = 24.99
        ),
        Plan(
            id = PlanId.LIFETIME,
            productId = "tasp_lifetime",
            title = "Lifetime",
            subtitle = "Pay once · own forever",
            features = listOf(
                "All Pro features forever",
                "Future premium features included",
                "No renewals"
            ),
            baseUsd = 49.99
        )
    )

    /** USD → approximate local list price multipliers (marketing, not live FX). */
    private val multipliers = mapOf(
        "USD" to 1.0,
        "EUR" to 0.92,
        "GBP" to 0.79,
        "INR" to 83.0,
        "JPY" to 150.0,
        "CNY" to 7.2,
        "AUD" to 1.52,
        "CAD" to 1.36,
        "BRL" to 5.0,
        "MXN" to 17.0,
        "AED" to 3.67,
        "SGD" to 1.34,
        "KRW" to 1350.0,
        "IDR" to 15800.0,
        "THB" to 35.0,
        "VND" to 25000.0,
        "PHP" to 56.0,
        "PKR" to 278.0,
        "BDT" to 110.0,
        "NGN" to 1550.0,
        "ZAR" to 18.0,
        "SAR" to 3.75,
        "TRY" to 32.0,
        "RUB" to 92.0,
        "PLN" to 4.0,
        "SEK" to 10.5,
        "NOK" to 10.7,
        "DKK" to 6.9,
        "CHF" to 0.88,
        "NZD" to 1.65,
        "MYR" to 4.7,
        "HKD" to 7.8,
        "TWD" to 32.0,
        "ILS" to 3.7,
        "EGP" to 48.0
    )

    fun amount(baseUsd: Double, currencyCode: String): Double {
        val m = multipliers[currencyCode.uppercase()] ?: 1.0
        val raw = baseUsd * m
        // Nice round numbers for display
        return when {
            currencyCode in listOf("JPY", "KRW", "VND", "IDR", "INR", "PKR", "BDT", "NGN") ->
                (Math.round(raw / 10.0) * 10).toDouble()
            else -> Math.round(raw * 100.0) / 100.0
        }
    }

    fun format(amount: Double, currencyCode: String, locale: Locale = Locale.getDefault()): String {
        return try {
            val nf = NumberFormat.getCurrencyInstance(locale)
            nf.currency = Currency.getInstance(currencyCode)
            if (currencyCode in listOf("JPY", "KRW", "VND", "IDR")) {
                nf.maximumFractionDigits = 0
            }
            nf.format(amount)
        } catch (_: Exception) {
            "$currencyCode ${"%.2f".format(amount)}"
        }
    }

    fun displayPrice(plan: Plan, currencyCode: String): String =
        format(amount(plan.baseUsd, currencyCode), currencyCode)

    fun supportedCurrencies(): List<String> = multipliers.keys.sorted()
}
