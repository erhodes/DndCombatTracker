package com.erhodes.dndcombattracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.erhodes.dndcombattracker.RoundPhase
import com.erhodes.dndcombattracker.model.Creature
import com.erhodes.dndcombattracker.net.ConnectionStatus
import com.erhodes.dndcombattracker.net.PlayerClient
import com.erhodes.dndcombattracker.net.ServerMessage

@Composable
fun PlayerApp() {
    val client = remember { PlayerClient() }
    val state by client.state.collectAsState()

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (state.status == ConnectionStatus.Connected && state.snapshot != null) {
                    EncounterView(
                        snapshot = state.snapshot!!,
                        myCreatureId = state.creatureId,
                        onSubmit = client::submitSpeedFactor,
                    )
                } else {
                    ConnectScreen(
                        connecting = state.status == ConnectionStatus.Connecting,
                        error = state.error,
                        onConnect = client::connect,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectScreen(
    connecting: Boolean,
    error: String?,
    onConnect: (name: String, url: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("ws://localhost:8080/ws") }

    Column(
        modifier = Modifier.widthIn(max = 360.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Join the Encounter", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Character name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            label = { Text("Server address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onConnect(name.trim(), url.trim()) },
            enabled = name.isNotBlank() && url.isNotBlank() && !connecting,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(if (connecting) "Connecting…" else "Connect") }
        if (error != null) {
            Text(error, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun EncounterView(
    snapshot: ServerMessage.EncounterSnapshot,
    myCreatureId: String?,
    onSubmit: (Int) -> Unit,
) {
    val mine = snapshot.creatures.firstOrNull { it.id == myCreatureId }
    val needsSpeedFactor =
        snapshot.phase == RoundPhase.CollectingSpeedFactors && mine != null && mine.speedFactor == null
    // Remembered across rounds so the prompt re-opens pre-filled with the last value entered.
    var lastSpeedFactor by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 480.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val header = when (snapshot.phase) {
            RoundPhase.Idle -> "Waiting for the DM to start a round"
            RoundPhase.CollectingSpeedFactors -> "Round ${snapshot.round} — speed factors"
            RoundPhase.Resolved -> "Round ${snapshot.round} — initiative order"
        }
        Text(header, style = MaterialTheme.typography.titleMedium)

        if (needsSpeedFactor) {
            SpeedFactorPrompt(
                initial = lastSpeedFactor,
                onSubmit = { value ->
                    lastSpeedFactor = value.toString()
                    onSubmit(value)
                },
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(snapshot.creatures, key = { it.id }) { creature ->
                CreatureRow(creature, phase = snapshot.phase, isMine = creature.id == myCreatureId)
            }
        }
    }
}

@Composable
private fun SpeedFactorPrompt(initial: String, onSubmit: (Int) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val value = text.toIntOrNull()

    Card {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Your speed factor:", modifier = Modifier.weight(1f))
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    text = input.filterIndexed { i, c -> c.isDigit() || (c == '-' && i == 0) }
                },
                singleLine = true,
                modifier = Modifier.widthIn(max = 100.dp),
            )
            Button(onClick = { value?.let(onSubmit) }, enabled = value != null) { Text("Submit") }
        }
    }
}

@Composable
private fun CreatureRow(creature: Creature, phase: RoundPhase, isMine: Boolean) {
    val initLabel = when {
        creature.initiative != null -> creature.initiative.toString()
        phase == RoundPhase.CollectingSpeedFactors && creature.speedFactor == null -> "…"
        else -> "—"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = if (isMine) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                creature.name + if (isMine) " (you)" else "",
                modifier = Modifier.weight(1f),
                fontWeight = if (isMine) FontWeight.Bold else FontWeight.Normal,
            )
            Text("init $initLabel")
        }
    }
}
