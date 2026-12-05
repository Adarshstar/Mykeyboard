package com.tasp.desktop

import java.io.File
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

/**
 * Local config for the desktop hook: relay URL, device identity, bridge on/off.
 * Stored as JSON in the user's home directory.
 */
@Serializable
data class RelayConfig(
    val enabled: Boolean = false,
    val relayUrl: String = "http://localhost:8080",
    val deviceId: String = "desktop-default",
    val peerDeviceId: String = "android-default"
)

object RelayConfigStore {
    private val file = File(System.getProperty("user.home"), ".tasp/relay-config.json")
    private val json = Json { prettyPrint = true }

    fun load(): RelayConfig {
        return runCatching {
            json.decodeFromString<RelayConfig>(file.readText())
        }.getOrElse { RelayConfig() }
    }

    fun save(config: RelayConfig) {
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(config))
        }
    }

    fun setEnabled(enabled: Boolean) {
        save(load().copy(enabled = enabled))
    }
}
