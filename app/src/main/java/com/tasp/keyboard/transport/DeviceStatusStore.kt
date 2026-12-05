package com.tasp.keyboard.transport

import com.tasp.keyboard.theme.ConnectionStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

object DeviceStatusStore {

    data class DeviceState(val status: ConnectionStatus, val lastUpdatedMs: Long)

    private val _states = MutableStateFlow<Map<String, DeviceState>>(emptyMap())
    val states: StateFlow<Map<String, DeviceState>> = _states

    fun update(deviceId: String, status: ConnectionStatus) {
        _states.update { it + (deviceId to DeviceState(status, System.currentTimeMillis())) }
    }

    fun markStaleAsOffline(staleAfterMs: Long) {
        val now = System.currentTimeMillis()
        _states.update { current ->
            current.mapValues { (_, state) ->
                val isStale = now - state.lastUpdatedMs > staleAfterMs
                val demotable = state.status != ConnectionStatus.OFFLINE && state.status != ConnectionStatus.NOT_TRUSTED
                if (isStale && demotable) DeviceState(ConnectionStatus.OFFLINE, now) else state
            }
        }
    }
}
