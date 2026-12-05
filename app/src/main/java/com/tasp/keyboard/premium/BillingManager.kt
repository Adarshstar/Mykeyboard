package com.tasp.keyboard.premium

import android.app.Activity
import android.content.Context
import android.util.Log
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams

/**
 * Google Play Billing Library 9.x integration.
 *
 * Digital goods MUST use Play Billing on Google Play (policy).
 * Acknowledge purchases within 3 days or Play auto-refunds.
 *
 * Product IDs must match Play Console: tasp_pro_monthly, tasp_pro_yearly, tasp_lifetime.
 */
class BillingManager(
    private val context: Context,
    private val onProChanged: (Boolean) -> Unit = {}
) {
    private var client: BillingClient? = null
    private var productDetails: Map<String, ProductDetails> = emptyMap()

    fun start() {
        if (client != null) return
        client = BillingClient.newBuilder(context)
            .setListener { result, purchases ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK && purchases != null) {
                    handlePurchases(purchases)
                }
            }
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder().enableOneTimeProducts().build()
            )
            .enableAutoServiceReconnection()
            .build()

        client?.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProducts()
                    queryExistingPurchases()
                } else {
                    Log.w(TAG, "Billing setup: ${result.debugMessage}")
                }
            }

            override fun onBillingServiceDisconnected() {
                Log.d(TAG, "Billing disconnected (auto-reconnect enabled)")
            }
        })
    }

    private fun queryProducts() {
        val products = PricingCatalog.plans.map {
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(it.productId)
                .setProductType(
                    if (it.id == PricingCatalog.PlanId.LIFETIME)
                        BillingClient.ProductType.INAPP
                    else
                        BillingClient.ProductType.SUBS
                )
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()
        client?.queryProductDetailsAsync(params) { result, detailsResult ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetails = detailsResult.productDetailsList.associateBy { it.productId }
            }
        }
    }

    fun restorePurchases() {
        queryExistingPurchases()
    }

    fun hasProductCatalog(): Boolean = productDetails.isNotEmpty()

    private fun queryExistingPurchases() {
        client?.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases)
            }
        }
        client?.queryPurchasesAsync(
            QueryPurchasesParams.newBuilder()
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        ) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                handlePurchases(purchases)
            }
        }
    }

    private fun handlePurchases(purchases: List<Purchase>) {
        var granted = false
        for (p in purchases) {
            val verdict = PurchaseIntegrity.verify(context, p)
            if (!verdict.ok) {
                Log.w(TAG, "Purchase rejected: ${verdict.reason}")
                continue
            }
            val productId = p.products.firstOrNull() ?: continue
            if (!p.isAcknowledged) {
                val ack = AcknowledgePurchaseParams.newBuilder()
                    .setPurchaseToken(p.purchaseToken)
                    .build()
                client?.acknowledgePurchase(ack) { br ->
                    Log.d(TAG, "ack ${br.responseCode}")
                }
            }
            LicenseSecurity.grantPro(context, productId, p.purchaseToken)
            granted = true
        }
        if (granted) onProChanged(true)
    }

    fun launchPurchase(activity: Activity, productId: String): Boolean {
        val details = productDetails[productId]
        if (details == null) {
            // Catalog not loaded (no Play account / sideload) — demo unlock for testing only
            Log.w(TAG, "No ProductDetails for $productId — Play products not configured")
            return false
        }
        val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            ?: details.oneTimePurchaseOfferDetailsList?.firstOrNull()?.offerToken
        val productParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply { offerToken?.let { setOfferToken(it) } }
            .build()
        val flow = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParams))
            .build()
        val result = client?.launchBillingFlow(activity, flow)
        return result?.responseCode == BillingClient.BillingResponseCode.OK
    }

    fun playPrice(productId: String): String? {
        val d = productDetails[productId] ?: return null
        return d.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList
            ?.firstOrNull()?.formattedPrice
            ?: d.oneTimePurchaseOfferDetailsList?.firstOrNull()?.formattedPrice
    }

    fun destroy() {
        client?.endConnection()
        client = null
    }

    companion object {
        private const val TAG = "BillingManager"
    }
}
