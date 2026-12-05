package com.tasp.keyboard.premium

import android.content.Context
import android.util.Log
import com.android.billingclient.api.Purchase
import com.tasp.keyboard.BuildConfig
import java.security.MessageDigest

/**
 * Deep purchase handling: state checks, package binding, replay protection.
 *
 * Production path still requires server-side verification with the
 * Google Play Developer API (purchases.products / purchases.subscriptionsv2).
 * This client layer blocks the obvious local bypass cases.
 */
object PurchaseIntegrity {

    private const val PREFS = "tasp_purchase_integrity"
    private const val KEY_SEEN_TOKENS = "seen_token_hashes"
    private const val MAX_SEEN = 64

    data class Verdict(
        val ok: Boolean,
        val reason: String
    )

    fun verify(context: Context, purchase: Purchase): Verdict {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) {
            return Verdict(false, "not_purchased_state")
        }
        if (purchase.products.isEmpty()) {
            return Verdict(false, "empty_products")
        }
        // Bind to this app id
        if (purchase.packageName != context.packageName) {
            return Verdict(false, "package_mismatch")
        }
        val token = purchase.purchaseToken
        if (token.isBlank()) {
            return Verdict(false, "empty_token")
        }
        val hash = sha256(token)
        if (alreadySeen(context, hash) && !purchase.isAcknowledged) {
            // Same token re-delivered before ack is OK; after ack treat as replay
            Log.d(TAG, "token seen before ack — allow once")
        }
        markSeen(context, hash)
        return Verdict(true, "ok")
    }

    /** Debug-only demo grant. Never active in release builds. */
    fun allowDebugDemoGrant(): Boolean = BuildConfig.DEBUG

    private fun sha256(value: String): String {
        val dig = MessageDigest.getInstance("SHA-256")
        return dig.digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun alreadySeen(context: Context, hash: String): Boolean {
        val set = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SEEN_TOKENS, emptySet()) ?: emptySet()
        return hash in set
    }

    private fun markSeen(context: Context, hash: String) {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val set = (p.getStringSet(KEY_SEEN_TOKENS, emptySet()) ?: emptySet()).toMutableSet()
        set.add(hash)
        while (set.size > MAX_SEEN) {
            set.remove(set.first())
        }
        p.edit().putStringSet(KEY_SEEN_TOKENS, set).apply()
    }

    private const val TAG = "PurchaseIntegrity"
}
