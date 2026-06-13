package com.erhodes.dndcombattracker.net

/** Minimal handle to an open browser WebSocket. */
interface PlayerSocket {
    fun send(text: String)
    fun close()
}

/**
 * Opens a browser-native WebSocket. Each target (js / wasmJs) provides its own actual because
 * extracting a text frame's payload from `MessageEvent.data` differs between them; everything
 * above this stays in shared `webMain` code.
 */
expect fun createPlayerSocket(
    url: String,
    onText: (String) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
): PlayerSocket
