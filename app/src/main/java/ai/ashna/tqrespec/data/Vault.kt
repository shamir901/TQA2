package ai.ashna.tqrespec.data

import ai.ashna.tqrespec.core.StashBlockType
import ai.ashna.tqrespec.save.stash.StashParser

/**
 * A TQVault-compatible vault: items organized in sacks, persisted as a
 * begin_block/end_block save file with .vault extension.
 */
class Vault(
    val entry: VaultEntry,
    val parser: StashParser
) {
    /** Sacks found in this vault (Main Vault layout: sacks of 8x8..16x8). */
    val sacks: List<VaultSack> by lazy {
        parser.blockInfo.values
            .sortedBy { it.start }
            .filter { it.variables.containsKey("sackWidth") }
            .map { VaultSack(
                width = it.variablesByName("sackWidth").firstOrNull()?.valueInt() ?: 0,
                height = it.variablesByName("sackHeight").firstOrNull()?.valueInt() ?: 0
            ) }
    }

    /** Number of items in the vault. */
    val itemCount: Int by lazy {
        parser.blockInfo.values
            .filter { it.blockType == StashBlockType.STASH_ITEM }
            .size
    }
}

/** A vault file entry (name on disk). */
data class VaultEntry(
    val name: String,
    val fileName: String
)

/** One sack (grid) of a vault. */
data class VaultSack(
    val width: Int,
    val height: Int
)

/** An item inside a vault/stash. */
data class VaultItem(
    val baseName: String,
    val prefixName: String,
    val suffixName: String,
    val relicName: String,
    val seed: Int,
    val var1: Int,
    val var2: Int,
    val xOffset: Int,
    val yOffset: Int
)
