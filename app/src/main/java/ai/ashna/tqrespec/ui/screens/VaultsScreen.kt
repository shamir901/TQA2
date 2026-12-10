package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.data.VaultEntry
import ai.ashna.tqrespec.ui.MainViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

@Composable
fun VaultsScreen(viewModel: MainViewModel) {
    val vaults by viewModel.vaults.collectAsState()

    var newVaultName by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<VaultEntry?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Vaults", style = MaterialTheme.typography.titleLarge)
        Text("TQVault-compatible vault storage (Vaults/*.vault).",
             style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newVaultName,
                onValueChange = { newVaultName = it },
                label = { Text("New vault name") },
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (newVaultName.isNotBlank()) {
                        viewModel.createVault(newVaultName.trim())
                        newVaultName = ""
                    }
                }
            ) { Text("Create") }
        }
        Spacer(Modifier.height(16.dp))

        LazyColumn {
            items(vaults, key = { it.fileName }) { vault ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(vault.name, modifier = Modifier.weight(1f))
                    IconButton(onClick = { deleteTarget = vault }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete vault")
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This permanently removes the vault file. Items will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteVault(target)
                    deleteTarget = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}
