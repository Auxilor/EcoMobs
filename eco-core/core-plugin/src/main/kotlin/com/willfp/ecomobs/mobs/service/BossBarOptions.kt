package com.willfp.ecomobs.mobs.service

import net.kyori.adventure.bossbar.BossBar

data class BossBarOptions(
    val color: BossBar.Color,
    val style: BossBar.Overlay,
    val radius: Double
)
