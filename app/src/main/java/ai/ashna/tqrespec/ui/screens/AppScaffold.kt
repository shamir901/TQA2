package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.ui.MainViewModel
import ai.ashna.tqrespec.ui.SaveState
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

/** Top-level destinations. */
enum class Destination(val label: String) {
    CHARACTERS("Characters"),
    ATTRIBUTES("Attributes"),
    SKILLS("Skills"),
    MISC("Misc"),
    VAULTS("Vaults")
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppScaffold(
    viewModel: MainViewModel,
    onPickSaveFolder: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedDestination by remember { mutableStateOf(Destination.CHARACTERS) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("TQ Respec") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Text("⟳")
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                Destination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = selectedDestination == dest,
                        onClick = { selectedDestination = dest },
                        icon = { destIcon(dest) },
                        label = { Text(dest.label) }
                    )
                }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (uiState.saveState is SaveState.NotConfigured) {
                FolderPicker(onPickSaveFolder)
            } else {
                when (selectedDestination) {
                    Destination.CHARACTERS -> CharactersScreen(viewModel, onPickSaveFolder)
                    Destination.ATTRIBUTES -> AttributesScreen(viewModel)
                    Destination.SKILLS -> SkillsScreen(viewModel)
                    Destination.MISC -> MiscScreen(viewModel)
                    Destination.VAULTS -> VaultsScreen(viewModel)
                }
            }
            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun destIcon(dest: Destination) {
    when (dest) {
        Destination.CHARACTERS -> Icon(Icons.Filled.Person, contentDescription = null)
        Destination.ATTRIBUTES -> Icon(Icons.Filled.Home, contentDescription = null)
        Destination.SKILLS -> Icon(Icons.Filled.Settings, contentDescription = null)
        Destination.MISC -> Icon(Icons.Filled.Home, contentDescription = null)
        Destination.VAULTS -> Icon(Icons.Filled.Storage, contentDescription = null)
    }
}

@Composable
fun FolderPicker(onPick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Welcome to TQ Respec for Android",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Pick your Titan Quest save folder (the folder that contains SaveData), e.g. " +
                "Documents/My Games/Titan Quest - Immortal Throne.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onPick) {
            Text("Choose save folder")
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "A backup of Player.chr is created automatically before every save.",
            style = MaterialTheme.typography.bodySmall
        )
    }
}
