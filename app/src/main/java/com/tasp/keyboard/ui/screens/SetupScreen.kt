package com.tasp.keyboard.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.ui.components.LatticeCard
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.SecondaryButton
import com.tasp.keyboard.ui.components.StatusChip
import com.tasp.keyboard.ui.design.TaspTokens

/** Stitch Setup — TASP Lattice (screen 2152f48b…). */
@Composable
fun SetupScreen(
    imeEnabled: Boolean,
    imeSelected: Boolean,
    onBack: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onOpenInputPicker: () -> Unit
) {
    val done = imeEnabled && imeSelected
    ScreenScaffold(
        title = "Setup",
        subtitle = if (done) "Keyboard is ready" else "Two steps to start typing",
        onBack = onBack
    ) {
        StatusChip(if (done) "Complete" else "In progress", ok = done)

        StepCard(
            number = "1",
            title = "Enable TASP",
            body = "Turn on TASP Board in Android keyboard settings.",
            done = imeEnabled,
            actionLabel = if (imeEnabled) "Enabled" else "Open system settings",
            onAction = onOpenImeSettings,
            enabled = !imeEnabled
        )
        StepCard(
            number = "2",
            title = "Select as input",
            body = "Choose TASP as your current input method.",
            done = imeSelected,
            actionLabel = if (imeSelected) "Selected" else "Choose keyboard",
            onAction = onOpenInputPicker,
            enabled = imeEnabled && !imeSelected
        )

        if (done) {
            LatticeCard {
                Text("You are set", color = TaspTokens.Label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Open any text field and switch to TASP if needed.",
                    color = TaspTokens.Secondary,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun StepCard(
    number: String,
    title: String,
    body: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    enabled: Boolean
) {
    LatticeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (done) TaspTokens.Success else TaspTokens.Plate),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (done) "OK" else number,
                    color = if (done) TaspTokens.OnAccent else TaspTokens.Label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(title, color = TaspTokens.Label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(Modifier.height(4.dp))
                Text(body, color = TaspTokens.Secondary, fontSize = 13.sp)
            }
        }
        if (enabled || !done) {
            Spacer(Modifier.height(14.dp))
            if (done) {
                SecondaryButton(actionLabel, onClick = onAction)
            } else {
                PrimaryButton(actionLabel, onClick = onAction)
            }
        }
    }
}
