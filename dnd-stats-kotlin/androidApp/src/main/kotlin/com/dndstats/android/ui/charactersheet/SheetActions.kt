package com.dndstats.android.ui.charactersheet

import com.dndstats.usecases.GetCharacterSheet
import kotlin.uuid.Uuid

class WeaponActions(
    val onAdd: () -> Unit,
    val onEdit: (Uuid) -> Unit,
    val onEquip: (Uuid) -> Unit,
    val onUnequip: () -> Unit,
)

class FeatureActions(
    val onAdd: () -> Unit,
    val onEdit: (Uuid) -> Unit,
    val onUse: (Uuid) -> Unit,
    val onRestore: (Uuid) -> Unit,
)

class ItemActions(
    val onAdd: () -> Unit,
    val onEdit: (Uuid) -> Unit,
    val onUse: (GetCharacterSheet.ItemSummary) -> Unit,
    val onAdjust: (Uuid, Int) -> Unit,
)

class SpellActions(val onSpend: (Int) -> Unit, val onRestore: (Int) -> Unit)

class HitPointActions(val onDamage: () -> Unit, val onHeal: () -> Unit)

class PlayActions(
    val hitPoints: HitPointActions,
    val conditions: ConditionActions,
    val combat: CombatActions,
    val onRest: () -> Unit,
    val onUndo: () -> Unit,
    val notices: NoticeActions,
)

class NoticeActions(val onUndoShown: () -> Unit, val onMessageShown: () -> Unit)

class SheetActions(
    val play: PlayActions,
    val weapons: WeaponActions,
    val features: FeatureActions,
    val spells: SpellActions,
    val items: ItemActions,
    val onSelectTab: (SheetTab) -> Unit,
)
