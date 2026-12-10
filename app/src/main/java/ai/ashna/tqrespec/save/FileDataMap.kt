package ai.ashna.tqrespec.save

import ai.ashna.tqrespec.core.VariableType

/**
 * Holds pending changes to be applied to the save file at save-time.
 * Mirrors TQRespec's FileDataMap: changes are stored per offset with the new raw bytes,
 * and previous value length so the writer can splice the buffer correctly.
 */
class FileDataMap {
    /** Pending changes (raw new bytes keyed by offset in original buffer). */
    private val pendingChanges = sortedMapOf<Int, ByteArray>()

    /** Length of the original value being replaced at each offset. */
    private val previousValueLengths = sortedMapOf<Int, Int>()

    fun putIntChange(offset: Int, value: Int) {
        putRawChange(offset, intToBytes(value))
    }

    fun putFloatChange(offset: Int, value: Float) {
        putRawChange(offset, floatToBytes(value))
    }

    fun putStringChange(offset: Int, value: String, type: VariableType) {
        putRawChange(offset, encodeString(value, type))
    }

    /** Store new bytes for [offset], replacing [previousLength] original bytes. */
    fun putRawChange(offset: Int, newBytes: ByteArray, previousLength: Int = newBytes.size) {
        pendingChanges[offset] = newBytes
        previousValueLengths[offset] = previousLength
    }

    fun changesKeySet(): Set<Int> = pendingChanges.keys

    fun getBytes(offset: Int): ByteArray = pendingChanges[offset] ?: ByteArray(0)

    fun getPreviousValueLength(offset: Int): Int = previousValueLengths[offset] ?: 0

    fun isEmpty() = pendingChanges.isEmpty()

    fun isNotEmpty() = pendingChanges.isNotEmpty()

    fun clear() {
        pendingChanges.clear()
    }

    companion object {
        fun intToBytes(v: Int): ByteArray = byteArrayOf(
            (v and 0xFF).toByte(),
            (v shr 8 and 0xFF).toByte(),
            (v shr 16 and 0xFF).toByte(),
            (v shr 24 and 0xFF).toByte()
        )

        fun floatToBytes(v: Float): ByteArray = intToBytes(java.lang.Float.floatToIntBits(v))

        fun encodeString(value: String, type: VariableType): ByteArray {
            val bytes = when (type) {
                VariableType.STRING -> value.toByteArray(Charsets.UTF_8)
                VariableType.STRING_UTF_16_LE -> value.toByteArray(Charsets.UTF_16LE)
                VariableType.STRING_UTF_32_LE -> value.toByteArray(Charsets.UTF_32LE)
                else -> value.toByteArray(Charsets.UTF_8)
            }
            // length-prefixed: int32 length + raw bytes
            return intToBytes(bytes.size / type.dataTypeSize) + bytes
        }
    }
}
