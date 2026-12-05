package com.tasp.keyboard.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tasp.keyboard.clipboard.ClipEntry
import com.tasp.keyboard.clipboard.ClipKind
import com.tasp.keyboard.clipboard.ClipboardHistoryStore
import com.tasp.keyboard.clipboard.ClipboardHub
import com.tasp.keyboard.clipboard.ClipboardSyncService
import com.tasp.keyboard.pairing.PairingManager
import com.tasp.keyboard.transport.TransportManager
import com.tasp.keyboard.ui.components.Card
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.SecondaryButton
import com.tasp.keyboard.ui.components.Section
import com.tasp.keyboard.ui.design.TaspTokens
import kotlinx.coroutines.delay

private enum class ClipFilter { ALL, PINNED, PEERS, LINKS, CODES }

@Composable
fun ClipboardScreen() {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(ClipFilter.ALL) }
    var entries by remember { mutableStateOf(listOf<ClipEntry>()) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var multiMode by remember { mutableStateOf(false) }
    var hub by remember { mutableStateOf(ClipboardHub.snapshot(context)) }

    fun refresh() {
        val store = ClipboardHistoryStore.load(context)
        var list = if (query.isBlank()) store.all() else store.search(query)
        list = when (filter) {
            ClipFilter.ALL -> list
            ClipFilter.PINNED -> list.filter { it.pinned }
            ClipFilter.PEERS -> list.filter { it.fromPeer }
            ClipFilter.LINKS -> list.filter { it.kind == ClipKind.URL || it.kind == ClipKind.EMAIL }
            ClipFilter.CODES -> list.filter { it.kind == ClipKind.OTP || it.kind == ClipKind.CODE }
        }
        entries = list
        hub = ClipboardHub.snapshot(context)
    }

    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(2500)
            hub = ClipboardHub.snapshot(context)
        }
    }
    LaunchedEffect(query, filter) { refresh() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Section("Sync Clipboard")
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Copy on one phone · paste on another",
                    color = TaspTokens.Label,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp
                )
                Text(
                    "Nearby encrypted sync for paired devices. Pins never expire. Peer clips stay labeled.",
                    color = TaspTokens.Secondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("${hub.pairedDevices}", "Paired")
                    MiniStat("${hub.onlineDevices}", "Live")
                    MiniStat("${hub.historyCount}", "Vault")
                    MiniStat("${hub.peerClips}", "From peers")
                }
                if (hub.deviceNames.isNotEmpty()) {
                    Text(
                        "Devices: " + hub.deviceNames.joinToString(" · "),
                        color = TaspTokens.Secondary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        if (hub.syncRunning) "Syncing…" else "Start sync",
                        onClick = {
                            val ok = ClipboardSyncService.start(context)
                            Toast.makeText(
                                context,
                                if (ok) "Sync Clipboard listening nearby" else "Could not start sync service",
                                Toast.LENGTH_SHORT
                            ).show()
                            refresh()
                        }
                    )
                    SecondaryButton(
                        "Push latest",
                        onClick = {
                            val store = ClipboardHistoryStore.load(context)
                            val latest = store.all().firstOrNull()?.text
                            if (latest.isNullOrBlank()) {
                                Toast.makeText(context, "Vault is empty", Toast.LENGTH_SHORT).show()
                            } else {
                                runCatching {
                                    TransportManager(context, PairingManager(context))
                                        .onLocalClipboardChanged(latest)
                                    store.markShared(latest)
                                    store.persistNow()
                                    Toast.makeText(context, "Pushed to paired devices", Toast.LENGTH_SHORT).show()
                                }.onFailure {
                                    Toast.makeText(context, "Start sync first", Toast.LENGTH_SHORT).show()
                                }
                                refresh()
                            }
                        }
                    )
                }
            }
        }

        // Search
        Card {
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = TaspTokens.Label, fontSize = 15.sp),
                cursorBrush = SolidColor(TaspTokens.Accent),
                decorationBox = { inner ->
                    Box(Modifier.padding(14.dp)) {
                        if (query.isEmpty()) {
                            Text("Search vault, device, type…", color = TaspTokens.Secondary, fontSize = 15.sp)
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Filters
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip("All", filter == ClipFilter.ALL) { filter = ClipFilter.ALL }
            FilterChip("Pinned", filter == ClipFilter.PINNED) { filter = ClipFilter.PINNED }
            FilterChip("Peers", filter == ClipFilter.PEERS) { filter = ClipFilter.PEERS }
            FilterChip("Links", filter == ClipFilter.LINKS) { filter = ClipFilter.LINKS }
            FilterChip("Codes", filter == ClipFilter.CODES) { filter = ClipFilter.CODES }
        }

        Section(if (entries.isEmpty()) "Vault empty" else "${entries.size} items")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton(
                if (multiMode) "Done" else "Select",
                modifier = Modifier.weight(1f)
            ) {
                multiMode = !multiMode
                if (!multiMode) selectedIds = emptySet()
            }
            if (multiMode && selectedIds.isNotEmpty()) {
                PrimaryButton(
                    "Copy ${selectedIds.size}",
                    modifier = Modifier.weight(1f)
                ) {
                    val texts = entries.filter { it.id in selectedIds }.map { it.text }
                    val joined = texts.joinToString("\n\n")
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("tasp_multi", joined))
                    Toast.makeText(context, "Copied ${selectedIds.size} clips", Toast.LENGTH_SHORT).show()
                }
            }
        }
        if (entries.isEmpty()) {
            Card {
                Text(
                    "Copy text anywhere — it lands here. Pair a second device to see peer clips with device labels.",
                    Modifier.padding(16.dp),
                    color = TaspTokens.Secondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        } else {
            entries.forEach { entry ->
                val selected = entry.id in selectedIds
                ClipCard(
                    entry = entry,
                    onPaste = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("tasp", entry.text))
                        Toast.makeText(context, "Ready to paste", Toast.LENGTH_SHORT).show()
                    },
                    onPin = {
                        val s = ClipboardHistoryStore.load(context)
                        if (entry.pinned) s.unpin(entry.text) else s.pin(entry.text)
                        s.persistNow()
                        refresh()
                    },
                    onDelete = {
                        val s = ClipboardHistoryStore.load(context)
                        s.remove(entry.text)
                        s.persistNow()
                        refresh()
                    },
                    onPush = {
                        runCatching {
                            TransportManager(context, PairingManager(context))
                                .onLocalClipboardChanged(entry.text)
                            val s = ClipboardHistoryStore.load(context)
                            s.markShared(entry.text)
                            s.persistNow()
                            Toast.makeText(context, "Pushed to devices", Toast.LENGTH_SHORT).show()
                        }.onFailure {
                            Toast.makeText(context, "Start sync first", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
        }

        Section("Why this is the hero feature")
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                WhyLine("Auto-detect links, OTPs, phones, emails, code")
                WhyLine("Pin forever — Gboard history evaporates")
                WhyLine("Peer clips labeled by device name")
                WhyLine("Push any item on demand to paired phones")
                WhyLine("Local-first nearby path — cloud optional later")
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ClipCard(
    entry: ClipEntry,
    onPaste: () -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onPush: () -> Unit
) {
    Card {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(entry.kind.glyph, fontSize = 14.sp)
                    Text(entry.kind.label, color = TaspTokens.Accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    if (entry.pinned) Text("📌", fontSize = 12.sp)
                    if (entry.fromPeer) Text("↔", fontSize = 12.sp)
                }
                Text(
                    entry.deviceLabel,
                    color = TaspTokens.Secondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                entry.text,
                color = TaspTokens.Label,
                fontSize = 15.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 20.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPaste() }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryButton(if (entry.pinned) "Unpin" else "Pin", onClick = onPin)
                SecondaryButton("Push", onClick = onPush)
                SecondaryButton("Delete", onClick = onDelete)
            }
        }
    }
}

@Composable
private fun FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) TaspTokens.Accent else TaspTokens.AccentWash
    val fg = if (selected) TaspTokens.OnAccent else TaspTokens.Label
    Text(
        label,
        color = fg,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun MiniStat(value: String, label: String) {
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(TaspTokens.AccentWash)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(value, color = TaspTokens.Label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(label, color = TaspTokens.Secondary, fontSize = 11.sp)
    }
}

@Composable
private fun WhyLine(text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
        Box(
            Modifier.padding(top = 6.dp).size(6.dp).clip(CircleShape).background(TaspTokens.Accent)
        )
        Text(text, color = TaspTokens.Label, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
