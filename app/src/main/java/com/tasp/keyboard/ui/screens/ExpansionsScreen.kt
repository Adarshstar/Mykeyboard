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
import com.tasp.keyboard.expansion.TextExpansionStore
import com.tasp.keyboard.shortcuts.TextExpansionManager
import com.tasp.keyboard.ui.components.Card
import com.tasp.keyboard.ui.components.NavRow
import com.tasp.keyboard.ui.components.PrimaryButton
import com.tasp.keyboard.ui.components.ScreenScaffold
import com.tasp.keyboard.ui.components.Section
import com.tasp.keyboard.ui.design.TaspTokens

@Composable
fun ExpansionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { TextExpansionStore.load(context) }
    val system = remember { TextExpansionManager.getInstance(context).list() }
    var items by remember { mutableStateOf(store.all().toList().sortedBy { it.first }) }
    var short by remember { mutableStateOf("") }
    var long by remember { mutableStateOf("") }

    ScreenScaffold(title = "Shorthand", subtitle = "Type shortcut + space", onBack = onBack) {
        Section("Add")
        Card {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = short,
                    onValueChange = { short = it },
                    label = { Text("Shortcut") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = long,
                    onValueChange = { long = it },
                    label = { Text("Expands to") },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                PrimaryButton("Save") {
                    if (store.set(short, long)) {
                        store.persistNow()
                        items = store.all().toList().sortedBy { it.first }
                        short = ""; long = ""
                        Toast.makeText(context, "Saved", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Need both fields", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        Section("Yours (${items.size})")
        Card {
            if (items.isEmpty()) {
                Text("No custom shortcuts yet", color = TaspTokens.Secondary, fontSize = 14.sp, modifier = Modifier.padding(16.dp))
            } else {
                items.forEach { (k, v) ->
                    NavRow(k, v.take(40), onClick = {
                        store.remove(k); store.persistNow()
                        items = store.all().toList().sortedBy { it.first }
                    })
                }
            }
        }
        Section("Built-in")
        Card {
            system.entries.take(12).forEach { (k, v) ->
                NavRow(k, v.take(40), onClick = {})
            }
        }
    }
}
