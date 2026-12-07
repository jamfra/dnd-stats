package com.dndstats.android.ui

import com.dndstats.android.ui.charactersheet.ConditionChip

private val CONDITION_SUMMARIES = mapOf(
    "Blinded" to "You can't see. Attacks against you have advantage, and your attacks have disadvantage. " +
        "Checks that rely on sight fail.",
    "Charmed" to "You can't attack the charmer or target them with harmful effects, " +
        "and the charmer has advantage on social checks with you.",
    "Deafened" to "You can't hear, and checks that rely on hearing fail.",
    "Frightened" to "You have disadvantage on checks and attacks while the source of your fear is in sight, " +
        "and you can't willingly move closer to it.",
    "Grappled" to "Your speed is 0. It ends if the grappler is incapacitated or you're moved out of their reach.",
    "Incapacitated" to "You can't take actions or reactions.",
    "Invisible" to "You can't be seen without magic or a special sense. " +
        "Attacks against you have disadvantage, and your attacks have advantage.",
    "Paralyzed" to "You're incapacitated and can't move or speak. You fail Strength and Dexterity saves. " +
        "Attacks against you have advantage, and hits from within 5 feet are critical hits.",
    "Petrified" to "You're turned to stone: incapacitated, unaware and weightless. You fail Strength and Dexterity saves, " +
        "attacks against you have advantage, and you resist all damage.",
    "Poisoned" to "You have disadvantage on attack rolls and ability checks.",
    "Prone" to "You can only crawl unless you stand up, and your attacks have disadvantage. " +
        "Attacks from within 5 feet have advantage against you; attacks from further away have disadvantage.",
    "Restrained" to "Your speed is 0. Attacks against you have advantage, your attacks have disadvantage, " +
        "and you have disadvantage on Dexterity saves.",
    "Stunned" to "You're incapacitated, can't move and can only speak falteringly. You fail Strength and Dexterity saves, " +
        "and attacks against you have advantage.",
    "Unconscious" to "You're incapacitated, can't move or speak, and drop what you're holding and fall prone. " +
        "You fail Strength and Dexterity saves. Attacks against you have advantage, " +
        "and hits from within 5 feet are critical hits.",
)

private val EXHAUSTION_EFFECTS = listOf(
    "Disadvantage on ability checks",
    "Speed halved",
    "Disadvantage on attack rolls and saving throws",
    "Hit point maximum halved",
    "Speed reduced to 0",
    "Death",
)

private const val CONCENTRATION_SUMMARY = "You lose concentration if you cast another concentration spell, " +
    "are incapacitated or killed, or fail a Constitution save after taking damage (DC 10 or half the damage, whichever is higher)."

fun ConditionChip.referenceText(): String = when (this) {
    is ConditionChip.Condition -> CONDITION_SUMMARIES[name].orEmpty()
    is ConditionChip.Exhaustion -> exhaustionText(level)
    is ConditionChip.Concentration -> CONCENTRATION_SUMMARY
}

fun exhaustionText(level: Int): String =
    EXHAUSTION_EFFECTS.take(level).mapIndexed { index, effect -> "${index + 1}. $effect" }.joinToString("\n") +
        if (level > 0) "\nEffects add up with each level." else ""
