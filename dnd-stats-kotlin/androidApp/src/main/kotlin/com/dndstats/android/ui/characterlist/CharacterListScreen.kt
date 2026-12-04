package com.dndstats.android.ui.characterlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dndstats.usecases.ListCharacters
import kotlin.uuid.Uuid

@OptIn(ExperimentalMaterial3Api::class)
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

    Scaffold(
        topBar = { TopAppBar(title = { Text("Characters") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToCreate) {
                Icon(Icons.Default.Add, contentDescription = "Create character")
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                uiState.characters.isEmpty() -> EmptyCharacterList(onNavigateToCreate, Modifier.align(Alignment.Center))
                else -> CharacterList(uiState.characters, onNavigateToSheet, onDelete = viewModel::requestDelete)
            }
        }

        uiState.pendingDeleteId?.let { id ->
            DeleteCharacterDialog(
                name = uiState.characters.find { it.id == id }?.name,
                onConfirm = viewModel::confirmDelete,
                onDismiss = viewModel::cancelDelete,
            )
        }
    }
}

@Composable
private fun EmptyCharacterList(onNavigateToCreate: () -> Unit, modifier: Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("No characters yet")
        TextButton(onClick = onNavigateToCreate) {
            Text("Create your first character")
        }
    }
}

@Composable
private fun CharacterList(
    characters: List<ListCharacters.CharacterSummary>,
    onNavigateToSheet: (Uuid) -> Unit,
    onDelete: (Uuid) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(characters, key = { it.id.toString() }) { character ->
            CharacterRow(
                character = character,
                onClick = { onNavigateToSheet(character.id) },
                onDelete = { onDelete(character.id) },
            )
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

@Composable
private fun CharacterRow(
    character: ListCharacters.CharacterSummary,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(text = character.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${character.characterClass} · Level ${character.level}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete ${character.name}")
            }
        }
    }
}
