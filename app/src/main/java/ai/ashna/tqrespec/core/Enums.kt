package ai.ashna.tqrespec.core

/** Titan Quest game version encoded in the Player.chr header. */
enum class GameVersion(val id: Int) {
    TQIT(2),   // Immortal Throne
    TQAE(3),   // Anniversary Edition
    TQLE(4);   // Legendary Edition (mobile)

    companion object {
        fun fromId(id: Int): GameVersion? = entries.firstOrNull { it.id == id }
    }
}

/** Savegame platform (windows desktop vs. mobile "Legendary Edition"). */
enum class Platform {
    WINDOWS, MOBILE
}

/** Where a savegame folder is located in the app. */
enum class SaveLocation { LOCAL, SAF, IMPORTED }

/** Data type of a variable stored in a savegame block. */
enum class VariableType(val dataTypeSize: Int) {
    UNKNOWN(0),
    STRING(1),
    INTEGER(4),
    FLOAT(4),
    STRING_UTF_16_LE(2),
    STRING_UTF_32_LE(4),
    UID(16),
    STREAM(0);

    val isString: Boolean
        get() = this == STRING || this == STRING_UTF_16_LE || this == STRING_UTF_32_LE
}
