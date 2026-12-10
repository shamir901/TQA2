package ai.ashna.tqrespec.save.player

import ai.ashna.tqrespec.core.BlockType
import ai.ashna.tqrespec.core.FileBlockType
import ai.ashna.tqrespec.core.GameVersion
import ai.ashna.tqrespec.core.PlayerBlockType
import ai.ashna.tqrespec.core.Platform
import ai.ashna.tqrespec.core.TqConstants
import ai.ashna.tqrespec.core.VariableType
import ai.ashna.tqrespec.save.BlockInfo
import ai.ashna.tqrespec.save.FileParser
import ai.ashna.tqrespec.save.FileVariable
import ai.ashna.tqrespec.save.IncompatibleSavegameException
import ai.ashna.tqrespec.save.VariableInfo

/**
 * Parses Player.chr: header block (offset 0) + begin_block/end_block regions.
 * Save-file structure ported from TQRespec's PlayerParser.java (GPL-3.0),
 * https://github.com/epinter/tqrespec
 */
class PlayerParser(
    fileBytes: ByteArray,
    private val playerName: String = ""
) : FileParser(fileBytes) {

    override val variableCatalog: Map<String, FileVariable> = PlayerFileVariable.CATALOG

    override val variableCatalogMobile: Map<String, FileVariable> = PlayerFileVariable.CATALOG_MOBILE

    /** Parsed header information. */
    data class HeaderInfo(
        var headerVersion: Int = -1,
        var playerVersion: Int = -1,
        var playerLevel: Int = -1,
        var playerCharacterClass: String = "",
        var uniqueId: ByteArray = ByteArray(0),
        var currentDifficulty: Int = -1
    )

    private lateinit var headerInfo: HeaderInfo

    init {
        if (fileBytes.size <= 50) {
            throw IncompatibleSavegameException("Can't read Player.chr (size ${fileBytes.size})")
        }
    }

    /** Parse the whole file: header + all blocks. */
    fun parseFile(): HeaderInfo {
        buf.rewind()
        buildBlocksTable()
        prepareForParse()
        parseAllBlocks()
        return headerInfo
    }

    override fun prepareForParse() {
        blocksIgnore.add(0) // the header is a block at offset 0
        headerInfo = parseHeader()
        if (GameVersion.fromId(headerInfo.headerVersion) == null) {
            throw IncompatibleSavegameException(
                "Incompatible character '$playerName' (unknown headerVersion ${headerInfo.headerVersion})"
            )
        }
        if (headerInfo.playerVersion < 5) {
            throw IncompatibleSavegameException(
                "Incompatible character '$playerName' (playerVersion must be >= 5)"
            )
        }
    }

    /**
     * The Player.chr "header" is the block that starts at offset 0 and spans the
     * whole file with nested blocks skipped inline.
     */
    private fun parseHeader(): HeaderInfo {
        val h = HeaderInfo()
        val block = BlockInfo(
            start = 0,
            end = buf.capacity() - 1,
            size = buf.capacity(),
            blockType = PlayerBlockType.PLAYER_HEADER
        )
        val variables = HashMap<String, MutableList<VariableInfo>>()
        buf.rewind()

        while (buf.position() <= block.end) {
            val keyOffset = buf.position()
            val name = readStringKey() ?: break

            if (name == TqConstants.BEGIN_BLOCK) {
                blockInfo[keyOffset]?.let { b -> buf.position(b.end + 1) }
                continue
            }
            if (name.isBlank()) continue

            val e = getPlatformFileVariable(detectedPlatform, name)
                ?: if (detectedPlatform == Platform.WINDOWS &&
                    variableCatalogMobile.containsKey(name) &&
                    h.headerVersion == GameVersion.TQLE.id
                ) {
                    detectedPlatform = Platform.MOBILE
                    variableCatalogMobile[name]
                } else null
            if (e == null) {
                throw IncompatibleSavegameException("Invalid variable '$name' in header")
            }

            if (e.location == PlayerBlockType.PLAYER_HEADER) {
                val variableInfo = readVar(name, PlayerBlockType.PLAYER_HEADER)
                variableInfo.blockOffset = 0
                variableInfo.keyOffset = keyOffset
                when (e.type) {
                    VariableType.INTEGER ->
                        readIntegerFromHeader(h, name, variableInfo.valueInt())
                    VariableType.STRING ->
                        readStringFromHeader(h, name, variableInfo.valueString())
                    else -> {}
                }
                variables.getOrPut(name) { ArrayList() }.add(variableInfo)
                if (name == "playerCharacterClass" || name == "playerVersion") {
                    putVarIndexHeader(name, 0)
                }
            }
        }

        block.variables = variables
        blockInfo[0] = block
        if (variables.containsKey("currentDifficulty") && h.headerVersion == GameVersion.TQLE.id) {
            detectedPlatform = Platform.MOBILE
        }
        return h
    }

    private fun putVarIndexHeader(name: String, blockStart: Int) {
        variableLocation.getOrPut(name) { ArrayList() }.add(blockStart)
    }

    private fun readIntegerFromHeader(h: HeaderInfo, name: String, value: Int) {
        when (name) {
            "headerVersion" -> h.headerVersion = value
            "playerVersion" -> h.playerVersion = value
            "playerLevel" -> h.playerLevel = value
            "currentDifficulty" -> h.currentDifficulty = value
        }
    }

    private fun readStringFromHeader(h: HeaderInfo, name: String, value: String) {
        if (name == "playerCharacterClass") {
            h.playerCharacterClass = value
        }
    }

    override fun preprocessVariable(name: String, keyOffset: Int, block: BlockType) {
        // no-op for player files
    }

    /**
     * Resolve a MULTIPLE variable's block type from its parent block type,
     * searching the catalog for an entry whose location's parent matches.
     */
    override fun getBlockTypeFromParent(
        platform: Platform,
        parent: BlockType,
        varName: String
    ): BlockType {
        val catalog = if (platform == Platform.MOBILE) {
            variableCatalogMobile + variableCatalog
        } else {
            variableCatalog
        }
        for (v in catalog.values) {
            val loc = v.location
            val locParent = loc.parent
            if (locParent != null && locParent.label == parent.label &&
                v.id == varName) {
                return loc
            }
        }
        return FileBlockType.UNKNOWN
    }

    override fun prepareBlockSpecialVariable(variableInfo: VariableInfo, name: String) {
        // no-op for player files
    }

    override fun processBlockSpecialVariable(block: BlockInfo) {
        // no-op for player files
    }
}
