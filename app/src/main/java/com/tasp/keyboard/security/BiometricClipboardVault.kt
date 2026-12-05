package com.tasp.keyboard.security

import android.content.Context
import com.tasp.keyboard.clipboard.ClipboardHistoryStore
import com.tasp.keyboard.clipboard.ClipEntry
import java.util.concurrent.ConcurrentHashMap

/**
 * Biometric Clipboard Vault - requires fingerprint/face unlock before pasting
 * sensitive clipboard items (passwords, OTPs, credit cards, IDs).
 *
 * Items marked as "vaulted" are hidden from regular clipboard history
 * and can only be pasted after successful biometric authentication.
 *
 * Biometric authentication is delegated to the UI layer via callbacks.
 */
class BiometricClipboardVault(private val context: Context) {

    private val vaultedItems = ConcurrentHashMap<String, ClipEntry>()
    @Volatile private var locked = false

    var onVaultUnlocked: (() -> Unit)? = null
    var onVaultLockFailed: (() -> Unit)? = null
    var onVaultItemAccessed: ((ClipEntry) -> Unit)? = null
    var onBiometricRequired: (() -> Unit)? = null

    /** Whether the vault is currently locked (e.g. by continuous biometrics). */
    fun isLocked(): Boolean = locked

    /** Lock the vault — used by continuous behavioral biometrics on anomaly. */
    fun lock() {
        locked = true
    }

    /** Unlock after successful biometric verification. */
    fun unlock() {
        locked = false
        onVaultUnlocked?.invoke()
    }

    /**
     * Mark a clipboard entry as vaulted (requires biometric to paste).
     */
    fun vaultItem(entry: ClipEntry) {
        vaultedItems[entry.text] = entry
        // Remove from regular history - it lives only in the vault now
        val store = ClipboardHistoryStore.load(context)
        store.remove(entry.text)
        store.persistNow()
    }

    /**
     * Check if a text is stored in the vault.
     */
    fun isVaulted(text: String): Boolean = vaultedItems.containsKey(text)

    /**
     * Get all vaulted items.
     */
    fun getVaultedItems(): List<ClipEntry> = vaultedItems.values.toList()

    /**
     * Attempt to access a vaulted item. Notifies via onBiometricRequired if
     * biometric authentication is needed, or directly invokes callbacks if
     * already unlocked.
     */
    fun accessVaultedItem(text: String) {
        if (locked) {
            onBiometricRequired?.invoke()
            return
        }
        val entry = vaultedItems[text] ?: return
        onVaultUnlocked?.invoke()
        onVaultItemAccessed?.invoke(entry)
    }

    /**
     * Remove an item from the vault (returns it to regular clipboard history).
     */
    fun unvaultItem(text: String) {
        val entry = vaultedItems.remove(text) ?: return
        val store = ClipboardHistoryStore.load(context)
        store.add(entry.text)
        store.persistNow()
    }

    /**
     * Clear all vaulted items.
     */
    fun clearVault() {
        vaultedItems.clear()
    }
}
