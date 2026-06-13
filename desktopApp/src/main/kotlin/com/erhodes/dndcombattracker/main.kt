package com.erhodes.dndcombattracker

import androidx.compose.runtime.remember
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.erhodes.dndcombattracker.ui.DmScreen

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "DnD Combat Tracker — DM",
    ) {
        val viewModel = remember { CombatViewModel() }
        DmScreen(viewModel)
    }
}
