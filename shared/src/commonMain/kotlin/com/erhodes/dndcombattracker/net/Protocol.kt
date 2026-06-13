package com.erhodes.dndcombattracker.net

import com.erhodes.dndcombattracker.RoundPhase
import com.erhodes.dndcombattracker.model.Creature
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Messages a player's web client sends to the DM server. */
@Serializable
sealed interface ClientMessage {
    /** First message after connecting: registers the player's character by [name]. */
    @Serializable
    data class Join(val name: String) : ClientMessage

    /** The player's chosen speed factor for the current round. */
    @Serializable
    data class SubmitSpeedFactor(val value: Int) : ClientMessage
}

/** Messages the DM server pushes to player web clients. */
@Serializable
sealed interface ServerMessage {
    /** Acknowledges a join, telling the client which [creatureId] is theirs (to highlight it). */
    @Serializable
    data class Joined(val clientId: String, val creatureId: String) : ServerMessage

    /**
     * The full encounter as the DM sees it. The client shows a speed-factor prompt whenever
     * [phase] is [RoundPhase.CollectingSpeedFactors] and its own creature's speed factor is null.
     */
    @Serializable
    data class EncounterSnapshot(
        val creatures: List<Creature>,
        val phase: RoundPhase,
        val round: Int,
    ) : ServerMessage
}

/**
 * Single JSON configuration shared by server and clients so only this module depends on
 * kotlinx-serialization. Callers exchange plain strings over the WebSocket.
 */
object ProtocolJson {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(message: ServerMessage): String = json.encodeToString(message)
    fun encode(message: ClientMessage): String = json.encodeToString(message)

    fun decodeClient(text: String): ClientMessage = json.decodeFromString(text)
    fun decodeServer(text: String): ServerMessage = json.decodeFromString(text)
}
