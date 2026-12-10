package ai.ashna.tqrespec.save.stash

import ai.ashna.tqrespec.core.TqConstants
import ai.ashna.tqrespec.save.FileDataMap
import ai.ashna.tqrespec.save.FileWriter
import ai.ashna.tqrespec.save.VariableInfo

/**
 * Writes pending changes back to a stash or vault file.
 * The CRC32 of stash files lives at a fixed header offset.
 */
class StashWriter(
    parser: StashParser,
    override val dataMap: FileDataMap
) : FileWriter(parser) {

    override val crcOffset: Int = TqConstants.STASH_CRC_OFFSET

    override val createCrc: Boolean = true

    /** Change an integer variable's value. */
    fun changeInt(variable: VariableInfo, newValue: Int) {
        dataMap.putIntChange(variable.valOffset, newValue)
    }
}
