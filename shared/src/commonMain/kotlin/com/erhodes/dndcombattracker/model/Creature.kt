package com.erhodes.dndcombattracker.model

import kotlinx.serialization.Serializable

/**
 * Who supplies the speed factor for a creature each round.
 *
 * - [Dm] creatures (monsters/NPCs) have their speed factor entered by the DM.
 * - [Player] creatures submit their own speed factor from a connected web client
 *   (Milestone 2); [clientId] identifies that connection.
 */
@Serializable
sealed interface Controller {
    @Serializable
    data object Dm : Controller

    @Serializable
    data class Player(val clientId: String) : Controller
}

/**
 * A single combatant in the encounter.
 *
 * [speedFactor] and [initiative] are per-round and cleared at the start of each new round.
 * Initiative is rolled as `1d10 + speedFactor` (2e individual initiative, lowest acts first).
 */
@Serializable
data class Creature(
    val id: String,
    val name: String,
    val maxHp: Int,
    val currentHp: Int,
    val controller: Controller,
    val speedFactor: Int? = null,
    val initiative: Int? = null,
)
