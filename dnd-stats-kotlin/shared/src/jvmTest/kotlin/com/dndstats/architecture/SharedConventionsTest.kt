package com.dndstats.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SharedConventionsTest {

    private val useCases = Konsist.scopeFromProduction()
        .classes()
        .withPackage("com.dndstats.usecases..")
        .filter { it.hasFunction { function -> function.name == "execute" } }

    @Test
    fun `use cases expose execute as their only public function`() {
        useCases.assertTrue { useCase ->
            useCase.functions(includeNested = false, includeLocal = false)
                .filter { it.hasPublicOrDefaultModifier }
                .map { it.name } == listOf("execute")
        }
    }

    @Test
    fun `use case execute takes nothing or its nested Input`() {
        useCases.assertTrue { useCase ->
            val parameters = useCase.functions(includeNested = false, includeLocal = false)
                .single { it.name == "execute" }
                .parameters
            parameters.isEmpty() ||
                (parameters.size == 1 && parameters.single().type.name == "Input" && useCase.hasClass { it.name == "Input" })
        }
    }

    @Test
    fun `use case execute returns nothing or its nested Output`() {
        useCases.assertTrue { useCase ->
            val returnType = useCase.functions(includeNested = false, includeLocal = false)
                .single { it.name == "execute" }
                .returnType
                ?.name
            returnType == null ||
                returnType == "Unit" ||
                (returnType == "Output" && (useCase.hasClass { it.name == "Output" } || useCase.hasInterface { it.name == "Output" }))
        }
    }

    @Test
    fun `every CharacterStore implementation runs the store contract tests`() {
        val contractTests = Konsist.scopeFromTest()
            .classes()
            .filter { it.hasParentWithName("CharacterStoreContractTest") }
            .map { it.name }

        Konsist.scopeFromProduction()
            .classes()
            .filter { it.hasParentWithName("CharacterStore") }
            .assertTrue { store -> "${store.name}Test" in contractTests }
    }

    @Test
    fun `domain and use cases do not depend on serialization`() {
        Konsist.scopeFromProduction()
            .files
            .withPackage("com.dndstats.domain..", "com.dndstats.usecases..")
            .assertFalse { file -> file.hasImport { it.hasNameStartingWith("kotlinx.serialization") } }
    }

    @Test
    fun `domain does not generate random ids`() {
        Konsist.scopeFromProduction()
            .files
            .withPackage("com.dndstats.domain..")
            .assertFalse { file -> file.text.contains("Uuid.random(") }
    }

    @Test
    fun `use cases report outcomes instead of throwing`() {
        Konsist.scopeFromProduction()
            .files
            .withPackage("com.dndstats.usecases..")
            .assertFalse { file -> Regex("""\bthrow\b""").containsMatchIn(file.text) }
    }

    @Test
    fun `domain and use cases define no exception types`() {
        Konsist.scopeFromProduction()
            .classes()
            .withPackage("com.dndstats.domain..", "com.dndstats.usecases..")
            .assertFalse {
                it.hasParentWithName(
                    "Exception",
                    "RuntimeException",
                    "IllegalStateException",
                    "IllegalArgumentException"
                )
            }
    }

    @Test
    fun `play state use cases record a log entry instead of saving directly`() {
        val playUseCases = setOf(
            "TakeDamage", "Heal", "GainTemporaryHitPoints", "AddCondition", "RemoveCondition", "SetExhaustionLevel",
            "StartConcentrating", "StopConcentrating", "UseFeature", "RestoreFeatureUse", "SpendSpellSlot", "RestoreSpellSlot",
            "UseItem", "AdjustItemCount", "ShortRest", "LongRest", "StartCombat", "StartTurn", "EndCombat",
        )
        val found = useCases.filter { it.name in playUseCases }
        assertEquals(playUseCases, found.map { it.name }.toSet())
        found.assertTrue { useCase ->
            val text = useCase.text
            ("store.play(" in text || "store.recordPlay(" in text) && "store.update(" !in text && "store.change(" !in text
        }
    }

    @Test
    fun `use cases change characters only through domain operations`() {
        val bypass = Regex("""withPlayState\(|(Character|\.copy)\([^)]*\b(playState|buildVersion)\s*=""")
        Konsist.scopeFromProduction()
            .files
            .withPackage("com.dndstats.usecases..")
            .assertFalse { file -> bypass.containsMatchIn(file.text) }
    }
}
