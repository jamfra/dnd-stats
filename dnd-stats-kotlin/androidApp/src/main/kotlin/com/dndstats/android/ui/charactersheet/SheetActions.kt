package com.dndstats.android.ui.charactersheet

import kotlin.uuid.Uuid

class WeaponActions(
    val onAdd: () -> Unit,
    val onEdit: (Uuid) -> Unit,
    val onEquip: (Uuid) -> Unit,
    val onUnequip: () -> Unit,
)

class HitPointActions(val onDamage: () -> Unit, val onHeal: () -> Unit)

class SheetActions(val weapons: WeaponActions, val hitPoints: HitPointActions, val conditions: ConditionActions)
