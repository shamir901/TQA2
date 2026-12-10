package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.data.CharacterEntry
import ai.ashna.tqrespec.ui.MainViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

@Composable
fun CharactersScreen(viewModel: MainViewModel, onPickSaveFolder: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Characters", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        if (uiState.characters.isEmpty()) {
            Text("No characters found. Make sure you picked the correct save folder.")
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onPickSaveFolder) { Text("Change save folder") }
        } else {
            LazyColumn {
                items(uiState.characters, key = { it.folderName }) { character ->
                    CharacterRow(character, viewModel, uiState.selected == character)
                }
            }
        }
        uiState.loaded?.let { loaded ->
            Spacer(Modifier.height(16.dp))
            ElevatedCard {
                Column(Modifier.padding(16.dp)) {
                    Text(loaded.data.playerName.ifEmpty { loaded.entry.name },
                         style = MaterialTheme.typography.titleMedium)
                    Text("Level ${loaded.data.currentLevel}")
                    Text("Money ${loaded.data.money}")
                    Text("Available attribute points: ${loaded.data.modifierPoints}")
                    Text("Available skill points: ${loaded.data.skillPoints}")
                }
            }
        }
    }
}

@Composable
private fun CharacterRow(character: CharacterEntry, viewModel: MainViewModel, selected: Boolean) {
    var archiveDialog by remember { mutableStateOf(false) }
    Card(
        onClick = { viewModel.selectCharacter(character) },
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = if (selected) CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ) else CardDefaults.cardColors()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(character.name, style = MaterialTheme.typography.titleMedium)
                if (character.isMobile) Text("Mobile save", style = MaterialTheme.typography.bodySmall)
                if (character.isArchived) Text("Archived", style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { archiveDialog = true }) {
                Icon(Icons.Filled.Delete, contentDescription = "Archive")
            }
        }
    }
    if (archiveDialog) {
        AlertDialog(
            onDismissRequest = { archiveDialog = false },
            title = { Text(if (character.isArchived) "Unarchive ${character.name}?" else "Archive ${character.name}?") },
            text = { Text("Archived characters are hidden from the game.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setArchived(character, !character.isArchived)
                    archiveDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { archiveDialog = false }) { Text("Cancel") } }
        )
    }
}
