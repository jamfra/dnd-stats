package com.dndstats.android.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.ext.list.withPackage
import com.lemonappdev.konsist.api.ext.list.withoutName
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.jupiter.api.Test

class AndroidArchitectureTest {

    private val androidFiles = Konsist.scopeFromProduction(moduleName = "androidApp").files

    @Test
    fun `ui does not depend on domain or gateways`() {
        androidFiles
            .withPackage("com.dndstats.android.ui..")
            .assertFalse { file ->
                file.hasImport { it.hasNameStartingWith("com.dndstats.domain") || it.hasNameStartingWith("com.dndstats.gateways") }
            }
    }

    @Test
    fun `only the application class wires gateways`() {
        androidFiles
            .withoutName("DndStatsApplication")
            .assertFalse { file -> file.hasImport { it.hasNameStartingWith("com.dndstats.gateways") } }
    }

    @Test
    fun `view models do not depend on compose`() {
        androidFiles
            .withNameEndingWith("ViewModel")
            .assertFalse { file -> file.hasImport { it.hasNameStartingWith("androidx.compose") } }
    }

    @Test
    fun `every view model has a test class`() {
        val testClassNames = Konsist.scopeFromTest(moduleName = "androidApp").classes().map { it.name }

        Konsist.scopeFromProduction(moduleName = "androidApp")
            .classes()
            .withNameEndingWith("ViewModel")
            .assertTrue { "${it.name}Test" in testClassNames }
    }
}
