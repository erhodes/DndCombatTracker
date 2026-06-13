package com.erhodes.dndcombattracker

import androidx.lifecycle.ViewModel
import com.erhodes.dndcombattracker.engine.rollInitiative
import com.erhodes.dndcombattracker.model.Controller
import com.erhodes.dndcombattracker.model.Creature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/** Where the round currently sits in the New Round → roll → resolve cycle. */
enum class RoundPhase {
    /** No round in progress; the list shows the previous round's results (or nothing yet). */
    Idle,

    /** A round has begun and the app is gathering a speed factor for every creature. */
    CollectingSpeedFactors,

    /** Speed factors are in, initiative has been rolled, and the list is sorted. */
    Resolved,
}

data class EncounterState(
    val creatures: List<Creature> = emptyList(),
    val phase: RoundPhase = RoundPhase.Idle,
    val round: Int = 0,
)

/**
 * Single source of truth for the encounter. The DM UI drives it directly (Milestone 1); the
 * embedded server will drive the same instance for connected players (Milestone 2).
 *
 * [rng] is injectable so tests can roll initiative deterministically.
 */
class CombatViewModel(private val rng: Random = Random.Default) : ViewModel() {

    private val _state = MutableStateFlow(EncounterState())
    val state: StateFlow<EncounterState> = _state.asStateFlow()

    private var nextId = 1

    /** Adds a creature (defaults to DM-controlled); current HP starts at full. Returns its id. */
    fun addCreature(name: String, maxHp: Int, controller: Controller = Controller.Dm): String {
        val id = "c${nextId++}"
        _state.update { s ->
            s.copy(
                creatures = s.creatures + Creature(
                    id = id,
                    name = name,
                    maxHp = maxHp,
                    currentHp = maxHp,
                    controller = controller,
                ),
            )
        }
        return id
    }

    fun removeCreature(id: String) {
        _state.update { s -> s.copy(creatures = s.creatures.filterNot { it.id == id }) }
    }

    /** Begins a new round: bumps the counter and clears each creature's per-round values. */
    fun beginNewRound() {
        _state.update { s ->
            s.copy(
                creatures = s.creatures.map { it.copy(speedFactor = null, initiative = null) },
                phase = RoundPhase.CollectingSpeedFactors,
                round = s.round + 1,
            )
        }
    }

    /** Records the speed factor a single creature will use this round. */
    fun setSpeedFactor(id: String, speedFactor: Int) {
        _state.update { s ->
            s.copy(creatures = s.creatures.map {
                if (it.id == id) it.copy(speedFactor = speedFactor) else it
            })
        }
    }

    /** True once every creature has a speed factor and the round can be resolved. */
    fun allSpeedFactorsCollected(): Boolean =
        _state.value.creatures.all { it.speedFactor != null }

    /**
     * Rolls 1d10 + speed factor for every creature and sorts ascending (lowest acts first).
     * Returns false (and changes nothing) if any speed factor is still missing.
     */
    fun resolveRound(): Boolean {
        if (!allSpeedFactorsCollected()) return false
        _state.update { s ->
            val rolled = s.creatures.map { it.copy(initiative = rollInitiative(it.speedFactor!!, rng)) }
            s.copy(
                creatures = rolled.sortedBy { it.initiative },
                phase = RoundPhase.Resolved,
            )
        }
        return true
    }
}
