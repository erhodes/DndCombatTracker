package com.erhodes.dndcombattracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.erhodes.dndcombattracker.CombatViewModel
import com.erhodes.dndcombattracker.RoundPhase
import com.erhodes.dndcombattracker.model.Controller
import com.erhodes.dndcombattracker.model.Creature

@Composable
fun DmScreen(viewModel: CombatViewModel, serverAddress: String? = null) {
    val state by viewModel.state.collectAsState()
    var showAdd by remember { mutableStateOf(false) }
    var showNewRound by remember { mutableStateOf(false) }
    var hpDialogFor by remember { mutableStateOf<String?>(null) }
    // Persists each creature's last-entered speed factor across rounds (creatureId -> text).
    val lastSpeedFactors = remember { mutableStateMapOf<String, String>() }

    MaterialTheme {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Combat Tracker", style = MaterialTheme.typography.headlineSmall)
                    val subtitle = when (state.phase) {
                        RoundPhase.Idle -> "No round started"
                        RoundPhase.CollectingSpeedFactors -> "Round ${state.round} — collecting speed factors"
                        RoundPhase.Resolved -> "Round ${state.round} — initiative order"
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                    if (serverAddress != null) {
                        Text(
                            "Players connect at $serverAddress",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { showAdd = true }) { Text("Add Creature") }
                    Button(
                        onClick = {
                            viewModel.beginNewRound()
                            showNewRound = true
                        },
                        enabled = state.creatures.isNotEmpty(),
                    ) { Text("New Round") }
                }
            }

            CreatureListHeader()

            if (state.creatures.isEmpty()) {
                Text(
                    "No creatures yet. Add one to get started.",
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.creatures, key = { it.id }) { creature ->
                        CreatureRow(
                            creature = creature,
                            phase = state.phase,
                            onEditHp = { hpDialogFor = creature.id },
                            onRemove = { viewModel.removeCreature(creature.id) },
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddCreatureDialog(
            onConfirm = { name, maxHp ->
                viewModel.addCreature(name, maxHp)
                showAdd = false
            },
            onDismiss = { showAdd = false },
        )
    }

    if (showNewRound) {
        NewRoundDialog(
            creatures = state.creatures.filter { it.controller is Controller.Dm },
            initialSpeedFactors = lastSpeedFactors,
            onConfirm = { speedFactors ->
                // The VM auto-resolves once every creature (DM + players) has a speed factor.
                speedFactors.forEach { (id, sf) ->
                    lastSpeedFactors[id] = sf.toString()
                    viewModel.setSpeedFactor(id, sf)
                }
                showNewRound = false
            },
            onDismiss = { showNewRound = false },
        )
    }

    val hpCreature = hpDialogFor?.let { id -> state.creatures.firstOrNull { it.id == id } }
    if (hpCreature != null) {
        HpDialog(
            creature = hpCreature,
            onApply = { delta ->
                viewModel.applyHpChange(hpCreature.id, delta)
                hpDialogFor = null
            },
            onDismiss = { hpDialogFor = null },
        )
    }
    }
}

@Composable
private fun CreatureListHeader() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp, start = 8.dp, end = 8.dp),
    ) {
        HeaderCell("Name", Modifier.weight(3f))
        HeaderCell("HP", Modifier.weight(2f))
        HeaderCell("Init", Modifier.weight(1f))
        HeaderCell("", Modifier.weight(1f))
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun CreatureRow(
    creature: Creature,
    phase: RoundPhase,
    onEditHp: () -> Unit,
    onRemove: () -> Unit,
) {
    // While collecting, a creature with no speed factor yet is still being waited on.
    val initLabel = when {
        creature.initiative != null -> creature.initiative.toString()
        phase == RoundPhase.CollectingSpeedFactors && creature.speedFactor == null -> "…"
        else -> "—"
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(creature.name, modifier = Modifier.weight(3f))
            TextButton(onClick = onEditHp, modifier = Modifier.weight(2f)) {
                Text("${creature.currentHp} / ${creature.maxHp}")
            }
            Text(initLabel, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onRemove, modifier = Modifier.weight(1f)) { Text("Remove") }
        }
    }
}
