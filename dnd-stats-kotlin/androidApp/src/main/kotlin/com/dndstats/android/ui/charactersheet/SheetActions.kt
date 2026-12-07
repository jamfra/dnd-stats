package com.dndstats.android.ui.charactersheet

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

class HitPointActions(val onDamage: () -> Unit, val onHeal: () -> Unit)

class SheetActions(
    val weapons: WeaponActions,
    val hitPoints: HitPointActions,
    val conditions: ConditionActions,
    val features: FeatureActions,
    val combat: CombatActions,
    val onSelectTab: (SheetTab) -> Unit,
)
