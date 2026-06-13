package com.erhodes.dndcombattracker.server

import com.erhodes.dndcombattracker.CombatViewModel
import com.erhodes.dndcombattracker.model.Controller
import com.erhodes.dndcombattracker.net.ClientMessage
import com.erhodes.dndcombattracker.net.ProtocolJson
import com.erhodes.dndcombattracker.net.ServerMessage
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.EmbeddedServer
import io.ktor.server.engine.embeddedServer
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Embedded WebSocket server that lets remote players join the encounter held in [viewModel].
 * The DM GUI and this server share that one [CombatViewModel] instance in-process, so a player
 * joining or submitting a speed factor mutates the same state the DM sees.
 */
class GameServer(
    private val viewModel: CombatViewModel,
    private val port: Int = DEFAULT_PORT,
) {
    val address: String get() = "ws://localhost:$port/ws"

    private var server: EmbeddedServer<*, *>? = null

    fun start() {
        server = embeddedServer(CIO, port = port) {
            install(WebSockets)
            routing {
                webSocket("/ws") {
                    val clientId = UUID.randomUUID().toString()
                    var creatureId: String? = null
                    try {
                        for (frame in incoming) {
                            val text = (frame as? Frame.Text)?.readText() ?: continue
                            when (val msg = ProtocolJson.decodeClient(text)) {
                                is ClientMessage.Join -> {
                                    if (creatureId != null) continue // ignore duplicate joins
                                    val id = viewModel.addCreature(
                                        name = msg.name,
                                        maxHp = 0,
                                        controller = Controller.Player(clientId),
                                    )
                                    creatureId = id
                                    send(Frame.Text(ProtocolJson.encode(ServerMessage.Joined(clientId, id))))
                                    // Stream every state change to this client until it disconnects.
                                    // Launched on the session scope, so it is cancelled with the connection.
                                    launch {
                                        viewModel.state.collect { st ->
                                            send(
                                                Frame.Text(
                                                    ProtocolJson.encode(
                                                        ServerMessage.EncounterSnapshot(
                                                            creatures = st.creatures,
                                                            phase = st.phase,
                                                            round = st.round,
                                                        ),
                                                    ),
                                                ),
                                            )
                                        }
                                    }
                                }

                                is ClientMessage.SubmitSpeedFactor ->
                                    creatureId?.let { viewModel.setSpeedFactor(it, msg.value) }
                            }
                        }
                    } finally {
                        creatureId?.let { viewModel.removeCreature(it) }
                    }
                }
            }
        }.start(wait = false)
    }

    fun stop() {
        server?.stop(gracePeriodMillis = 0, timeoutMillis = 500)
        server = null
    }

    companion object {
        const val DEFAULT_PORT = 8080
    }
}
