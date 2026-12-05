package com.tasp.keyboard.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.clipboard.ClipboardHub
import com.tasp.keyboard.sync.SyncStatusStore
import com.tasp.keyboard.ui.components.LatticeCard
import com.tasp.keyboard.ui.components.NavCard
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.SecondaryButton
import com.tasp.keyboard.ui.components.StatusChip
import com.tasp.keyboard.ui.design.TaspTokens
import kotlinx.coroutines.delay

/** Stitch Home — TASP Lattice (screen df1f9d21…). */
@Composable
fun HomeScreen(
    imeEnabled: Boolean,
    imeSelected: Boolean,
    onOpenSetup: () -> Unit,
    onOpenSystemImeSettings: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenPairing: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPro: () -> Unit
) {
    val context = LocalContext.current
    val ready = imeEnabled && imeSelected
    var hub by remember { mutableStateOf(ClipboardHub.snapshot(context)) }
    var syncLabel by remember { mutableStateOf(SyncStatusStore.relativeLabel(context)) }

    LaunchedEffect(Unit) {
        while (true) {
            hub = ClipboardHub.snapshot(context)
            syncLabel = SyncStatusStore.relativeLabel(context)
            delay(3000)
        }
    }

    ScreenScaffold(
        title = "TASP",
        subtitle = "Cross-device clipboard keyboard"
    ) {
        StatusChip(
            text = if (ready) "Keyboard ready" else "Setup needed",
            ok = ready
        )

        LatticeCard {
            Text(
                if (ready) "Ready to type" else "Finish setup to start",
                color = TaspTokens.Label,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (ready) "TASP is your active input method."
                else if (imeEnabled) "Select TASP as the current keyboard."
                else "Enable TASP in Android input settings.",
                color = TaspTokens.Secondary,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(16.dp))
            if (!ready) {
                PrimaryButton(
                    text = if (!imeEnabled) "Enable keyboard" else "Choose input method",
                    onClick = {
                        if (!imeEnabled) onOpenSystemImeSettings() else onOpenSetup()
                    }
                )
                Spacer(Modifier.height(8.dp))
                SecondaryButton("Open setup guide", onClick = onOpenSetup)
            } else {
                SecondaryButton("Keyboard settings", onClick = onOpenSettings)
            }
        }

        Text(
            "Workspace",
            color = TaspTokens.Secondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        )

        NavCard(
            title = "Clipboard vault",
            subtitle = "${hub.historyCount} items · $syncLabel",
            onClick = onOpenClipboard
        )
        NavCard(
            title = "Pair devices",
            subtitle = "Local clipboard relay",
            onClick = onOpenPairing
        )
        NavCard(
            title = "Settings",
            subtitle = "Typing, themes, languages",
            onClick = onOpenSettings
        )
        NavCard(
            title = "Pro",
            subtitle = "Themes and advanced unlocks",
            onClick = onOpenPro
        )
    }
}
