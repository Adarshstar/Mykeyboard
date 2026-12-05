package com.tasp.keyboard.theme

enum class ConnectionStatus {
    NEARBY, CONNECTED, SYNCING, OFFLINE, PAIRING, NOT_TRUSTED, ERROR;

    val label: String get() = when (this) {
        NEARBY -> "Nearby"
        CONNECTED -> "Connected"
        SYNCING -> "Syncing"
        OFFLINE -> "Offline"
        PAIRING -> "Pairing"
        NOT_TRUSTED -> "Not Trusted"
        ERROR -> "Error"
    }
}
