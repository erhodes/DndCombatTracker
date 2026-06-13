package com.erhodes.dndcombattracker

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform