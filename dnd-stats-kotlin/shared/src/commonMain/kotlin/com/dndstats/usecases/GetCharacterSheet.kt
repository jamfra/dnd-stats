package com.dndstats.usecases

import com.dndstats.domain.Attack
import com.dndstats.domain.Character
import com.dndstats.domain.Feature
import com.dndstats.domain.Item
import com.dndstats.domain.Recharge
import com.dndstats.domain.ScoreName
import com.dndstats.domain.Spellcasting
import com.dndstats.domain.UsesFormula
import com.dndstats.domain.UsesKind
import com.dndstats.domain.attackWith
import com.dndstats.domain.currentHitPoints
import com.dndstats.domain.hitDieSize
import com.dndstats.domain.maxUses
import com.dndstats.domain.remainingHitDice
import com.dndstats.domain.remainingUses
import com.dndstats.domain.spellcasting
import com.dndstats.domain.temporaryHitPoints
import kotlin.uuid.Uuid

class GetCharacterSheet(private val store: CharacterStore) {
    data class Input(val id: Uuid)

    sealed interface Output {
        data class Found(val sheet: CharacterSheet) : Output

        data object NotFound : Output
    }

    data class CharacterSheet(
        val name: String,
        val species: String,
        val level: Int,
        val characterClass: String,
        val proficiencyBonus: Int,
        val abilityScores: Map<String, AbilityStat>,
        val hitpoints: Int,
        val currentHitpoints: Int,
        val temporaryHitpoints: Int,
        val armourClass: Int,
        val armourClassOverride: Int? = null,
        val speed: Int = CharacterInput.DEFAULT_SPEED,
        val equipped: EquippedWeapon? = null,
        val weapons: List<WeaponSummary> = emptyList(),
        val conditions: ActiveConditions = ActiveConditions(),
        val features: List<FeatureSummary> = emptyList(),
        val combat: CombatState? = null,
        val spellcasting: SpellcastingSummary? = null,
        val items: List<ItemSummary> = emptyList(),
        val hitDice: HitDiceSummary = HitDiceSummary(0, 0, 0),
    )

    data class HitDiceSummary(val dieSize: Int, val total: Int, val remaining: Int)

    data class ItemSummary(
        val id: Uuid,
        val name: String,
        val count: Int,
        val actionCost: String?,
        val healing: String?,
        val healingAverage: Int?,
        val healingDiceCount: Int?,
        val healingDieSize: Int?,
        val healingBonus: Int?,
    )

    data class SpellcastingSummary(
        val ability: String,
        val saveDc: Int,
        val attackBonus: Int,
        val pactMagic: Boolean,
        val recharge: String,
        val slots: List<SlotSummary>,
    )

    data class SlotSummary(val level: Int, val max: Int, val remaining: Int)

    data class FeatureSummary(
        val id: Uuid,
        val name: String,
        val actionCost: String,
        val uses: String,
        val fixedUses: Int,
        val ability: String,
        val recharge: String,
        val maxUses: Int,
        val remainingUses: Int,
    )

    data class WeaponSummary(
        val id: Uuid,
        val name: String,
        val diceCount: Int,
        val dieSize: Int,
        val damageDice: String,
        val damageType: String,
        val ability: String,
        val magicBonus: Int,
        val proficient: Boolean,
        val attackBonus: Int,
        val damageBonus: Int,
    )

    data class EquippedWeapon(
        val weaponId: Uuid,
        val name: String,
        val attackBonus: Int,
        val damageDice: String,
        val damageBonus: Int,
        val damageType: String,
    )

    data class AbilityStat(
        val score: Int,
        val modifier: Int,
        val savingThrow: Int,
        val proficient: Boolean,
    )

    fun execute(input: Input): Output = store.get(input.id)?.let { Output.Found(it.toSheet()) } ?: Output.NotFound

    private fun Character.toSheet(): CharacterSheet {
        val info = details()

        val abilityScores = ScoreName.entries.associate { scoreName ->
            val stat = getStat(scoreName)
            scoreName.name.lowercase() to AbilityStat(
                score = stat.score,
                modifier = stat.modifier,
                savingThrow = stat.savingThrow,
                proficient = stat.proficient,
            )
        }

        return CharacterSheet(
            name = info.name,
            species = info.species,
            level = info.level,
            characterClass = info.characterClass.displayName,
            proficiencyBonus = proficiencyBonus(),
            abilityScores = abilityScores,
            hitpoints = hitpoints(),
            currentHitpoints = currentHitPoints(),
            temporaryHitpoints = temporaryHitPoints(),
            armourClass = armourClass(),
            armourClassOverride = info.armourClassOverride,
            speed = info.speed,
            equipped = equippedWeapon()?.let { attackWith(it).toEquippedWeapon() },
            weapons = weapons().map { attackWith(it).toWeaponSummary() },
            conditions = playState.activeConditions(),
            features = features.map { it.toSummary(this) },
            combat = playState.combat?.toState(),
            spellcasting = spellcasting()?.toSummary(),
            items = items.map { it.toSummary() },
            hitDice = HitDiceSummary(hitDieSize(), info.level, remainingHitDice()),
        )
    }

    private fun Attack.toWeaponSummary() = WeaponSummary(
        id = weapon.id,
        name = weapon.name,
        diceCount = weapon.damageDice.count,
        dieSize = weapon.damageDice.dieSize,
        damageDice = weapon.damageDice.toString(),
        damageType = weapon.damageType.displayName,
        ability = weapon.ability.displayName,
        magicBonus = weapon.magicBonus,
        proficient = weapon.proficient,
        attackBonus = attackBonus,
        damageBonus = damageBonus,
    )

    private fun Attack.toEquippedWeapon() = EquippedWeapon(
        weaponId = weapon.id,
        name = weapon.name,
        attackBonus = attackBonus,
        damageDice = weapon.damageDice.toString(),
        damageBonus = damageBonus,
        damageType = weapon.damageType.displayName,
    )

    private fun Feature.toSummary(character: Character) = FeatureSummary(
        id = id,
        name = name,
        actionCost = actionCost.displayName,
        uses = when (uses) {
            is UsesFormula.Fixed -> UsesKind.FIXED.displayName
            UsesFormula.CharacterLevel -> UsesKind.CHARACTER_LEVEL.displayName
            is UsesFormula.AbilityModifier -> UsesKind.ABILITY_MODIFIER.displayName
        },
        fixedUses = (uses as? UsesFormula.Fixed)?.uses ?: 1,
        ability = (uses as? UsesFormula.AbilityModifier)?.ability?.displayName ?: ScoreName.CHARISMA.displayName,
        recharge = recharge.displayName,
        maxUses = character.maxUses(this),
        remainingUses = character.remainingUses(this),
    )

    private fun Spellcasting.toSummary() = SpellcastingSummary(
        ability = ability.displayName,
        saveDc = saveDc,
        attackBonus = attackBonus,
        pactMagic = pactMagic,
        recharge = if (pactMagic) Recharge.SHORT_REST.displayName else Recharge.LONG_REST.displayName,
        slots = slots.map { SlotSummary(it.level, it.max, it.remaining) },
    )

    private fun Item.toSummary() = ItemSummary(
        id = id,
        name = name,
        count = count,
        actionCost = actionCost?.displayName,
        healing = healing?.toString(),
        healingAverage = healing?.average(),
        healingDiceCount = healing?.diceCount,
        healingDieSize = healing?.dieSize,
        healingBonus = healing?.bonus,
    )
}
