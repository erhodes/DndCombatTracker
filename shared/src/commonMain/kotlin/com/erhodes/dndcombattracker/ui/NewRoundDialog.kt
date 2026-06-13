package com.erhodes.dndcombattracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.erhodes.dndcombattracker.model.Creature

/**
 * Collects a speed factor for each DM-controlled [creatures] entry. Initiative is rolled once
 * every field holds a (possibly negative) integer. In Milestone 2 player creatures supply their
 * own factors over the network, so they are not listed here.
 */
@Composable
fun NewRoundDialog(
    creatures: List<Creature>,
    initialSpeedFactors: Map<String, String> = emptyMap(),
    onConfirm: (speedFactors: Map<String, Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    // Seeded from the previous round's entries so each creature keeps its last speed factor.
    val entries = remember { mutableStateMapOf<String, String>().apply { putAll(initialSpeedFactors) } }

    val parsed: Map<String, Int>? = creatures
        .map { it.id to entries[it.id]?.toIntOrNull() }
        .takeIf { pairs -> pairs.all { it.second != null } }
        ?.associate { it.first to it.second!! }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Round — Speed Factors") },
        text = {
            Column {
                creatures.forEach { creature ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(creature.name, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = entries[creature.id] ?: "",
                            onValueChange = { input ->
                                // Allow an optional leading '-' for negative speed factors.
                                entries[creature.id] = input.filterIndexed { i, c ->
                                    c.isDigit() || (c == '-' && i == 0)
                                }
                            },
                            label = { Text("SF") },
                            singleLine = true,
                            modifier = Modifier.width(96.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.let(onConfirm) },
                enabled = parsed != null,
            ) { Text("Roll Initiative") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
