package com.erhodes.dndcombattracker

import com.erhodes.dndcombattracker.engine.rollD10
import com.erhodes.dndcombattracker.engine.rollInitiative
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DiceTest {

    @Test
    fun rollD10_isAlwaysBetween1And10() {
        val rng = Random(1)
        repeat(1000) {
            val roll = rollD10(rng)
            assertTrue(roll in 1..10, "roll out of range: $roll")
        }
    }

    @Test
    fun rollInitiative_addsSpeedFactorToTheD10() {
        // Two independent generators seeded identically produce the same d10.
        val speedFactor = 5
        val expected = rollD10(Random(42)) + speedFactor
        assertEquals(expected, rollInitiative(speedFactor, Random(42)))
    }

    @Test
    fun rollInitiative_supportsNegativeSpeedFactors() {
        val expected = rollD10(Random(7)) - 3
        assertEquals(expected, rollInitiative(-3, Random(7)))
    }
}
