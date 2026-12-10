package ai.ashna.tqrespec.save

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Applies pending changes to a savegame buffer and writes the final file.
 * Changes are spliced in ascending offset order; the original bytes of each
 * replaced value are skipped so the writer stays byte-exact.
 * Ported from TQRespec's FileWriter.java (GPL-3.0), https://github.com/epinter/tqrespec
 */
abstract class FileWriter(
    protected val parser: FileParser
) {
    /** Where the CRC32 checksum sits in the file (byte offset), or -1 if none. */
    protected abstract val crcOffset: Int

    /** Whether the file has a CRC32 checksum to recompute. */
    protected abstract val createCrc: Boolean

    /** Pending changes to apply. */
    protected abstract val dataMap: FileDataMap

    /**
     * Apply all pending changes and return the new file bytes.
     */
    fun writeBuffer(): ByteArray {
        parser.getBuffer().rewind()
        val buffer = parser.getBuffer()
        val out = ByteArrayOutputStream()
        val changedOffsets = dataMap.changesKeySet().sorted()

        for (offset in changedOffsets) {
            val rawCount = offset - buffer.position()
            buffer.limit(rawCount + buffer.position())

            val buf = ByteArray(buffer.remaining())
            buffer.get(buf)
            out.write(buf)

            // restore limit
            buffer.limit(buffer.capacity())

            // write changed bytes
            val c = dataMap.getBytes(offset)
            out.write(c)

            // skip original value bytes
            val previousValueLength = dataMap.getPreviousValueLength(offset)
            buffer.position(buffer.position() + previousValueLength)
        }

        // copy remaining data
        while (buffer.remaining() > 0) {
            val buf = ByteArray(buffer.remaining())
            buffer.get(buf)
            out.write(buf)
        }

        val bytes = out.toByteArray()
        if (createCrc && crcOffset >= 0) {
            val wrapper = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            wrapper.putInt(crcOffset, 0)
            wrapper.putInt(crcOffset, calculateCRC32(wrapper))
        }
        return bytes
    }

    /**
     * CRC32 used by Titan Quest saves (standard polynomial table-based crc32).
     */
    fun calculateCRC32(buffer: ByteBuffer): Int {
        val data = ByteArray(buffer.capacity())
        buffer.get(0, data)
        val crc = java.util.zip.CRC32()
        crc.update(data)
        return crc.value.toInt()
    }
}
