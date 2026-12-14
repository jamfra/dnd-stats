package com.dndstats.domain

data class SlotLevel(val level: SpellLevel, val max: Int, val remaining: Int)

data class Spellcasting(
    val ability: ScoreName,
    val saveDc: Int,
    val attackBonus: Int,
    val pactMagic: Boolean,
    val slots: List<SlotLevel>,
)

private const val SAVE_DC_BASE = 8

fun Character.maxSlots(): Map<SpellLevel, Int> = maxSlots(details)

fun Character.spellcasting(): Spellcasting? {
    val characterClass = details.characterClass
    val ability = characterClass.spellcastingAbility ?: return null
    val modifier = details.abilityScores.get(ability).modifier
    val attack = proficiencyBonus() + modifier
    return Spellcasting(
        ability = ability,
        saveDc = SAVE_DC_BASE + attack,
        attackBonus = attack,
        pactMagic = characterClass.casterType == CasterType.PACT,
        slots = maxSlots().map { (level, max) -> SlotLevel(level, max, max - playState.spentSlot(level)) },
    )
}

sealed interface SlotSpend {
    data class Spent(val character: Character) : SlotSpend

    data object NoSuchLevel : SlotSpend

    data object NoneLeft : SlotSpend
}

fun Character.spendSlot(level: SpellLevel): SlotSpend {
    val max = maxSlots()[level] ?: return SlotSpend.NoSuchLevel
    return if (playState.spentSlot(level) < max) SlotSpend.Spent(withPlayState(playState.spendSlot(level))) else SlotSpend.NoneLeft
}

sealed interface SlotRestore {
    data class Restored(val character: Character) : SlotRestore

    data object NoSuchLevel : SlotRestore
}

fun Character.restoreSlot(level: SpellLevel): SlotRestore =
    if (level in maxSlots()) SlotRestore.Restored(withPlayState(playState.restoreSlot(level))) else SlotRestore.NoSuchLevel

internal fun maxSlots(details: CharacterDetails): Map<SpellLevel, Int> =
    SpellSlotTables.slots(details.characterClass.casterType, details.level)
