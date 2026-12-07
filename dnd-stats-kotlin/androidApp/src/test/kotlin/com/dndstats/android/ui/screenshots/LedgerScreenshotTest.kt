package com.dndstats.android.ui.screenshots

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.dndstats.android.ui.characterform.CharacterFormContent
import com.dndstats.android.ui.characterform.CharacterFormUiState
import com.dndstats.android.ui.characterlist.CharacterListContent
import com.dndstats.android.ui.characterlist.CharacterListUiState
import com.dndstats.android.ui.charactersheet.AddConditionContent
import com.dndstats.android.ui.charactersheet.CharacterSheetContent
import com.dndstats.android.ui.charactersheet.CharacterSheetUiState
import com.dndstats.android.ui.charactersheet.SheetTab
import com.dndstats.android.ui.featureform.FeatureFormContent
import com.dndstats.android.ui.hitpoints.HitPointFormContent
import com.dndstats.android.ui.itemform.ItemFormContent
import com.dndstats.android.ui.rest.RestContent
import com.dndstats.android.ui.theme.DndStatsTheme
import com.dndstats.android.ui.weaponform.WeaponFormContent
import com.dndstats.usecases.GetCharacterSheet
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xhdpi")
class LedgerScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String, content: @Composable () -> Unit) {
        compose.setContent { DndStatsTheme(content) }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun `character list with rows`() = capture("character_list") {
        CharacterListContent(CharacterListUiState(SampleData.characters), SampleData.listActions)
    }

    @Test
    fun `character list when empty`() = capture("character_list_empty") {
        CharacterListContent(CharacterListUiState(), SampleData.listActions)
    }

    @Test
    fun `sheet stats tab`() = capture("sheet_stats") {
        sheet(SampleData.brakka, SheetTab.STATS)
    }

    @Test
    fun `sheet gear tab with an equipped weapon and items`() = capture("sheet_gear_equipped") {
        sheet(SampleData.brakka, SheetTab.GEAR)
    }

    @Test
    fun `sheet gear tab with nothing equipped`() = capture("sheet_gear_unequipped") {
        sheet(SampleData.brakkaUnequipped, SheetTab.GEAR)
    }

    @Test
    fun `sheet actions tab grouped by action economy`() = capture("sheet_actions") {
        sheet(SampleData.brakka, SheetTab.ACTIONS)
    }

    @Test
    fun `sheet spells tab for a wizard`() = capture("sheet_spells") {
        sheet(SampleData.ilse, SheetTab.SPELLS)
    }

    @Test
    fun `sheet log tab with sessions and undo`() = capture("sheet_log") {
        CharacterSheetContent(
            CharacterSheetUiState.Success(SampleData.brakkaInCombat, selectedTab = SheetTab.LOG, log = SampleData.log),
            SampleData.sheetActions,
            {},
            {},
        )
    }

    @Test
    fun `sheet actions tab in turn mode`() = capture("sheet_actions_combat") {
        sheet(SampleData.brakkaInCombat, SheetTab.ACTIONS)
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `feature form bottom sheet with the preview bar`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.ACTIONS)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    FeatureFormContent(SampleData.featureForm, SampleData.featureFormActions)
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/feature_form.png")
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `short rest bottom sheet with hit dice and preview`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.STATS)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    RestContent(SampleData.restForm, SampleData.restFormActions)
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/rest_form.png")
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `item form bottom sheet with the healing preview`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.GEAR)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    ItemFormContent(SampleData.itemForm, SampleData.itemFormActions)
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/item_form.png")
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `weapon form bottom sheet with the preview bar`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.GEAR)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    WeaponFormContent(SampleData.weaponForm, SampleData.weaponFormActions, onDelete = {})
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/weapon_form.png")
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `damage form bottom sheet with the preview bar`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.STATS)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    HitPointFormContent(SampleData.damageForm, SampleData.hitPointFormActions)
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/damage_form.png")
    }

    @OptIn(ExperimentalMaterial3Api::class, ExperimentalRoborazziApi::class)
    @Test
    fun `add condition bottom sheet`() {
        compose.setContent {
            DndStatsTheme {
                sheet(SampleData.brakka, SheetTab.STATS)
                ModalBottomSheet(
                    onDismissRequest = {},
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    shape = RectangleShape,
                ) {
                    AddConditionContent(SampleData.brakka.conditions, null, SampleData.conditionActions)
                }
            }
        }
        compose.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/add_condition.png")
    }

    @Test
    fun `character form with the armour class override on`() = capture("character_form_override_on") {
        characterForm(SampleData.characterFormOverrideOn)
    }

    @Test
    fun `character form with the armour class override off`() = capture("character_form_override_off") {
        characterForm(SampleData.characterFormOverrideOff)
    }

    @Composable
    private fun sheet(sheet: GetCharacterSheet.CharacterSheet, tab: SheetTab) =
        CharacterSheetContent(CharacterSheetUiState.Success(sheet, selectedTab = tab), SampleData.sheetActions, {}, {})

    @Composable
    private fun characterForm(state: CharacterFormUiState) =
        CharacterFormContent(state, SampleData.characterFormActions, onNavigateBack = {})
}
