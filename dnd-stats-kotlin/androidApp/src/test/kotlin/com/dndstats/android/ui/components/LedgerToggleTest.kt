package com.dndstats.android.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LedgerToggleTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `toggle is announced as a switch and flips when tapped`() {
        compose.setContent {
            var checked by remember { mutableStateOf(false) }
            LedgerToggle(checked = checked, onCheckedChange = { checked = it })
        }
        val toggle = compose.onNode(isToggleable())

        toggle.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
        toggle.assertIsOff()
        toggle.performClick()
        toggle.assertIsOn()
    }
}
