package ai.ashna.tqrespec.save

import ai.ashna.tqrespec.core.BlockType
import ai.ashna.tqrespec.core.FileBlockType

/**
 * A begin_block..end_block region in the savegame file.
 * Ported from TQRespec's BlockInfo.java (GPL-3.0).
 */
class BlockInfo(
    var start: Int = -1,
    var end: Int = -1,
    var size: Int = -1,
    var parentOffset: Int = -1,
    var blockType: BlockType = FileBlockType.UNKNOWN,
    var variables: Map<String, List<VariableInfo>> = emptyMap()
) {
    fun variablesByName(name: String): List<VariableInfo> = variables[name] ?: emptyList()
}

/** Thrown when a savegame cannot be understood by the parser. */
class IncompatibleSavegameException(message: String) : Exception(message)

/** Thrown when a variable lookup or change is invalid. */
class InvalidVariableException(message: String) : Exception(message)
