package com.erhodes.dndcombattracker

import com.erhodes.dndcombattracker.model.Controller
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun resolveRound_sortsAscendingAndAssignsInitiativeToEveryCreature() {
        val vm = CombatViewModel(Random(123))
        val ids = List(5) { vm.addCreature("c$it", maxHp = 10) }

        vm.beginNewRound()
        ids.forEachIndexed { index, id -> vm.setSpeedFactor(id, speedFactor = index) }
        assertTrue(vm.resolveRound())

        val creatures = vm.state.value.creatures
        assertEquals(5, creatures.size)
        assertTrue(creatures.all { it.initiative != null }, "every creature should have initiative")

        val inits = creatures.map { it.initiative!! }
        assertEquals(inits.sorted(), inits, "creatures must be sorted by initiative ascending")
        assertEquals(RoundPhase.Resolved, vm.state.value.phase)
    }

    @Test
    fun resolveRound_failsWhenASpeedFactorIsMissing() {
        val vm = CombatViewModel()
        val first = vm.addCreature("A", maxHp = 10)
        vm.addCreature("B", maxHp = 10)

        vm.beginNewRound()
        vm.setSpeedFactor(first, speedFactor = 2)
        // Second creature has no speed factor yet.

        assertFalse(vm.resolveRound())
        assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)
        assertTrue(vm.state.value.creatures.all { it.initiative == null })
    }

    @Test
    fun beginNewRound_clearsPriorSpeedFactorsAndInitiativeAndBumpsRound() {
        val vm = CombatViewModel(Random(1))
        val id = vm.addCreature("A", maxHp = 10)

        vm.beginNewRound()
        vm.setSpeedFactor(id, speedFactor = 3)
        assertTrue(vm.resolveRound())
        assertEquals(1, vm.state.value.round)

        vm.beginNewRound()
        val creature = vm.state.value.creatures.single()
        assertNull(creature.speedFactor)
        assertNull(creature.initiative)
        assertEquals(2, vm.state.value.round)
        assertEquals(RoundPhase.CollectingSpeedFactors, vm.state.value.phase)
    }
}
