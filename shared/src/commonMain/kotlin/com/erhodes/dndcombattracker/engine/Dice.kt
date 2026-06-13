package com.erhodes.dndcombattracker.engine

import kotlin.random.Random

/** Rolls a single ten-sided die (1..10). [rng] is injectable for deterministic tests. */
fun rollD10(rng: Random = Random): Int = rng.nextInt(1, 11)

/**
 * 2e individual initiative: roll 1d10 and add the [speedFactor]. The lowest total acts first,
 * so callers sort ascending by the returned value.
 */
fun rollInitiative(speedFactor: Int, rng: Random = Random): Int = rollD10(rng) + speedFactor
