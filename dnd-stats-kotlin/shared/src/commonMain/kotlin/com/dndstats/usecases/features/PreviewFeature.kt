package com.dndstats.usecases.features

import com.dndstats.domain.Feature
import com.dndstats.domain.Validated
import com.dndstats.domain.maxUses
import com.dndstats.usecases.CharacterStore
import com.dndstats.usecases.RechargeOption
import com.dndstats.usecases.toOption
import kotlin.uuid.Uuid

class PreviewFeature(private val store: CharacterStore) {
    data class Input(val characterId: Uuid, val feature: FeatureInput)

    sealed interface Output {
        data class Preview(val maxUses: Int, val recharge: RechargeOption) : Output

        data class Invalid(val errors: List<FeatureInputError>) : Output

        data object CharacterNotFound : Output
    }

    fun execute(input: Input): Output = when (val feature = input.feature.toFeature(Uuid.NIL)) {
        is Validated.Invalid -> Output.Invalid(feature.errors)
        is Validated.Valid -> preview(input.characterId, feature.value)
    }

    private fun preview(characterId: Uuid, feature: Feature): Output {
        val character = store.get(characterId) ?: return Output.CharacterNotFound
        return Output.Preview(character.maxUses(feature), feature.recharge.toOption())
    }
}
