package com.dndstats.domain

data class SlotLevel(val level: Int, val max: Int, val remaining: Int)

data class Spellcasting(
    val ability: ScoreName,
    val saveDc: Int,
    val attackBonus: Int,
    val pactMagic: Boolean,
    val slots: List<SlotLevel>,
)

private const val SAVE_DC_BASE = 8

fun Character.maxSlots(): Map<Int, Int> = maxSlots(details())

fun Character.spellcasting(): Spellcasting? {
    val characterClass = details().characterClass
    val ability = characterClass.spellcastingAbility ?: return null
    val modifier = details().abilityScores.get(ability).modifier
    val attack = proficiencyBonus() + modifier
    return Spellcasting(
        ability = ability,
        saveDc = SAVE_DC_BASE + attack,
        attackBonus = attack,
        pactMagic = characterClass.casterType == CasterType.PACT,
        slots = maxSlots().map { (level, max) -> SlotLevel(level, max, max - playState.spentSlot(level)) },
    )
}

fun Character.spendSlot(level: Int): Character? {
    val max = maxSlots()[level] ?: return null
    return if (playState.spentSlot(level) < max) withPlayState(playState.spendSlot(level)) else null
}

fun Character.restoreSlot(level: Int): Character = withPlayState(playState.restoreSlot(level))

internal fun maxSlots(details: CharacterDetails): Map<Int, Int> =
    SpellSlotTables.slots(details.characterClass.casterType, details.level)

internal fun clampSpentSlots(spentSlots: Map<Int, Int>, details: CharacterDetails): Map<Int, Int> {
    val max = maxSlots(details)
    return spentSlots.mapNotNull { (level, spent) ->
        val clamped = minOf(spent, max[level] ?: 0)
        if (clamped > 0) level to clamped else null
    }.toMap()
}
