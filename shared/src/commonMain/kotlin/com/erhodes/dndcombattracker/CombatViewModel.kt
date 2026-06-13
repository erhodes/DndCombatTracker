package com.erhodes.dndcombattracker

import androidx.lifecycle.ViewModel
import com.erhodes.dndcombattracker.engine.rollInitiative
import com.erhodes.dndcombattracker.model.Controller
import com.erhodes.dndcombattracker.model.Creature
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlin.random.Random
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** Where the round currently sits in the New Round → roll → resolve cycle. */
@Serializable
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
@OptIn(ExperimentalUuidApi::class)
class CombatViewModel(private val rng: Random = Random.Default) : ViewModel() {

    private val _state = MutableStateFlow(EncounterState())
    val state: StateFlow<EncounterState> = _state.asStateFlow()

    /** Adds a creature (defaults to DM-controlled); current HP starts at full. Returns its id. */
    fun addCreature(name: String, maxHp: Int, controller: Controller = Controller.Dm): String {
        val id = Uuid.random().toString()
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

    /**
     * Adjusts a creature's current HP by [delta] (negative = damage, positive = heal),
     * clamped to `0..maxHp`. Independent of the round phase.
     */
    fun applyHpChange(id: String, delta: Int) {
        _state.update { s ->
            s.copy(creatures = s.creatures.map {
                if (it.id == id) it.copy(currentHp = (it.currentHp + delta).coerceIn(0, it.maxHp)) else it
            })
        }
    }

    fun removeCreature(id: String) {
        _state.update { s -> s.copy(creatures = s.creatures.filterNot { it.id == id }) }
        // A disconnect that removes the last creature still owing a speed factor should let the
        // round resolve.
        maybeResolveRound()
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

    /**
     * Records the speed factor a single creature will use this round (from the DM dialog or a
     * player's submission), then resolves the round if that was the last one outstanding.
     */
    fun setSpeedFactor(id: String, speedFactor: Int) {
        _state.update { s ->
            s.copy(creatures = s.creatures.map {
                if (it.id == id) it.copy(speedFactor = speedFactor) else it
            })
        }
        maybeResolveRound()
    }

    /**
     * Resolves the round once every creature has a speed factor: rolls 1d10 + speed factor for
     * each and sorts ascending (lowest acts first). The phase guard inside the atomic update
     * makes this idempotent — concurrent or repeat calls resolve exactly once per round.
     */
    private fun maybeResolveRound() {
        _state.update { s ->
            if (s.phase != RoundPhase.CollectingSpeedFactors) return@update s
            if (s.creatures.any { it.speedFactor == null }) return@update s
            val rolled = s.creatures.map { it.copy(initiative = rollInitiative(it.speedFactor!!, rng)) }
            s.copy(
                creatures = rolled.sortedBy { it.initiative },
                phase = RoundPhase.Resolved,
            )
        }
    }
}
