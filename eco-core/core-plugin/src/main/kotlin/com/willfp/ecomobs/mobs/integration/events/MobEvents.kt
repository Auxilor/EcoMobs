package com.willfp.ecomobs.mobs.integration.events

import com.willfp.ecomobs.core.event.EventDispatcher
import com.willfp.ecomobs.mobs.service.MobService

/** Every mob event, each a listener for what it reacts to. */
class MobEvents(
    mobs: MobService,
    events: EventDispatcher
) {
    private val anyAttack = MobEventAnyAttack()

    private val all: List<MobEvent> = listOf(
        anyAttack,
        MobEventDamagePlayer(mobs),
        MobEventDeath(mobs, events),
        MobEventDespawn(),
        MobEventInteract(mobs),
        MobEventKill(mobs, events),
        MobEventKillPlayer(mobs, events),
        MobEventMeleeAttack(mobs, anyAttack),
        MobEventRangedAttack(mobs, anyAttack),
        MobEventSpawn(),
        MobEventTakeDamage(mobs)
    )

    fun all(): List<MobEvent> = all
}
