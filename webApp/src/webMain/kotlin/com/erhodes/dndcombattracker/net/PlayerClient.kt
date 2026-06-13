package com.erhodes.dndcombattracker.net

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ConnectionStatus { Disconnected, Connecting, Connected }

data class PlayerState(
    val status: ConnectionStatus = ConnectionStatus.Disconnected,
    val creatureId: String? = null,
    val snapshot: ServerMessage.EncounterSnapshot? = null,
    val error: String? = null,
)

/**
 * Drives the player's WebSocket session and exposes the latest server state to the UI.
 * Sends [ClientMessage.Join] on open, then folds incoming [ServerMessage]s into [state].
 */
class PlayerClient {
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var socket: PlayerSocket? = null

    fun connect(name: String, url: String) {
        if (_state.value.status != ConnectionStatus.Disconnected) return
        _state.update { it.copy(status = ConnectionStatus.Connecting, error = null) }
        socket = createPlayerSocket(
            url = url,
            onText = ::handle,
            onOpen = {
                socket?.send(ProtocolJson.encode(ClientMessage.Join(name)))
                _state.update { it.copy(status = ConnectionStatus.Connected) }
            },
            onClose = {
                _state.update {
                    it.copy(status = ConnectionStatus.Disconnected, creatureId = null, snapshot = null)
                }
            },
        )
    }

    fun submitSpeedFactor(value: Int) {
        socket?.send(ProtocolJson.encode(ClientMessage.SubmitSpeedFactor(value)))
    }

    private fun handle(text: String) {
        when (val msg = ProtocolJson.decodeServer(text)) {
            is ServerMessage.Joined -> _state.update { it.copy(creatureId = msg.creatureId) }
            is ServerMessage.EncounterSnapshot -> _state.update { it.copy(snapshot = msg) }
        }
    }
}
