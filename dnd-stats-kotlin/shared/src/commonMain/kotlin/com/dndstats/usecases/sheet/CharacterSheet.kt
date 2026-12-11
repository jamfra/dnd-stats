package com.dndstats.usecases.sheet

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.ClassOption
import com.dndstats.usecases.DamageTypeOption
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption
import com.dndstats.usecases.WeaponAbilityOption
import com.dndstats.usecases.character.CharacterInput
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.play.ActiveConditions
import kotlin.uuid.Uuid

data class CharacterSheet(
    val name: String,
    val species: String,
    val level: Int,
    val characterClass: ClassOption,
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
    val actionCost: ActionCostOption?,
    val healing: String?,
    val healingAverage: Int?,
    val healingDiceCount: Int?,
    val healingDieSize: Int?,
    val healingBonus: Int?,
)

data class SpellcastingSummary(
    val ability: AbilityOption,
    val saveDc: Int,
    val attackBonus: Int,
    val pactMagic: Boolean,
    val recharge: RechargeOption,
    val slots: List<SlotSummary>,
)

data class SlotSummary(val level: Int, val max: Int, val remaining: Int)

data class FeatureSummary(
    val id: Uuid,
    val name: String,
    val actionCost: ActionCostOption,
    val uses: UsesOption,
    val fixedUses: Int,
    val ability: AbilityOption,
    val recharge: RechargeOption,
    val maxUses: Int,
    val remainingUses: Int,
)

data class WeaponSummary(
    val id: Uuid,
    val name: String,
    val diceCount: Int,
    val dieSize: Int,
    val damageDice: String,
    val damageType: DamageTypeOption,
    val ability: WeaponAbilityOption,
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
    val damageType: DamageTypeOption,
)

data class AbilityStat(
    val score: Int,
    val modifier: Int,
    val savingThrow: Int,
    val proficient: Boolean,
)
