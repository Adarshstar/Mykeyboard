package com.tasp.keyboard.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.premium.BillingManager
import com.tasp.keyboard.premium.PricingCatalog
import com.tasp.keyboard.ui.components.Card
import com.tasp.keyboard.ui.components.NavRow
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.Section
import com.tasp.keyboard.ui.design.TaspTokens

@Composable
fun ProScreen(
    onBack: () -> Unit,
    billing: BillingManager?,
    isPro: Boolean,
    onProChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    ScreenScaffold(
        title = "Pro",
        subtitle = if (isPro) "Unlocked" else "Support development",
        onBack = onBack
    ) {
        Section("Plans")
        Card {
            PricingCatalog.plans.forEach { plan ->
                val price = billing?.playPrice(plan.productId)
                    ?: PricingCatalog.displayPrice(plan, "INR")
                NavRow(
                    title = plan.title,
                    subtitle = "$price · ${plan.subtitle}",
                    onClick = {
                        if (isPro) {
                            Toast.makeText(context, "Already Pro", Toast.LENGTH_SHORT).show()
                            return@NavRow
                        }
                        if (activity != null && billing != null) {
                            val ok = billing.launchPurchase(activity, plan.productId)
                            if (!ok) {
                                Toast.makeText(
                                    context,
                                    "Use Play Store build for purchase (${plan.productId})",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    }
                )
            }
        }
        PrimaryButton("Restore purchases") {
            billing?.restorePurchases()
            Toast.makeText(context, "Checked Google account", Toast.LENGTH_SHORT).show()
            onProChanged(false) // parent refreshes from LicenseSecurity
        }
        Text(
            "Digital goods use Google Play Billing. Product IDs: tasp_pro_monthly, tasp_pro_yearly, tasp_lifetime.",
            color = TaspTokens.Tertiary,
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}
