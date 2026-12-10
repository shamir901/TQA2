package ai.ashna.tqrespec.core

/**
 * Titan Quest savegame format constants.
 * Save-file structure ported from TQRespec (GPL-3.0), https://github.com/epinter/tqrespec
 */
object TqConstants {
    const val PLAYER_FILE = "Player.chr"
    const val STASH_FILE = "winsys.dxb"
    const val STASH_FILE_BACKUP = "winsys.dxg"

    // Savegame folder layout
    const val SAVE_DATA_MAIN = "SaveData/Main"
    const val SAVE_DATA_USER = "SaveData/User"
    const val ARCHIVED_CHARACTERS = "ArchivedCharacters"

    // Mobile (Titan Quest: Legendary Edition)
    const val MOBILE_PACKAGE = "com.hg.titanquestedition"
    const val MOBILE_SAVE_REL = "files/Preferences/SaveData/Main"
    const val MOBILE_SAVE_PREFIX = "__save"

    // TQVault-compatible vault storage
    const val VAULT_FILE_EXT = ".vault"
    const val MAIN_VAULT = "Main Vault"

    // begin_block / end_block raw markers: int32 length + ascii
    val BEGIN_BLOCK_BYTES = byteArrayOf(
        0x0B, 0x00, 0x00, 0x00,
        0x62, 0x65, 0x67, 0x69, 0x6E, 0x5F, 0x62, 0x6C, 0x6F, 0x63, 0x6B
    )
    val END_BLOCK_BYTES = byteArrayOf(
        0x09, 0x00, 0x00, 0x00,
        0x65, 0x6E, 0x64, 0x5F, 0x62, 0x6C, 0x6F, 0x63, 0x6B
    )
    val BEGIN_BLOCK_SIZE: Int get() = BEGIN_BLOCK_BYTES.size + 4
    val END_BLOCK_SIZE: Int get() = END_BLOCK_BYTES.size + 4

    const val BEGIN_BLOCK = "begin_block"
    const val END_BLOCK = "end_block"

    // Stash header (winsys.dxb): version int at offset 4, crc at offset 20
    const val STASH_VERSION_OFFSET = 4
    const val STASH_VERSION_V3 = 3
    const val STASH_CRC_OFFSET = 0

    // Backup
    const val BACKUP_DIR = "TQRespecBackup"
    const val BACKUP_ZIP_PREFIX = "Player_"
}
