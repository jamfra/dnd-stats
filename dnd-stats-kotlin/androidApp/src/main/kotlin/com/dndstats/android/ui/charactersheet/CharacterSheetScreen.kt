package com.dndstats.android.ui.charactersheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.android.ui.components.BackTopBar
import com.dndstats.android.ui.featureform.FeatureFormSheet
import com.dndstats.android.ui.featureform.FeatureFormViewModel
import com.dndstats.android.ui.hitpoints.HealingItem
import com.dndstats.android.ui.hitpoints.HitPointFormSheet
import com.dndstats.android.ui.hitpoints.HitPointFormViewModel
import com.dndstats.android.ui.itemform.ItemFormSheet
import com.dndstats.android.ui.itemform.ItemFormViewModel
import com.dndstats.android.ui.rest.RestFormViewModel
import com.dndstats.android.ui.rest.RestSheet
import com.dndstats.android.ui.text
import com.dndstats.android.ui.weaponform.WeaponFormSheet
import com.dndstats.android.ui.weaponform.WeaponFormViewModel
import com.dndstats.usecases.GetCharacterSheet
import com.dndstats.usecases.HitPointChange
import com.dndstats.usecases.LogEvent
import kotlin.uuid.Uuid

private data class WeaponFormTarget(val weaponId: Uuid?, val key: String)

private data class HitPointFormTarget(val change: HitPointChange, val item: HealingItem?, val key: String)

private data class ItemFormTarget(val itemId: Uuid?, val key: String)

private data class FeatureFormTarget(val featureId: Uuid?, val key: String)

typealias WeaponFormViewModelProvider = @Composable (key: String, weaponId: Uuid?) -> WeaponFormViewModel

typealias HitPointFormViewModelProvider = @Composable (key: String, change: HitPointChange, item: HealingItem?) -> HitPointFormViewModel

typealias ItemFormViewModelProvider = @Composable (key: String, itemId: Uuid?) -> ItemFormViewModel

typealias RestFormViewModelProvider = @Composable (key: String) -> RestFormViewModel

typealias FeatureFormViewModelProvider = @Composable (key: String, featureId: Uuid?) -> FeatureFormViewModel

class SheetFormProviders(
    val weaponForm: WeaponFormViewModelProvider,
    val hitPointForm: HitPointFormViewModelProvider,
    val featureForm: FeatureFormViewModelProvider,
    val itemForm: ItemFormViewModelProvider,
    val restForm: RestFormViewModelProvider,
)

@Composable
fun CharacterSheetScreen(
    viewModel: CharacterSheetViewModel,
    forms: SheetFormProviders,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val openForms = remember { OpenForms() }

    LifecycleResumeEffect(viewModel) {
        viewModel.loadSheet()
        onPauseOrDispose { }
    }

    val actions = SheetActions(
        play = PlayActions(
            hitPoints = HitPointActions(
                onDamage = { openForms.openHitPoints(HitPointChange.DAMAGE) },
                onHeal = { openForms.openHitPoints(HitPointChange.HEALING) },
            ),
            conditions = viewModel.conditions,
            combat = viewModel.combat,
            onRest = openForms::openRest,
            onUndo = viewModel::undoLast,
            notices = NoticeActions(onUndoShown = viewModel::clearUndone, onMessageShown = viewModel::clearMessage),
        ),
        weapons = WeaponActions(
            onAdd = { openForms.openWeapon(null) },
            onEdit = { openForms.openWeapon(it) },
            onEquip = viewModel.weapons::equip,
            onUnequip = viewModel.weapons::unequip,
        ),
        features = FeatureActions(
            onAdd = { openForms.openFeature(null) },
            onEdit = { openForms.openFeature(it) },
            onUse = viewModel.resources::useFeature,
            onRestore = viewModel.resources::restoreFeatureUse,
        ),
        spells = SpellActions(onSpend = viewModel.resources::spendSlot, onRestore = viewModel.resources::restoreSlot),
        items = ItemActions(
            onAdd = { openForms.openItem(null) },
            onEdit = { openForms.openItem(it) },
            onUse = { item ->
                val average = item.healingAverage
                if (average == null) {
                    viewModel.items.use(item.id)
                } else {
                    openForms.openHitPoints(HitPointChange.HEALING, HealingItem(item.id, item.name, average))
                }
            },
            onAdjust = viewModel.items::adjust,
        ),
        onSelectTab = viewModel::selectTab,
    )
    CharacterSheetContent(uiState, actions, onNavigateBack, onNavigateToEdit)

    val success = uiState as? CharacterSheetUiState.Success ?: return
    SheetFormHosts(openForms, forms, viewModel)
    success.pendingDeleteWeapon?.let { weapon ->
        DeleteWeaponDialog(weapon, onConfirm = viewModel::confirmDeleteWeapon, onDismiss = viewModel::cancelDeleteWeapon)
    }
}

private class OpenForms {
    var weapon by mutableStateOf<WeaponFormTarget?>(null)
    var hitPoints by mutableStateOf<HitPointFormTarget?>(null)
    var feature by mutableStateOf<FeatureFormTarget?>(null)
    var item by mutableStateOf<ItemFormTarget?>(null)
    var rest by mutableStateOf<String?>(null)
    private var opened = 0

    fun openWeapon(weaponId: Uuid?) {
        weapon = WeaponFormTarget(weaponId, nextKey("weapon-form"))
    }

    fun openHitPoints(change: HitPointChange, item: HealingItem? = null) {
        hitPoints = HitPointFormTarget(change, item, nextKey("hit-point-form"))
    }

    fun openRest() {
        rest = nextKey("rest-form")
    }

