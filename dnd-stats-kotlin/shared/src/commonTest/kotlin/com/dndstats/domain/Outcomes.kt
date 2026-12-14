package com.dndstats.domain

import kotlin.test.assertIs

fun CombatChange.changed(): Character = assertIs<CombatChange.Changed>(this).character

fun Movement.moved(): Character = assertIs<Movement.Moved>(this).character

fun FeatureUse.used(): Character = assertIs<FeatureUse.Used>(this).character

fun SlotSpend.spent(): Character = assertIs<SlotSpend.Spent>(this).character

fun SlotRestore.restored(): Character = assertIs<SlotRestore.Restored>(this).character

fun FeatureRestore.restored(): Character = assertIs<FeatureRestore.Restored>(this).character

fun ItemAdjustment.adjusted(): Character = assertIs<ItemAdjustment.Adjusted>(this).character

fun Equip.equipped(): Character = assertIs<Equip.Equipped>(this).character

fun slotsOf(vararg spent: Pair<Int, Int>): Map<SpellLevel, Int> = spent.associate { (level, count) -> SpellLevel(level) to count }
