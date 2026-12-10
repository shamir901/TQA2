package ai.ashna.tqrespec.core

/**
 * Identifies the logical type of a parsed data block.
 * Block types can have a parent type, used to disambiguate MULTIPLE
 * variables (same variable name in different block kinds).
 */
interface BlockType {
    val id: Int
    val label: String
    val parent: BlockType?
}

/** Well-known block types found in Player.chr. */
enum class PlayerBlockType(
    override val id: Int,
    override val label: String,
    override val parent: BlockType? = null
) : BlockType {
    PLAYER_HEADER(0, "PLAYER_HEADER"),
    PLAYER_MAIN(1, "PLAYER_MAIN"),
    PLAYER_ATTRIBUTES(2, "PLAYER_ATTRIBUTES"),
    PLAYER_STATS(3, "PLAYER_STATS"),
    PLAYER_SKILLSLIST(4, "PLAYER_SKILLSLIST"),
    PLAYER_INVENTORY(5, "PLAYER_INVENTORY"),
    PLAYER_INVENTORY_SACK(13, "PLAYER_INVENTORY_SACK", PLAYER_INVENTORY),
    PLAYER_INVENTORY_ITEMCONTAINER(14, "PLAYER_INVENTORY_ITEMCONTAINER", PLAYER_INVENTORY_SACK),
    PLAYER_ITEM(6, "PLAYER_ITEM", PLAYER_INVENTORY_ITEMCONTAINER),
    PLAYER_EQUIPMENT(7, "PLAYER_EQUIPMENT"),
    PLAYER_HOT_SLOT(8, "PLAYER_HOT_SLOT"),
    PLAYER_SKILL(9, "PLAYER_SKILL", PLAYER_SKILLSLIST),
    PLAYER_UI_SKILL(10, "PLAYER_UI_SKILL"),
    PLAYER_LEVEL_POINTS(11, "PLAYER_LEVEL_POINTS");
}

/** Generic block types shared by all file kinds. */
enum class FileBlockType(
    override val id: Int,
    override val label: String,
    override val parent: BlockType? = null
) : BlockType {
    MULTIPLE(-3, "MULTIPLE"),
    UNKNOWN(-1, "UNKNOWN");
}

/** Block types found in stash files (winsys.dxb / winsys.dxg) and vault files. */
enum class StashBlockType(
    override val id: Int,
    override val label: String,
    override val parent: BlockType? = null
) : BlockType {
    STASH_MAIN(0, "STASH_MAIN"),
    STASH_ITEM(1, "STASH_ITEM"),
    STASH_ITEM_PREFIX(2, "STASH_ITEM_PREFIX"),
    STASH_ITEM_SUFFIX(3, "STASH_ITEM_SUFFIX");
}
