package com.erhodes.dndcombattracker

import com.erhodes.dndcombattracker.model.Controller
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CombatViewModelTest {

    @Test
    fun addCreature_startsAtFullHpAndDmControlled() {
        val vm = CombatViewModel()
        vm.addCreature("Goblin", maxHp = 7)

        val creature = vm.state.value.creatures.single()
        assertEquals("Goblin", creature.name)
        assertEquals(7, creature.maxHp)
        assertEquals(7, creature.currentHp)
        assertEquals(Controller.Dm, creature.controller)
        assertNull(creature.initiative)
    }

    @Test
    fun round_autoResolvesWhenLastSpeedFactorArrives_sortedAscending() {
        val vm = CombatViewModel(Random(123))
        val ids = List(5) { vm.addCreature("c$it", maxHp = 10) }

        vm.beginNewRound()
        ids.forEachIndexed { index, id -> vm.setSpeedFactor(id, speedFactor = index) }

        val creatures = vm.state.value.creatures
        assertEquals(5, creatures.size)
        assertTrue(creatures.all { it.initiative != null }, "every creature should have initiative")

        val inits = creatures.map { it.initiative!! }
        assertEquals(inits.sorted(), inits, "creatures must be sorted by initiative ascending")
        assertEquals(RoundPhase.Resolved, vm.state.value.phase)
    }

    @Test
    fun round_staysCollectingWhileASpeedFactorIsMissing() {
        val vm = CombatViewModel()
        val first = vm.addCreature("A", maxHp = 10)
        vm.addCreature("B", maxHp = 10)

        vm.beginNewRound()
        vm.setSpeedFactor(first, speedFactor = 2)
        // Second creature has no speed factor yet, so the round must not resolve.

        assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)
        assertTrue(vm.state.value.creatures.all { it.initiative == null })
    }

    @Test
    fun removingTheLastPendingCreature_resolvesTheRound() {
        val vm = CombatViewModel(Random(1))
        val present = vm.addCreature("Present", maxHp = 10)
        val leaver = vm.addCreature("Leaver", maxHp = 10)

        vm.beginNewRound()
        vm.setSpeedFactor(present, speedFactor = 3)
        assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)

        // The only creature still owing a speed factor disconnects.
        vm.removeCreature(leaver)

        assertEquals(RoundPhase.Resolved, vm.state.value.phase)
        val remaining = vm.state.value.creatures.single()
        assertEquals("Present", remaining.name)
        assertTrue(remaining.initiative != null)
    }

    @Test
    fun applyHpChange_clampsBetweenZeroAndMax() {
        val vm = CombatViewModel()
        val id = vm.addCreature("Orc", maxHp = 8)

        vm.applyHpChange(id, delta = -3)
        assertEquals(5, vm.state.value.creatures.single().currentHp)

        // Healing past max caps at maxHp.
        vm.applyHpChange(id, delta = 10)
        assertEquals(8, vm.state.value.creatures.single().currentHp)

        // Damage past 0 floors at 0.
        vm.applyHpChange(id, delta = -20)
        assertEquals(0, vm.state.value.creatures.single().currentHp)
    }

    @Test
    fun beginNewRound_clearsPriorSpeedFactorsAndInitiativeAndBumpsRound() {
        val vm = CombatViewModel(Random(1))
        val id = vm.addCreature("A", maxHp = 10)

        vm.beginNewRound()
        vm.setSpeedFactor(id, speedFactor = 3)
        assertEquals(RoundPhase.Resolved, vm.state.value.phase)
        assertEquals(1, vm.state.value.round)

        vm.beginNewRound()
        val creature = vm.state.value.creatures.single()
        assertNull(creature.speedFactor)
        assertNull(creature.initiative)
        assertEquals(2, vm.state.value.round)
        assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)
    }
}
