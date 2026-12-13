package com.dndstats.domain

data class CharacterPreview(
    val modifiers: Map<ScoreName, Int>,
    val calculatedArmourClass: Int?,
    val armourClass: Int?,
    val maxHitPoints: HitPoints?,
    val proficiencyBonus: Int?,
    val hitDie: Die?,
    val savingThrows: List<ScoreName>,
) {
    companion object {
        fun of(scores: Map<ScoreName, Int>, characterClass: CharacterClass?, level: Int, armourClassOverride: Int?): CharacterPreview {
            val parsed = scores.mapNotNull { (name, score) -> AbilityScore.parse(score)?.let { name to it } }.toMap()
            val validLevel = Level.parse(level)
            val dexterity = parsed[ScoreName.DEXTERITY]
            val constitution = parsed[ScoreName.CONSTITUTION]
            val override = armourClassOverride?.takeIf { it in CharacterDetails.ARMOUR_CLASS_OVERRIDE_RANGE }
            return CharacterPreview(
                modifiers = parsed.mapValues { it.value.modifier },
                calculatedArmourClass = dexterity?.let(::unarmouredArmourClass),
                armourClass = dexterity?.let { armourClass(override, it) } ?: override,
                maxHitPoints = if (characterClass != null && validLevel != null && constitution != null) {
                    characterClass.maxHitPoints(validLevel, constitution)
                } else {
                    null
                },
                proficiencyBonus = validLevel?.proficiencyBonus,
                hitDie = characterClass?.hitDie,
                savingThrows = characterClass?.savingThrows.orEmpty(),
            )
        }
    }
}
