package com.erhodes.dndcombattracker

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.erhodes.dndcombattracker.ui.PlayerApp

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport {
        PlayerApp()
    }
}
