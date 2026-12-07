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

    fun slots(casterType: CasterType, level: Int): Map<Int, Int> {
        require(level in CharacterDetails.LEVEL_RANGE) { "Level must be in ${CharacterDetails.LEVEL_RANGE}: $level" }
        return when (casterType) {
            CasterType.FULL -> FULL_CASTER[level - 1].byLevel()
            CasterType.HALF -> HALF_CASTER[level - 1].byLevel()
            CasterType.PACT -> mapOf(pactSlotLevel(level) to pactSlotCount(level))
            CasterType.NONE -> emptyMap()
        }
    }

    private val PACT_SLOT_COUNTS = listOf(1, 2, 2, 2, 2, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 4, 4, 4, 4)

    fun pactSlotCount(level: Int): Int = PACT_SLOT_COUNTS[level - 1]

    fun pactSlotLevel(level: Int): Int = minOf((level + 1) / 2, MAX_PACT_SLOT_LEVEL)

    private const val MAX_PACT_SLOT_LEVEL = 5

    private fun List<Int>.byLevel(): Map<Int, Int> = mapIndexed { index, count -> index + 1 to count }.toMap()
}