    fun openItem(itemId: Uuid?) {
        item = ItemFormTarget(itemId, nextKey("item-form"))
    }

    fun openFeature(featureId: Uuid?) {
        feature = FeatureFormTarget(featureId, nextKey("feature-form"))
    }

    private fun nextKey(prefix: String): String {
        opened += 1
        return "$prefix-$opened"
    }
}

@Composable
private fun SheetFormHosts(openForms: OpenForms, forms: SheetFormProviders, viewModel: CharacterSheetViewModel) {
    openForms.weapon?.let { target ->
        WeaponFormHost(target, forms.weaponForm, viewModel) { openForms.weapon = null }
    }
    openForms.hitPoints?.let { target ->
        HitPointFormSheet(
            viewModel = forms.hitPointForm(target.key, target.change, target.item),
            onDismiss = { openForms.hitPoints = null },
            onApplied = {
                openForms.hitPoints = null
                viewModel.loadSheet()
            },
        )
    }
    openForms.rest?.let { key ->
        RestSheet(
            viewModel = forms.restForm(key),
            onDismiss = { openForms.rest = null },
            onRested = {
                openForms.rest = null
                viewModel.loadSheet()
            },
        )
    }
    openForms.item?.let { target ->
        ItemFormSheet(
            viewModel = forms.itemForm(target.key, target.itemId),
            onDismiss = { openForms.item = null },
            onSaved = {
                openForms.item = null
                viewModel.loadSheet()
            },
        )
    }
    openForms.feature?.let { target ->
        FeatureFormSheet(
            viewModel = forms.featureForm(target.key, target.featureId),
            onDismiss = { openForms.feature = null },
            onSaved = {
                openForms.feature = null
                viewModel.loadSheet()
            },
        )
    }
}

@Composable
fun CharacterSheetContent(
    uiState: CharacterSheetUiState,
    actions: SheetActions,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
) {
    val snackbar = remember { SnackbarHostState() }
    val success = uiState as? CharacterSheetUiState.Success
    UndoRemovedCondition(success?.conditions?.removed, snackbar, actions.play.conditions)
    UndoneMessage(success?.undone, snackbar, actions.play.notices.onUndoShown)
    ActionMessage(success?.message, snackbar, actions.play.notices.onMessageShown)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            BackTopBar("", onNavigateBack) {
                if (uiState is CharacterSheetUiState.Success) {
                    TextButton(onClick = actions.play.onRest) { Text("Rest") }
                    TextButton(onClick = onNavigateToEdit) { Text("Edit") }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (uiState) {
                is CharacterSheetUiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                is CharacterSheetUiState.Error -> Text(
                    text = uiState.message,
                    modifier = Modifier.align(Alignment.Center),
                    color = MaterialTheme.colorScheme.error,
                )
                is CharacterSheetUiState.Success -> SheetContent(uiState, actions)
            }
        }
    }
    if (success != null && success.conditions.addSheetOpen) {
        AddConditionSheet(success.sheet.conditions, success.conditions.error, actions.play.conditions)
    }
}

@Composable
private fun UndoneMessage(undone: LogEvent?, snackbar: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(undone) {
        if (undone == null) return@LaunchedEffect
        snackbar.showSnackbar("Undid: ${undone.text()}", duration = SnackbarDuration.Short)
        onShown()
    }
}

@Composable
private fun ActionMessage(message: String?, snackbar: SnackbarHostState, onShown: () -> Unit) {
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
        onShown()
    }
}

@Composable
private fun UndoRemovedCondition(removed: ConditionChip?, snackbar: SnackbarHostState, actions: ConditionActions) {
    LaunchedEffect(removed) {
        if (removed == null) return@LaunchedEffect
        val result = snackbar.showSnackbar("${removed.label} removed", actionLabel = "Undo", duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) actions.undoRemove() else actions.clearUndo()
    }
}

@Composable
private fun SheetContent(state: CharacterSheetUiState.Success, actions: SheetActions) {
    val sheet = state.sheet
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        SheetHeader(sheet, actions, Modifier.padding(bottom = 12.dp))
        ScrollableTabRow(selectedTabIndex = state.tabs.indexOf(state.visibleTab), edgePadding = 0.dp) {
            state.tabs.forEach { tab ->
                Tab(selected = tab == state.visibleTab, onClick = { actions.onSelectTab(tab) }, text = { Text(tab.title) })
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (state.visibleTab) {
                SheetTab.ACTIONS -> ActionsTab(sheet, state.actionSections, actions)
                SheetTab.STATS -> StatsTab(sheet)
                SheetTab.SPELLS -> sheet.spellcasting?.let { SpellsTab(it, actions.spells) }
                SheetTab.GEAR -> GearTab(sheet, actions.weapons, actions.items)
                SheetTab.LOG -> LogTab(state.log, actions.play.onUndo)
            }
        }
    }
}

@Composable
private fun WeaponFormHost(
    target: WeaponFormTarget,
    weaponFormViewModel: WeaponFormViewModelProvider,
    sheetViewModel: CharacterSheetViewModel,
    close: () -> Unit,
) {
    WeaponFormSheet(
        viewModel = weaponFormViewModel(target.key, target.weaponId),
        onDismiss = close,
        onSaved = {
            close()
            sheetViewModel.loadSheet()
        },
        onDelete = target.weaponId?.let { id ->
            {
                close()
                sheetViewModel.requestDeleteWeapon(id)
            }
        },
    )
}

@Composable
private fun DeleteWeaponDialog(weapon: GetCharacterSheet.WeaponSummary, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete weapon") },
        text = { Text("Are you sure you want to delete ${weapon.name}?") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
