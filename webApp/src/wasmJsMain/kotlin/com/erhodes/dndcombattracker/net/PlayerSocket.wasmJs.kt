@file:OptIn(ExperimentalWasmJsInterop::class)

package com.erhodes.dndcombattracker.net

import kotlin.js.ExperimentalWasmJsInterop
import org.w3c.dom.WebSocket

actual fun createPlayerSocket(
    url: String,
    onText: (String) -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
): PlayerSocket {
    val ws = WebSocket(url)
    ws.onopen = { onOpen() }
    ws.onmessage = { event -> onText((event.data as JsString).toString()) }
    ws.onclose = { onClose() }
    return object : PlayerSocket {
        override fun send(text: String) = ws.send(text)
        override fun close() = ws.close()
    }
}
