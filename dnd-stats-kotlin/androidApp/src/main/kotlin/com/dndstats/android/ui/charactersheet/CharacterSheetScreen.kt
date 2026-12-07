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
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.android.ui.components.BackTopBar
import com.dndstats.android.ui.weaponform.WeaponFormSheet
import com.dndstats.android.ui.weaponform.WeaponFormViewModel
import com.dndstats.usecases.GetCharacterSheet
import kotlin.uuid.Uuid

private data class WeaponFormTarget(val weaponId: Uuid?, val key: String)

typealias WeaponFormViewModelProvider = @Composable (key: String, weaponId: Uuid?) -> WeaponFormViewModel

@Composable
fun CharacterSheetScreen(
    viewModel: CharacterSheetViewModel,
    weaponFormViewModel: WeaponFormViewModelProvider,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    var weaponForm by remember { mutableStateOf<WeaponFormTarget?>(null) }
    var formsOpened by remember { mutableIntStateOf(0) }
    val openWeaponForm = { weaponId: Uuid? ->
        formsOpened += 1
        weaponForm = WeaponFormTarget(weaponId, "weapon-form-$formsOpened")
    }

    LifecycleResumeEffect(viewModel) {
        viewModel.loadSheet()
        onPauseOrDispose { }
    }

    val actions = WeaponActions(
        onAdd = { openWeaponForm(null) },
        onEdit = { openWeaponForm(it) },
        onEquip = viewModel::equip,
        onUnequip = viewModel::unequip,
    )
    CharacterSheetContent(uiState, actions, onNavigateBack, onNavigateToEdit)

    val success = uiState as? CharacterSheetUiState.Success ?: return
    weaponForm?.let { target ->
        WeaponFormHost(target, weaponFormViewModel, viewModel) { weaponForm = null }
    }
    success.pendingDeleteWeapon?.let { weapon ->
        DeleteWeaponDialog(weapon, onConfirm = viewModel::confirmDeleteWeapon, onDismiss = viewModel::cancelDeleteWeapon)
    }
}

@Composable
fun CharacterSheetContent(
    uiState: CharacterSheetUiState,
    actions: WeaponActions,
    onNavigateBack: () -> Unit,
    onNavigateToEdit: () -> Unit,
    initialTab: SheetTab = SheetTab.STATS,
) {
    Scaffold(
        topBar = {
            BackTopBar("", onNavigateBack) {
                if (uiState is CharacterSheetUiState.Success) TextButton(onClick = onNavigateToEdit) { Text("Edit") }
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
                is CharacterSheetUiState.Success -> SheetContent(uiState.sheet, actions, initialTab)
            }
        }
    }
}

@Composable
private fun SheetContent(sheet: GetCharacterSheet.CharacterSheet, actions: WeaponActions, initialTab: SheetTab) {
    var selected by rememberSaveable { mutableStateOf(initialTab) }
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        SheetHeader(sheet, Modifier.padding(bottom = 12.dp))
        ScrollableTabRow(selectedTabIndex = selected.ordinal, edgePadding = 0.dp) {
            SheetTab.entries.forEach { tab ->
                Tab(selected = tab == selected, onClick = { selected = tab }, text = { Text(tab.title) })
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selected) {
                SheetTab.STATS -> StatsTab(sheet)
                SheetTab.WEAPONS -> WeaponsTab(sheet, actions)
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
