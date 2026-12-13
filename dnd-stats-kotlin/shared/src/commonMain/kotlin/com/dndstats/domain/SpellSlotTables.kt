package com.dndstats.domain

object SpellSlotTables {
    private val FULL_CASTER = listOf(
        listOf(2),
        listOf(3),
        listOf(4, 2),
        listOf(4, 3),
        listOf(4, 3, 2),
        listOf(4, 3, 3),
        listOf(4, 3, 3, 1),
        listOf(4, 3, 3, 2),
        listOf(4, 3, 3, 3, 1),
        listOf(4, 3, 3, 3, 2),
        listOf(4, 3, 3, 3, 2, 1),
        listOf(4, 3, 3, 3, 2, 1),
        listOf(4, 3, 3, 3, 2, 1, 1),
        listOf(4, 3, 3, 3, 2, 1, 1),
        listOf(4, 3, 3, 3, 2, 1, 1, 1),
        listOf(4, 3, 3, 3, 2, 1, 1, 1),
        listOf(4, 3, 3, 3, 2, 1, 1, 1, 1),
        listOf(4, 3, 3, 3, 3, 1, 1, 1, 1),
        listOf(4, 3, 3, 3, 3, 2, 1, 1, 1),
        listOf(4, 3, 3, 3, 3, 2, 2, 1, 1),
    )

    private val HALF_CASTER = listOf(
        emptyList(),
        listOf(2),
        listOf(3),
        listOf(3),
        listOf(4, 2),
        listOf(4, 2),
        listOf(4, 3),
        listOf(4, 3),
        listOf(4, 3, 2),
        listOf(4, 3, 2),
        listOf(4, 3, 3),
        listOf(4, 3, 3),
        listOf(4, 3, 3, 1),
        listOf(4, 3, 3, 1),
        listOf(4, 3, 3, 2),
        listOf(4, 3, 3, 2),
        listOf(4, 3, 3, 3, 1),
        listOf(4, 3, 3, 3, 1),
        listOf(4, 3, 3, 3, 2),
        listOf(4, 3, 3, 3, 2),
    )

    fun slots(casterType: CasterType, level: Level): Map<SpellLevel, Int> = when (casterType) {
        CasterType.FULL -> FULL_CASTER[level.value - 1].byLevel()
        CasterType.HALF -> HALF_CASTER[level.value - 1].byLevel()
        CasterType.PACT -> mapOf(pactSlotLevel(level) to pactSlotCount(level))
        CasterType.NONE -> emptyMap()
    }

    private val PACT_SLOT_COUNTS = listOf(1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4)

    private fun pactSlotCount(level: Level): Int = PACT_SLOT_COUNTS[level.value - 1]

    private fun pactSlotLevel(level: Level): SpellLevel = SpellLevel(minOf((level.value + 1) / 2, MAX_PACT_SLOT_LEVEL))

    private const val MAX_PACT_SLOT_LEVEL = 5

    private fun List<Int>.byLevel(): Map<SpellLevel, Int> = mapIndexed { index, count -> SpellLevel(index + 1) to count }.toMap()
}
