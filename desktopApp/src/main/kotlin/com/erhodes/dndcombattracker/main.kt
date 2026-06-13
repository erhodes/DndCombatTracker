package com.erhodes.dndcombattracker

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.erhodes.dndcombattracker.server.GameServer
import com.erhodes.dndcombattracker.ui.DmScreen

fun main() {
    val viewModel = CombatViewModel()
    val server = GameServer(viewModel).also { it.start() }

    application {
        Window(
            onCloseRequest = {
                server.stop()
                exitApplication()
            },
            title = "DnD Combat Tracker — DM",
        ) {
            DmScreen(viewModel, serverAddress = server.address)
        }
    }
}
