package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.core.PlayerBlockType
import ai.ashna.tqrespec.ui.LoadedCharacter
import ai.ashna.tqrespec.ui.MainViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

@Composable
fun SkillsScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val loaded = uiState.loaded ?: run {
        Text("Select a character first (Characters tab).", modifier = Modifier.padding(16.dp))
        return
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Skills", style = MaterialTheme.typography.titleLarge)
        Text("Available skill points: ${loaded.data.skillPoints}")
        Spacer(Modifier.height(8.dp))
        LazyColumn {
            items(loaded.data.skills, key = { it.name }) { skill ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(skill.name)
                        Text("Level ${skill.level}", style = MaterialTheme.typography.bodySmall)
                    }
                    Row {
                        OutlinedButton(onClick = { reclaimSkill(loaded, skill.name, 1) }) {
                            Text("Reclaim 1")
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { reclaimSkill(loaded, skill.name, skill.level) }) {
                            Text("Reclaim all")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { viewModel.saveCharacter() },
            enabled = loaded.dataMap.isNotEmpty()
        ) { Text("Save") }
    }
}

/** Give back skill points by reducing skillLevel. */
private fun reclaimSkill(
    loaded: LoadedCharacter,
    skillName: String,
    amount: Int
) {
    val parser = loaded.data.parser
    for (block in parser.blockInfo.values.filter { it.blockType == PlayerBlockType.PLAYER_SKILL }) {
        val nameVar = block.variablesByName("skillName").firstOrNull() ?: continue
        if (nameVar.valueString() != skillName) continue
        val levelVar = block.variablesByName("skillLevel").firstOrNull() ?: continue
        val newLevel = (levelVar.valueInt() - amount).coerceAtLeast(0)
        loaded.writer.changeInt(levelVar, newLevel)
    }
    // add points back
    val pointsBlock = parser.blockInfo.values
        .firstOrNull { it.blockType == PlayerBlockType.PLAYER_LEVEL_POINTS }
    pointsBlock?.let { block ->
        val pointsVar = block.variablesByName("skillPoints").firstOrNull() ?: return@let
        loaded.writer.changeInt(pointsVar, pointsVar.valueInt() + amount)
    }
}
