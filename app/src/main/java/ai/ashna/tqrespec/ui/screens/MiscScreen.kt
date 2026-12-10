package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.core.PlayerBlockType
import ai.ashna.tqrespec.ui.LoadedCharacter
import ai.ashna.tqrespec.ui.MainViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

@Composable
fun MiscScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val loaded = uiState.loaded ?: run {
        Text("Select a character first (Characters tab).", modifier = Modifier.padding(16.dp))
        return
    }

    var moneyText by remember(loaded) { mutableStateOf(loaded.data.money.toString()) }
    var xpText by remember(loaded) { mutableStateOf(loaded.data.experiencePoints.toString()) }
    var levelText by remember(loaded) { mutableStateOf(loaded.data.currentLevel.toString()) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Misc", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = moneyText,
            onValueChange = { moneyText = it },
            label = { Text("Money") }
        )
        OutlinedTextField(
            value = xpText,
            onValueChange = { xpText = it },
            label = { Text("Experience points") }
        )
        OutlinedTextField(
            value = levelText,
            onValueChange = { levelText = it },
            label = { Text("Character level") }
        )

        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            applyMiscChanges(loaded, moneyText.toIntOrNull(), xpText.toIntOrNull(), levelText.toIntOrNull())
            viewModel.saveCharacter()
        }) { Text("Apply and Save") }
    }
}

private fun applyMiscChanges(
    loaded: LoadedCharacter,
    money: Int?,
    xp: Int?,
    level: Int?
) {
    val parser = loaded.data.parser
    val mainBlock = parser.blockInfo.values.firstOrNull { it.blockType == PlayerBlockType.PLAYER_MAIN }
    mainBlock?.let { block ->
        money?.let {
            block.variablesByName("money").firstOrNull()?.let { v ->
                loaded.writer.changeInt(v, it)
            }
        }
    }
    val levelBlock = parser.blockInfo.values.firstOrNull { it.blockType == PlayerBlockType.PLAYER_LEVEL_POINTS }
    levelBlock?.let { block ->
        xp?.let {
            block.variablesByName("currentStats.experiencePoints").firstOrNull()?.let { v ->
                loaded.writer.changeInt(v, it)
            }
        }
        level?.let {
            block.variablesByName("currentStats.charLevel").firstOrNull()?.let { v ->
                loaded.writer.changeInt(v, it)
            }
        }
    }
}
