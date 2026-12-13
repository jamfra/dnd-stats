package com.dndstats.domain

private const val UNARMOURED_BASE = 10

internal fun armourClass(override: Int?, dexterity: AbilityScore): Int = override ?: unarmouredArmourClass(dexterity)

internal fun unarmouredArmourClass(dexterity: AbilityScore): Int = UNARMOURED_BASE + dexterity.modifier
