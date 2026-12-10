package ai.ashna.tqrespec.save

import ai.ashna.tqrespec.core.VariableType

/**
 * A single variable found in a savegame block.
 * Ported from TQRespec's VariableInfo.java (GPL-3.0).
 */
class VariableInfo(
    var name: String = "",
    var variableType: VariableType = VariableType.UNKNOWN,
    var blockOffset: Int = -1,
    var keyOffset: Int = 0,
    var valOffset: Int = 0,
    var valSize: Int = -1,
    var value: Any? = null
) {
    /** How many bytes the value occupies in the file. */
    fun valBytesLength(): Int = when {
        variableType.isString -> valSize * variableType.dataTypeSize
        else -> variableType.dataTypeSize
    }

    fun valueInt(): Int = (value as? Number)?.toInt() ?: 0

    fun valueString(): String = value as? String ?: ""

    fun valueBytes(): ByteArray = value as? ByteArray ?: ByteArray(0)
}

/**
 * Catalog entry describing a savegame variable: its id, data type, and the
 * block type where it is found. Mirrors TQRespec's FileVariable record.
 */
data class FileVariable(
    val id: String,
    val type: VariableType,
    val location: ai.ashna.tqrespec.core.BlockType
)
