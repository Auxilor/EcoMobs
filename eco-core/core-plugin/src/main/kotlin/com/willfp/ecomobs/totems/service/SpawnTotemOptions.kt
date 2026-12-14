package com.willfp.ecomobs.totems.service

import com.willfp.ecomobs.api.mob.SpawnTotem
import wiki.ecohub.rules.condition.ConditionList

/** A mob's spawn totem, and what has to be true for it to work. */
data class SpawnTotemOptions(
    val conditions: ConditionList,
    val totem: SpawnTotem
)
