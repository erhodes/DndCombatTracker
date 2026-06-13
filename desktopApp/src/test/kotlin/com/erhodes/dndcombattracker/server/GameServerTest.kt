package com.erhodes.dndcombattracker.server

import com.erhodes.dndcombattracker.CombatViewModel
import com.erhodes.dndcombattracker.RoundPhase
import com.erhodes.dndcombattracker.net.ClientMessage
import com.erhodes.dndcombattracker.net.ProtocolJson
import com.erhodes.dndcombattracker.net.ServerMessage
import java.net.URI
import java.net.http.HttpClient
import java.net.http.WebSocket
import java.util.concurrent.CompletionStage
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameServerTest {

    @Test
    fun playerJoins_submitsSpeedFactor_andDisconnects() {
        val vm = CombatViewModel(Random(1))
        val port = 8231
        val server = GameServer(vm, port)
        server.start()
        try {
            val received = LinkedBlockingQueue<ServerMessage>()
            val ws = connectWithRetry("ws://localhost:$port/ws", received)

            // Join → the player's character appears in the DM's view model and the client is told its id.
            ws.sendText(ProtocolJson.encode(ClientMessage.Join("Aragorn")), true).get(5, TimeUnit.SECONDS)
            waitUntil { vm.state.value.creatures.any { it.name == "Aragorn" } }
            val playerId = vm.state.value.creatures.first { it.name == "Aragorn" }.id
            waitUntil { received.any { it is ServerMessage.Joined && it.creatureId == playerId } }

            // DM adds a monster and starts a round, entering only the monster's speed factor.
            val orcId = vm.addCreature("Orc", maxHp = 8)
            vm.beginNewRound()
            vm.setSpeedFactor(orcId, speedFactor = 5)
            // The round must wait for the player.
            assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)

            // Player submits their speed factor → the round resolves and a resolved snapshot is pushed.
            ws.sendText(ProtocolJson.encode(ClientMessage.SubmitSpeedFactor(2)), true).get(5, TimeUnit.SECONDS)
            waitUntil { vm.state.value.phase == RoundPhase.Resolved }
            waitUntil {
                received.any { it is ServerMessage.EncounterSnapshot && it.phase == RoundPhase.Resolved }
            }
            assertTrue(vm.state.value.creatures.all { it.initiative != null })

            // Disconnect → the player's creature is removed automatically.
            ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye").get(5, TimeUnit.SECONDS)
            waitUntil { vm.state.value.creatures.none { it.id == playerId } }
        } finally {
            server.stop()
        }
    }

    /** Retries the initial connection while the embedded server finishes binding the port. */
    private fun connectWithRetry(url: String, sink: LinkedBlockingQueue<ServerMessage>): WebSocket {
        val client = HttpClient.newHttpClient()
        val listener = object : WebSocket.Listener {
            private val buffer = StringBuilder()
            override fun onOpen(webSocket: WebSocket) {
                webSocket.request(1)
            }

            override fun onText(webSocket: WebSocket, data: CharSequence, last: Boolean): CompletionStage<*>? {
                buffer.append(data)
                if (last) {
                    sink.add(ProtocolJson.decodeServer(buffer.toString()))
                    buffer.clear()
                }
                webSocket.request(1)
                return null
            }
        }
        var lastError: Throwable? = null
        repeat(20) {
            try {
                return client.newWebSocketBuilder()
                    .buildAsync(URI(url), listener)
                    .get(5, TimeUnit.SECONDS)
            } catch (e: Exception) {
                lastError = e
                Thread.sleep(100)
            }
        }
        throw AssertionError("could not connect to $url", lastError)
    }

    private fun waitUntil(timeoutMs: Long = 5000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return
            Thread.sleep(25)
        }
        throw AssertionError("condition not met within ${timeoutMs}ms")
    }
}
