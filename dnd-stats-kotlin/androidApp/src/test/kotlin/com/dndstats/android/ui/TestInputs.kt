package com.dndstats.android.ui

import com.dndstats.usecases.AbilityOption
import com.dndstats.usecases.ActionCostOption
import com.dndstats.usecases.FeatureInput
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.UsesOption

fun fixedFeature(name: String, cost: ActionCostOption, uses: Int = 1) =
    FeatureInput(name, cost, UsesOption.FIXED, uses, AbilityOption.CHARISMA, RechargeOption.SHORT_REST)
