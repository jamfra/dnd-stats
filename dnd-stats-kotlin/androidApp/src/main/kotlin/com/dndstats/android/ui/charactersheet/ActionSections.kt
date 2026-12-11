package com.dndstats.android.ui.charactersheet

import com.dndstats.android.ui.components.damage
import com.dndstats.android.ui.label
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.combat.CombatState
import com.dndstats.usecases.combat.Slot
import com.dndstats.usecases.sheet.CharacterSheet
import com.dndstats.usecases.sheet.FeatureSummary
import com.dndstats.usecases.sheet.ItemSummary

enum class ActionEconomy(val cost: ActionCostOption, val limit: String?, val slot: Slot?) {
    ACTION(ActionCostOption.ACTION, "1 per turn", Slot.ACTION),
    BONUS_ACTION(ActionCostOption.BONUS_ACTION, "1 per turn", Slot.BONUS_ACTION),
    REACTION(ActionCostOption.REACTION, "1 per round", Slot.REACTION),
    FREE(ActionCostOption.FREE, null, null),
    ;

    val label: String get() = cost.label()
}

sealed interface ActionRow {
    data class Attack(val weapon: String, val detail: String, val attackBonus: Int) : ActionRow

    data class OpportunityAttack(val weapon: String, val attackBonus: Int) : ActionRow

    data class Feature(val feature: FeatureSummary) : ActionRow

    data class Item(val item: ItemSummary) : ActionRow
}

data class ActionSection(val economy: ActionEconomy, val rows: List<ActionRow>, val spent: Boolean = false)

fun CombatState.isUsed(slot: Slot): Boolean = when (slot) {
    Slot.ACTION -> actionUsed
    Slot.BONUS_ACTION -> bonusUsed
    Slot.REACTION -> reactionUsed
}

fun CharacterSheet.actionSections(): List<ActionSection> {
    val attack = equipped?.let {
        ActionRow.Attack(it.name, "${damage(it.damageDice, it.damageBonus)} ${it.damageType.label()}", it.attackBonus)
    }
    val opportunity = equipped?.let { ActionRow.OpportunityAttack(it.name, it.attackBonus) }
    return ActionEconomy.entries.map { economy ->
        val weaponRows = when (economy) {
            ActionEconomy.ACTION -> listOfNotNull(attack)
            ActionEconomy.REACTION -> listOfNotNull(opportunity)
            else -> emptyList()
        }
        val featureRows = features.filter { it.actionCost == economy.cost }.map { ActionRow.Feature(it) }
        val itemRows = items.filter { it.actionCost == economy.cost && it.count > 0 }.map { ActionRow.Item(it) }
        val spent = economy.slot?.let { slot -> combat?.isUsed(slot) } ?: false
        ActionSection(economy, weaponRows + featureRows + itemRows, spent)
    }.filter { it.rows.isNotEmpty() }
}
