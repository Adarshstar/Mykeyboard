package com.tasp.keyboard.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.ui.design.TaspTokens

data class NavItem(val route: String, val label: String)

val PrimaryNavItems = listOf(
    NavItem(TaspRoutes.HOME, "Home"),
    NavItem(TaspRoutes.CLIPBOARD, "Vault"),
    NavItem(TaspRoutes.PAIRING, "Pair"),
    NavItem(TaspRoutes.SETTINGS, "Settings"),
    NavItem(TaspRoutes.PRO, "Pro")
)

@Composable
fun TaspBottomNav(
    current: String,
    onNavigate: (String) -> Unit
) {
    val shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TaspTokens.Surface)
            .border(1.dp, TaspTokens.Hairline, shape)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PrimaryNavItems.forEach { item ->
            val selected = current == item.route
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) TaspTokens.AccentWash else TaspTokens.Surface)
                    .clickable { onNavigate(item.route) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    item.label,
                    color = if (selected) TaspTokens.Accent else TaspTokens.Secondary,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                )
            }
        }
    }
}
