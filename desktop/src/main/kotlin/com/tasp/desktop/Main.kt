package com.tasp.desktop

import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.Toolkit
import java.awt.datatransfer.Clipboard
import java.awt.datatransfer.ClipboardOwner
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.event.ActionListener
import kotlinx.coroutines.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * TASP Desktop Hook — native system-tray clipboard listener for Windows, macOS
 * and Linux (Compose Multiplatform 1.12.2).
 *
 * The moment the user copies text on their desktop (Ctrl+C), this utility:
 *   1. reads the system clipboard natively,
 *   2. encrypts the payload (AES-GCM-256) locally,
 *   3. relays it via the Zero-Trust Cloud Relay, and
 *   4. the Android keyboard's suggestion strip surfaces it for instant use.
 *
 * The relay only ever sees ciphertext — no keys, no plaintext.
 */
fun main() {
    val controller = ClipboardController()
    java.awt.EventQueue.invokeLater {
        TrayApp(controller).start()
    }
    // Keep the JVM alive; the tray icon keeps the app resident.
    Thread.currentThread().join()
}

/** Cross-platform clipboard monitoring (AWT ClipboardOwner loop). */
class ClipboardController : ClipboardOwner {
    private val clipboard: Clipboard = Toolkit.getDefaultToolkit().systemClipboard
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var lastText: String? = null
    val callbacks = mutableListOf<(String) -> Unit>()

    fun startWatching() {
        scope.launch {
            while (isActive) {
                runCatching { discoverAndRelay() }
                delay(1200)
            }
        }
    }

    private fun discoverAndRelay() {
        val text = runCatching {
            clipboard.getData(DataFlavor.stringFlavor) as? String
        }.getOrNull() ?: return

        if (text.isNotEmpty() && text != lastText) {
            lastText = text
            callbacks.forEach { it(text) }
            relayPayload(text)
        }
    }

    /** Encrypt + send to the relay. */
    private fun relayPayload(text: String) {
        val config = RelayConfigStore.load()
        if (!config.enabled) return
        val ciphertextB64 = Crypto.encryptAesGcm(text)
        scope.launch {
            runCatching {
                RelayClient.post(
                    config.relayUrl, config.deviceId, config.peerDeviceId,
                    ciphertextB64
                )
            }
        }
    }

    override fun lostOwnership(clipboard: Clipboard?, contents: Transferable?) {
        runCatching {
            clipboard?.setContents(clipboard.getContents(null), this)
        }
    }
}

class TrayApp(private val controller: ClipboardController) {
    fun start() {
        if (!SystemTray.isSupported()) return
        val tray = SystemTray.getSystemTray()
        val iconImage = this.javaClass.getResource("/tasp_tray.png")
            ?.let { Toolkit.getDefaultToolkit().createImage(it) }
            ?: java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB)
        val icon = TrayIcon(iconImage, "TASP Desktop — clipboard bridge")
        val menu = java.awt.PopupMenu().apply {
            add(java.awt.MenuItem("Enable bridge").apply {
                addActionListener(ActionListener { RelayConfigStore.setEnabled(true) })
            })
            add(java.awt.MenuItem("Disable bridge").apply {
                addActionListener(ActionListener { RelayConfigStore.setEnabled(false) })
            })
            addSeparator()
            add(java.awt.MenuItem("Quit").apply {
                addActionListener(ActionListener { System.exit(0) })
            })
        }
        icon.popupMenu = menu
        tray.add(icon)
        controller.startWatching()
    }
}
