package ai.ashna.tqrespec.save

import ai.ashna.tqrespec.core.BlockType
import ai.ashna.tqrespec.core.Platform
import ai.ashna.tqrespec.core.FileBlockType
import ai.ashna.tqrespec.core.TqConstants
import ai.ashna.tqrespec.core.VariableType
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Core savegame parser: loads the file into a little-endian byte buffer,
 * maps all begin_block..end_block regions, then parses variables within them.
 * Save-file structure ported from TQRespec's FileParser.java (GPL-3.0),
 * https://github.com/epinter/tqrespec
 */
abstract class FileParser(
    protected val fileBytes: ByteArray
) {
    protected var buf: ByteBuffer =
        ByteBuffer.wrap(fileBytes).order(ByteOrder.LITTLE_ENDIAN)

    /** Parsed blocks keyed by their start offset. */
    val blockInfo = HashMap<Int, BlockInfo>()

    /** For each variable name, the list of block start offsets where it occurs. */
    val variableLocation = HashMap<String, MutableList<Int>>()

    /** Blocks whose start offset is listed here are skipped (e.g. the file header). */
    protected val blocksIgnore = ArrayList<Int>()

    /** Detected savegame platform. Mobile saves use UTF-32LE strings. */
    protected var detectedPlatform: Platform = Platform.WINDOWS

    /** Variable catalog for the current file kind (id -> definition). */
    protected abstract val variableCatalog: Map<String, FileVariable>

    /** Platform-specific variable overrides (mobile Legendary Edition). */
    protected abstract val variableCatalogMobile: Map<String, FileVariable>

    fun getBuffer(): ByteBuffer = buf

    fun detectedPlatform(): Platform = detectedPlatform

    fun prepareBufferForRead() {
        buf.rewind()
    }

    private fun putVarIndex(varName: String, blockStart: Int) {
        variableLocation.getOrPut(varName) { ArrayList() }.add(blockStart)
    }

    /** Parse the whole file: build the block table, then parse every block. */
    open fun parse() {
        buf.rewind()
        buildBlocksTable()
        prepareForParse()
        parseAllBlocks()
    }

    /** Subclass hook: anything that must run before block parsing. */
    protected abstract fun prepareForParse()

    /** Hook for subclasses to track a variable before its value is read. */
    protected abstract fun preprocessVariable(name: String, keyOffset: Int, block: BlockType)

    /** Prepare special-variable bookkeeping for a single parsed variable. */
    protected abstract fun prepareBlockSpecialVariable(variableInfo: VariableInfo, name: String)

    /** Process all special variables of a block after it was fully parsed. */
    protected abstract fun processBlockSpecialVariable(block: BlockInfo)

    /**
     * Convert a raw variable name from the file to a catalog key:
     * extract the identifier part and replace dots with underscores.
     * (e.g. "currentStats.experiencePoints" -> "currentStats_experiencePoints")
     */
    protected open fun filterFileVariableName(name: String): String {
        val m = Regex("^[^a-zA-Z_$0-9.]*([a-zA-Z_$0-9.]*).*$").find(name)
        return (m?.groupValues?.get(1) ?: name).replace(".", "_")
    }

    /** Optional per-subclass block-type adjustment. */
    protected open fun filterBlockType(blockType: BlockType, name: String): BlockType = blockType

    /** Resolve a variable definition considering platform overrides. */
    protected open fun getPlatformFileVariable(
        platform: Platform,
        variable: String
    ): FileVariable? {
        variableCatalogMobile[variable]?.takeIf { platform == Platform.MOBILE }?.let { return it }
        return variableCatalog[variable]
    }

    protected open fun getFileVariable(variable: String): FileVariable? =
        getPlatformFileVariable(detectedPlatform, variable)

    /**
     * Guess a MULTIPLE variable's block type from its parent block type.
     * Subclasses override this to resolve via their variable catalog.
     */
    protected open fun getBlockTypeFromParent(
        platform: Platform,
        parent: BlockType,
        varName: String
    ): BlockType = FileBlockType.UNKNOWN

    /**
     * Scan the raw data for begin_block/end_block markers and map every block.
     */
    fun buildBlocksTable() {
        var foundBegin = 0
        var foundEnd = 0
        val queueBegin = ArrayDeque<Int>()

        for (i in 0 until buf.capacity()) {
            val b = buf.get(i)

            if (foundBegin > 0 && b != TqConstants.BEGIN_BLOCK_BYTES[foundBegin]) foundBegin = 0
            if (foundEnd > 0 && b != TqConstants.END_BLOCK_BYTES[foundEnd]) foundEnd = 0

            if (b == TqConstants.BEGIN_BLOCK_BYTES[foundBegin] &&
                ++foundBegin == TqConstants.BEGIN_BLOCK_BYTES.size
            ) {
                val blockTagOffset = i - (foundBegin - 1)
                queueBegin.addLast(blockTagOffset)
                foundBegin = 0
            }

            if (b == TqConstants.END_BLOCK_BYTES[foundEnd] &&
                ++foundEnd == TqConstants.END_BLOCK_BYTES.size
            ) {
                // discard 4 bytes after end_block
                val blockEnd = i + 4
                if (queueBegin.isEmpty()) {
                    throw IncompatibleSavegameException("end_block without begin_block at offset $blockEnd")
                }
                val blockStart = queueBegin.removeLast()
                val block = BlockInfo(
                    start = blockStart,
                    end = blockEnd,
                    size = blockEnd - blockStart + 1,
                    parentOffset = queueBegin.lastOrNull() ?: -1
                )
                blockInfo[blockStart] = block
                foundEnd = 0
            }
        }
        if (queueBegin.isNotEmpty()) {
            throw IncompatibleSavegameException(
                "${queueBegin.size} data block(s) not closed. Corrupted file?"
            )
        }
    }

    /**
     * Parse all blocks found by [buildBlocksTable], in ascending start order.
     */
    fun parseAllBlocks() {
        val sorted = blockInfo.values.sortedBy { it.start }
        for (block in sorted) {
            if (blocksIgnore.contains(block.start)) continue
            block.variables = parseBlock(block)
            setParentType(block)
        }
    }

    private fun setParentType(block: BlockInfo) {
        val parent = blockInfo[block.parentOffset] ?: return
        if (parent.variables.isEmpty() && parent.blockType == FileBlockType.UNKNOWN) {
            parent.blockType = block.blockType
            setParentType(parent)
        }
    }

    /**
     * Parse a single block's variables, returning name -> occurrences.
     */
    fun parseBlock(block: BlockInfo): Map<String, List<VariableInfo>> {
        val ret = HashMap<String, MutableList<VariableInfo>>()
        var blockType: BlockType = FileBlockType.UNKNOWN
        buf.position(block.start + TqConstants.BEGIN_BLOCK_SIZE)

        while (buf.position() < block.end - TqConstants.END_BLOCK_SIZE) {
            val keyOffset = buf.position()
            val name = readStringKey() ?: continue

            skipSubBlock(block, name, keyOffset)

            if (name.isEmpty() || name == TqConstants.END_BLOCK || name == TqConstants.BEGIN_BLOCK) {
                continue
            }

            blockType = validateBlockType(block, name, blockType)
            preprocessVariable(name, keyOffset, blockType)

            val variableInfo = readVar(name, blockType)
            variableInfo.blockOffset = block.start
            variableInfo.name = name
            variableInfo.keyOffset = keyOffset

            prepareBlockSpecialVariable(variableInfo, name)

            check(variableInfo.blockOffset != -1) { "Illegal block offset" }
            ret.getOrPut(variableInfo.name) { ArrayList() }.add(variableInfo)
            putVarIndex(variableInfo.name, block.start)

            if (isDetectedBlockType(blockType) && !isDetectedBlockType(block.blockType)) {
                block.blockType = blockType
            }
        }

        processBlockSpecialVariable(block)
        block.blockType = blockType
        return ret
    }

    /** Skip child blocks inline; they are parsed by the main loop instead. */
    protected open fun skipSubBlock(block: BlockInfo, name: String, keyOffset: Int) {
        if (name == TqConstants.BEGIN_BLOCK) {
            blockInfo[keyOffset]?.let { subBlock ->
                buf.position(subBlock.end + 1)
            }
        }
    }

    private fun isDetectedBlockType(t: BlockType): Boolean =
        t != FileBlockType.UNKNOWN && t != FileBlockType.MULTIPLE

    /**
     * Determine the block type for the current variable, detecting the
     * platform (windows/mobile) on the fly when needed.
     */
    protected fun validateBlockType(
        block: BlockInfo,
        name: String,
        previous: BlockType
    ): BlockType {
        var blockType = previous
        val invalidVarMsg = "An invalid variable (%s) was found in block %s, aborting."
        val varName = filterFileVariableName(name)
        var fileVariable = getPlatformFileVariable(detectedPlatform, varName)
        if (fileVariable == null) {
            for (p in Platform.entries) {
                if (getPlatformFileVariable(p, varName) != null) {
                    detectedPlatform = p
                    break
                }
            }
            fileVariable = getFileVariable(varName)
            if (fileVariable == null) {
                throw IllegalStateException(invalidVarMsg.format(name, block.start))
            }
        }
        if (!isDetectedBlockType(blockType)) {
            if (isDetectedBlockType(fileVariable.location)) {
                blockType = fileVariable.location
            } else if (fileVariable.location == FileBlockType.MULTIPLE) {
                val parent = blockInfo[block.parentOffset]
                if (parent != null && isDetectedBlockType(parent.blockType)) {
                    val guessed = getBlockTypeFromParent(detectedPlatform, parent.blockType, name)
                    if (guessed != FileBlockType.UNKNOWN) {
                        blockType = guessed
                    }
                }
            }
        }
        return filterBlockType(blockType, name)
    }

    /**
     * Read a variable's value based on its type and return its info.
     */
    protected fun readVar(name: String, fileBlock: BlockType): VariableInfo {
        val varId = filterFileVariableName(name)
        val fileVariable = getFileVariable(varId)
            ?: throw IllegalStateException("Variable definition for '$varId' not found.")
        var type = fileVariable.type
        if (type == VariableType.UNKNOWN && fileVariable.location == FileBlockType.MULTIPLE) {
            // composite keys use the raw variable name + block label, e.g.
            // "skillName__PLAYER_SKILL"
            val multiple = getFileVariable("${name}__${fileBlock.label}")
                ?: getFileVariable("${name}__${fileBlock.label.lowercase()}")
                ?: throw IllegalStateException("Variable definition for '$varId' not found.")
            type = multiple.type
        }

        val variableInfo = VariableInfo(name = name, variableType = type)
        when (type) {
            VariableType.INTEGER -> readInt(variableInfo)
            VariableType.FLOAT -> readFloat(variableInfo)
            VariableType.STRING, VariableType.STRING_UTF_16_LE, VariableType.STRING_UTF_32_LE ->
                readString(variableInfo)
            VariableType.UID -> readUid(variableInfo)
            VariableType.STREAM -> readStream(variableInfo)
            VariableType.UNKNOWN -> throw IllegalStateException(
                "Unknown type for variable '$name'"
            )
        }
        return variableInfo
    }

    private fun readString(variableInfo: VariableInfo) {
        if (variableInfo.valSize != -1) {
            throw IllegalStateException("BUG: variable size != 0")
        }
        val valOffset = buf.position()
        val len = buf.int
        variableInfo.valSize = len
        if (len > 0) {
            val charset = when (variableInfo.variableType) {
                VariableType.STRING_UTF_16_LE -> Charsets.UTF_16LE
                VariableType.STRING_UTF_32_LE -> Charsets.UTF_32LE
                else -> Charsets.UTF_8
            }
            val byteLen = variableInfo.valBytesLength()
            val data = ByteArray(byteLen)
            buf.get(data, 0, byteLen)
            variableInfo.value = String(data, charset)
        } else {
            variableInfo.value = ""
        }
        variableInfo.valOffset = valOffset
    }

    private fun readInt(variableInfo: VariableInfo) {
        if (variableInfo.valSize != -1 && variableInfo.variableType == VariableType.UNKNOWN) {
            throw IllegalStateException("BUG: variable size != 0")
        }
        variableInfo.valOffset = buf.position()
        variableInfo.value = buf.int
    }

    private fun readFloat(variableInfo: VariableInfo) {
        if (variableInfo.valSize != -1 && variableInfo.variableType == VariableType.UNKNOWN) {
            throw IllegalStateException("BUG: variable size != 0")
        }
        variableInfo.valOffset = buf.position()
        variableInfo.value = buf.float
    }

    private fun readUid(variableInfo: VariableInfo) {
        if (variableInfo.valSize != -1 && variableInfo.variableType == VariableType.UNKNOWN) {
            throw IllegalStateException("BUG: variable size != 0")
        }
        variableInfo.valOffset = buf.position()
        val data = ByteArray(VariableType.UID.dataTypeSize)
        buf.get(data, 0, VariableType.UID.dataTypeSize)
        variableInfo.value = data
    }

    private fun readStream(variableInfo: VariableInfo) {
        if (variableInfo.valSize != -1) {
            throw IllegalStateException("BUG: variable size != 0")
        }
        variableInfo.valOffset = buf.position()
        val len = buf.int
        val data = if (len <= 0 || len > buf.remaining()) ByteArray(0) else {
            ByteArray(len).also { buf.get(it, 0, len) }
        }
        variableInfo.value = data
        variableInfo.valSize = data.size
    }

    /**
     * Read a length-prefixed UTF-8 variable name from the buffer.
     */
    protected fun readStringKey(): String? {
        if (buf.remaining() < 4) return null
        val len = buf.int
        if (len <= 0 || len > buf.remaining()) return null
        val data = ByteArray(len)
        buf.get(data, 0, len)
        return String(data, Charsets.UTF_8)
    }
}
