package ai.ashna.tqrespec.save.stash

import ai.ashna.tqrespec.core.BlockType
import ai.ashna.tqrespec.save.BlockInfo
import ai.ashna.tqrespec.save.FileParser
import ai.ashna.tqrespec.save.FileVariable
import ai.ashna.tqrespec.save.VariableInfo

/**
 * Parses stash files (winsys.dxb / winsys.dxg) and TQVault-compatible vault
 * files (*.vault). Both share the same begin_block/end_block + variable
 * structure.
 * Save-file structure ported from TQRespec's StashParser.java (GPL-3.0),
 * https://github.com/epinter/tqrespec
 */
class StashParser(
    fileBytes: ByteArray
) : FileParser(fileBytes) {

    override val variableCatalog: Map<String, FileVariable> =
        StashFileVariable.CATALOG

    override val variableCatalogMobile: Map<String, FileVariable> = emptyMap()

    fun parseFile() {
        buf.rewind()
        buildBlocksTable()
        prepareForParse()
        parseAllBlocks()
    }

    override fun prepareForParse() {
        // Stash files have no separate header block; all blocks are parsed.
    }

    override fun preprocessVariable(name: String, keyOffset: Int, block: BlockType) {
        // no-op for stash files
    }

    override fun prepareBlockSpecialVariable(variableInfo: VariableInfo, name: String) {
        // no-op for stash files
    }

    override fun processBlockSpecialVariable(block: BlockInfo) {
        // no-op for stash files
    }
}
