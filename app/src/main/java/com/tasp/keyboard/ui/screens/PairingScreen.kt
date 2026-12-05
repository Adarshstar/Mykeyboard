package com.tasp.keyboard.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.clipboard.ClipboardSyncService
import com.tasp.keyboard.pairing.PairingManager
import com.tasp.keyboard.ui.components.Card
import com.tasp.keyboard.ui.components.NavRow
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.Section
import com.tasp.keyboard.ui.design.TaspTokens

@Composable
fun PairingScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { PairingManager(context) }
    var code by remember { mutableStateOf(manager.startPairing()) }
    var peerInput by remember { mutableStateOf("") }
    var peers by remember { mutableStateOf(manager.trustStoreRef().listTrustedDevices()) }

    ScreenScaffold(title = "Pair", subtitle = "Sync Clipboard across devices", onBack = onBack) {
        Section("This device")
        Card {
            Text(
                "Share this code with your other phone",
                color = TaspTokens.Secondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)
            )
            Text(
                code.encode(),
                color = TaspTokens.Label,
                fontSize = 13.sp,
                modifier = Modifier.padding(16.dp)
            )
            Text(
                code.displayName,
                color = TaspTokens.Secondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)
            )
            Column(Modifier.padding(16.dp)) {
                PrimaryButton("Generate new code") {
                    code = manager.startPairing()
                }
            }
        }

        Section("Add peer")
        Card {
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Paste the other device’s code, then confirm. Both phones should be on the same Wi‑Fi.",
                    color = TaspTokens.Secondary,
                    fontSize = 13.sp
                )
                OutlinedTextField(
                    value = peerInput,
                    onValueChange = { peerInput = it },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    singleLine = true,
                    label = { Text("Peer code") }
                )
            }
            Column(Modifier.padding(16.dp)) {
                PrimaryButton("Pair with this code") {
                    val ok = runCatching {
                        val peer = PairingManager.PairingCode.decode(peerInput.trim())
                        manager.completePairing(peer)
                    }.getOrDefault(false)
                    if (ok) {
                        peers = manager.trustStoreRef().listTrustedDevices()
                        ClipboardSyncService.start(context)
                        Toast.makeText(context, "Paired — Sync Clipboard listening", Toast.LENGTH_SHORT).show()
                        peerInput = ""
                    } else {
                        Toast.makeText(context, "Pairing failed — generate a fresh code on both phones", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        Section("Paired (${peers.size})")
        Card {
            if (peers.isEmpty()) {
                Text(
                    "No devices yet",
                    color = TaspTokens.Secondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                peers.forEach { (id, name) ->
                    NavRow(
                        name.ifBlank { id.take(8) },
                        "Tap to forget · ${id.take(10)}…",
                        onClick = {
                            manager.trustStoreRef().forget(id)
                            peers = manager.trustStoreRef().listTrustedDevices()
                            Toast.makeText(context, "Removed peer", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
            Column(Modifier.padding(16.dp)) {
                PrimaryButton("Start Sync Clipboard") {
                    val started = ClipboardSyncService.start(context)
                    Toast.makeText(
                        context,
                        if (started) "Listening for nearby clips" else "Could not start (OS limit)",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
}
