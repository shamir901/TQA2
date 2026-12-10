package ai.ashna.tqrespec.ui.screens

import ai.ashna.tqrespec.core.PlayerBlockType
import ai.ashna.tqrespec.data.Attribute
import ai.ashna.tqrespec.data.GameRules
import ai.ashna.tqrespec.ui.LoadedCharacter
import ai.ashna.tqrespec.ui.MainViewModel
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.collectAsState

@Composable
fun AttributesScreen(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val loaded = uiState.loaded ?: run {
        NotLoadedHint()
        return
    }
    val attributes = loaded.data.attributes
    var availablePoints by remember(loaded) { mutableStateOf(loaded.data.modifierPoints) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Attributes", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Available points: $availablePoints", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(16.dp))

        AttributeRow("Health", attributes.health, availablePoints) { delta ->
            adjustAttribute(loaded, Attribute.HEALTH, delta)
            availablePoints -= delta
        }
        AttributeRow("Energy", attributes.energy, availablePoints) { delta ->
            adjustAttribute(loaded, Attribute.ENERGY, delta)
            availablePoints -= delta
        }
        AttributeRow("Strength", attributes.strength, availablePoints) { delta ->
            adjustAttribute(loaded, Attribute.STRENGTH, delta)
            availablePoints -= delta
        }
        AttributeRow("Dexterity", attributes.dexterity, availablePoints) { delta ->
            adjustAttribute(loaded, Attribute.DEXTERITY, delta)
            availablePoints -= delta
        }
        AttributeRow("Intelligence", attributes.intelligence, availablePoints) { delta ->
            adjustAttribute(loaded, Attribute.INTELLIGENCE, delta)
            availablePoints -= delta
        }

        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { viewModel.saveCharacter() },
            enabled = loaded.dataMap.isNotEmpty()
        ) {
            Text("Save")
        }
    }
}

@Composable
private fun NotLoadedHint() {
    Text("Select a character first (Characters tab).", modifier = Modifier.padding(16.dp))
}

/** Adjust an attribute via the parser's attribute block variables. */
private fun adjustAttribute(loaded: LoadedCharacter, attribute: Attribute, delta: Int) {
    val parser = loaded.data.parser
    val attrBlocks = parser.blockInfo.values
        .filter { it.blockType == PlayerBlockType.PLAYER_ATTRIBUTES }
    // attribute index order: 0 strength, 1 dexterity, 2 intelligence, 3 health, 4 energy
    val index = when (attribute) {
        Attribute.STRENGTH -> 0
        Attribute.DEXTERITY -> 1
        Attribute.INTELLIGENCE -> 2
        Attribute.HEALTH -> 3
        Attribute.ENERGY -> 4
    }
    for (block in attrBlocks) {
        val temps = block.variablesByName("temp")
        val variable = temps.getOrNull(index) ?: continue
        val current = variable.value as? Float ?: continue
        val step = GameRules.attributeStepIncrement(attribute)
        loaded.writer.changeFloat(variable, current + delta * step)
    }
    // adjust modifierPoints accordingly
    val pointsBlock = parser.blockInfo.values
        .firstOrNull { it.blockType == PlayerBlockType.PLAYER_LEVEL_POINTS }
    pointsBlock?.let { block ->
        val pointsVar = block.variablesByName("modifierPoints").firstOrNull() ?: return@let
        loaded.writer.changeInt(pointsVar, pointsVar.valueInt() - delta)
    }
}

@Composable
private fun AttributeRow(
    label: String,
    value: Float,
    availablePoints: Int,
    onAdjust: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(label)
            Text("$value", style = MaterialTheme.typography.bodySmall)
        }
        Row {
            OutlinedButton(onClick = { onAdjust(-1) }) { Text("−") }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { onAdjust(1) },
                enabled = availablePoints > 0
            ) { Text("+") }
        }
    }
}
