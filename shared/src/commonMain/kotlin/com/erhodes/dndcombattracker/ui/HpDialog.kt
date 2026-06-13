package com.erhodes.dndcombattracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.erhodes.dndcombattracker.model.Creature

/**
 * Lets the DM damage or heal a creature by an amount. The amount is applied as a delta
 * (`-amount` for Damage, `+amount` for Heal); the view model clamps the result to `0..maxHp`.
 */
@Composable
fun HpDialog(
    creature: Creature,
    onApply: (delta: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    val amount = amountText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${creature.name} — HP") },
        text = {
            Column {
                Text("Current: ${creature.currentHp} / ${creature.maxHp}")
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit) },
                    label = { Text("Amount") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { amount?.let { onApply(-it) } },
                    enabled = amount != null,
                ) { Text("Damage") }
                TextButton(
                    onClick = { amount?.let { onApply(it) } },
                    enabled = amount != null,
                ) { Text("Heal") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}
