package com.dndstats.android.ui.characterlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.android.ui.components.ChipStyle
import com.dndstats.android.ui.components.Label
import com.dndstats.android.ui.components.LedgerButton
import com.dndstats.android.ui.components.LedgerChip
import com.dndstats.android.ui.components.LedgerRow
import com.dndstats.android.ui.label
import com.dndstats.android.ui.theme.LedgerText
import com.dndstats.usecases.character.ListCharacters
import kotlin.uuid.Uuid

@Composable
fun CharacterListScreen(
    viewModel: CharacterListViewModel,
    onNavigateToSheet: (Uuid) -> Unit,
    onNavigateToCreate: () -> Unit,
) {
    LifecycleResumeEffect(viewModel) {
        viewModel.loadCharacters()
        onPauseOrDispose { }
    }

    val uiState by viewModel.uiState.collectAsState()
    val actions = CharacterListActions(
        onOpen = onNavigateToSheet,
        onCreate = onNavigateToCreate,
        onDelete = viewModel::requestDelete,
        onConfirmDelete = viewModel::confirmDelete,
        onCancelDelete = viewModel::cancelDelete,
    )
    CharacterListContent(uiState, actions)
}

class CharacterListActions(
    val onOpen: (Uuid) -> Unit,
    val onCreate: () -> Unit,
    val onDelete: (Uuid) -> Unit,
    val onConfirmDelete: () -> Unit,
    val onCancelDelete: () -> Unit,
)

@Composable
fun CharacterListContent(uiState: CharacterListUiState, actions: CharacterListActions) {
    Scaffold(
        topBar = { ListTitle(uiState.characters.size) },
        bottomBar = { NewCharacterBar(actions.onCreate) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                uiState.characters.isEmpty() -> EmptyCharacterList(Modifier.align(Alignment.Center))
                else -> CharacterList(uiState.characters, actions.onOpen, onDelete = actions.onDelete)
            }
        }

        uiState.pendingDeleteId?.let { id ->
            DeleteCharacterDialog(
                name = uiState.characters.find { it.id == id }?.name,
                onConfirm = actions.onConfirmDelete,
                onDismiss = actions.onCancelDelete,
            )
        }
    }
}

@Composable
private fun ListTitle(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
    ) {
        Text("Characters", style = MaterialTheme.typography.headlineMedium)
        Label("$count")
    }
}

@Composable
private fun NewCharacterBar(onClick: () -> Unit) {
    Column(modifier = Modifier.navigationBarsPadding()) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        LedgerButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) { Text("New character") }
    }
}

@Composable
private fun EmptyCharacterList(modifier: Modifier) {
    Text("No characters yet", modifier = modifier, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun CharacterList(
    characters: List<ListCharacters.CharacterSummary>,
    onNavigateToSheet: (Uuid) -> Unit,
    onDelete: (Uuid) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(characters, key = { it.id.toString() }) { character ->
            LedgerRow(
                title = character.name,
                detail = "${character.species} ${character.characterClass.label()} · Lv ${character.level}",
                onClick = { onNavigateToSheet(character.id) },
                onLongClick = { onDelete(character.id) },
                onLongClickLabel = "Delete",
                footer = character.conditions.takeIf { it.isNotEmpty() }?.let { conditions -> { ConditionChips(conditions) } },
            ) {
                Text("AC ${character.armourClass} · ${character.currentHitpoints}/${character.hitpoints}", style = LedgerText.smallNumber)
            }
        }
    }
}

@Composable
private fun DeleteCharacterDialog(name: String?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete character") },
        text = { Text("Are you sure you want to delete ${name ?: "this character"}?") },
        confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConditionChips(conditions: List<String>) {
    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        conditions.forEach { LedgerChip(it, style = ChipStyle.OUTLINE, small = true) }
    }
}
