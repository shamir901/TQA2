package ai.ashna.tqrespec.save.player

import ai.ashna.tqrespec.save.FileDataMap
import ai.ashna.tqrespec.save.FileWriter
import ai.ashna.tqrespec.save.VariableInfo

/**
 * Writes pending changes back to Player.chr.
 */
class PlayerWriter(
    parser: PlayerParser,
    override val dataMap: FileDataMap
) : FileWriter(parser) {

    /** Player.chr does not carry a writer-patched CRC (matches TQRespec). */
    override val crcOffset: Int = 0

    override val createCrc: Boolean = false

    /** Change an integer variable's value (e.g. money, skillPoints). */
    fun changeInt(variable: VariableInfo, newValue: Int) {
        dataMap.putIntChange(variable.valOffset, newValue)
    }

    /** Change a float variable's value (attributes are stored as floats). */
    fun changeFloat(variable: VariableInfo, newValue: Float) {
        dataMap.putFloatChange(variable.valOffset, newValue)
    }
}
