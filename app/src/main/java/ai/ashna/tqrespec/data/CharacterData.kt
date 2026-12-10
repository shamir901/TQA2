package ai.ashna.tqrespec.data

import ai.ashna.tqrespec.core.PlayerBlockType
import ai.ashna.tqrespec.core.Platform
import ai.ashna.tqrespec.save.BlockInfo
import ai.ashna.tqrespec.save.player.PlayerParser

/** A skill entry parsed from the skills list blocks. */
data class PlayerSkill(
    val name: String,
    val level: Int,
    val enabled: Boolean,
    val active: Boolean,
    val subLevel: Int,
    val transition: Int
)

/** Attribute readout of a character. */
data class PlayerAttributes(
    val strength: Float,
    val dexterity: Float,
    val intelligence: Float,
    val health: Float,
    val energy: Float
)

/** Stats block readout. */
data class PlayerStats(
    val playTimeInSeconds: Int,
    val numberOfDeaths: Int,
    val numberOfKills: Int,
    val experienceFromKills: Int,
    val healthPotionsUsed: Int,
    val manaPotionsUsed: Int,
    val maxLevel: Int,
    val numHitsReceived: Int,
    val numHitsInflicted: Int,
    val greatestDamageInflicted: Float,
    val criticalHitsInflicted: Int,
    val criticalHitsReceived: Int,
    val greatestMonsterKilledName: String,
    val greatestMonsterKilledLevel: Int
)

/** All editable/high-level data of one character. */
class CharacterData(
    val parser: PlayerParser,
    val platform: Platform,
    val header: PlayerParser.HeaderInfo,
    val blocks: Map<Int, BlockInfo>
) {
    val playerName: String by lazy { variableString("myPlayerName", PlayerBlockType.PLAYER_MAIN) }
    val money: Int by lazy { variableInt("money", PlayerBlockType.PLAYER_MAIN) }
    val currentLevel: Int by lazy { variableInt("currentStats.charLevel", PlayerBlockType.PLAYER_LEVEL_POINTS) }
    val experiencePoints: Int by lazy { variableInt("currentStats.experiencePoints", PlayerBlockType.PLAYER_LEVEL_POINTS) }
    val modifierPoints: Int by lazy { variableInt("modifierPoints", PlayerBlockType.PLAYER_LEVEL_POINTS) }
    val skillPoints: Int by lazy { variableInt("skillPoints", PlayerBlockType.PLAYER_LEVEL_POINTS) }
    val masteriesAllowed: Int by lazy { variableInt("masteriesAllowed", PlayerBlockType.PLAYER_SKILLSLIST) }
    val buffSkillName: String by lazy { variableString("buffSkillName", PlayerBlockType.PLAYER_SKILLSLIST) }

    val attributes: PlayerAttributes by lazy {
        PlayerAttributes(
            strength = attrValue("temp", attributeNameOrder.indexOf("strength")),
            dexterity = attrValue("temp", attributeNameOrder.indexOf("dexterity")),
            intelligence = attrValue("temp", attributeNameOrder.indexOf("intelligence")),
            health = attrValue("temp", attributeNameOrder.indexOf("health")),
            energy = attrValue("temp", attributeNameOrder.indexOf("energy"))
        )
    }

    val skills: List<PlayerSkill> by lazy {
        blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_SKILL }
            .map { block ->
                PlayerSkill(
                    name = block.variablesByName("skillName").firstOrNull()?.valueString() ?: "",
                    level = block.variablesByName("skillLevel").firstOrNull()?.valueInt() ?: 0,
                    enabled = block.variablesByName("skillEnabled").firstOrNull()?.valueInt() == 1,
                    active = block.variablesByName("skillActive").firstOrNull()?.valueInt() == 1,
                    subLevel = block.variablesByName("skillSubLevel").firstOrNull()?.valueInt() ?: 0,
                    transition = block.variablesByName("skillTransition").firstOrNull()?.valueInt() ?: 0
                )
            }
    }

    val stats: PlayerStats by lazy {
        val playTime = blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_STATS }
            .flatMap { it.variablesByName("playTimeInSeconds") }
            .firstOrNull()?.valueInt() ?: 0
        PlayerStats(
            playTimeInSeconds = playTime,
            numberOfDeaths = stat("numberOfDeaths"),
            numberOfKills = stat("numberOfKills"),
            experienceFromKills = stat("experienceFromKills"),
            healthPotionsUsed = stat("healthPotionsUsed"),
            manaPotionsUsed = stat("manaPotionsUsed"),
            maxLevel = stat("maxLevel"),
            numHitsReceived = stat("numHitsReceived"),
            numHitsInflicted = stat("numHitsInflicted"),
            greatestDamageInflicted = (blocks.values
                .filter { it.blockType == PlayerBlockType.PLAYER_STATS }
                .flatMap { it.variablesByName("greatestDamageInflicted") }
                .firstOrNull()?.value as? Float) ?: 0f,
            criticalHitsInflicted = stat("criticalHitsInflicted"),
            criticalHitsReceived = stat("criticalHitsReceived"),
            greatestMonsterKilledName = greatestMonsterKilledName(),
            greatestMonsterKilledLevel = greatestMonsterKilledLevel()
        )
    }

    /** Ordered names used to map attribute "temp" values to the 5 attributes. */
    private val attributeNameOrder = listOf("strength", "dexterity", "intelligence", "health", "energy")

    private fun stat(name: String): Int =
        blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_STATS }
            .flatMap { it.variablesByName(name) }
            .firstOrNull()?.valueInt() ?: 0

    private fun greatestMonsterKilledName(): String =
        blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_STATS }
            .flatMap { it.variablesByName("(*greatestMonsterKilledName)[i]") }
            .firstOrNull()?.valueString() ?: ""

    private fun greatestMonsterKilledLevel(): Int =
        blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_STATS }
            .flatMap { it.variablesByName("(*greatestMonsterKilledLevel)[i]") }
            .firstOrNull()?.valueInt() ?: 0

    private fun attrValue(name: String, index: Int): Float {
        val attrs = blocks.values
            .filter { it.blockType == PlayerBlockType.PLAYER_ATTRIBUTES }
            .flatMap { it.variablesByName(name) }
        return attrs.getOrNull(index)?.value as? Float ?: 0f
    }

    private fun variableInt(name: String, blockType: PlayerBlockType): Int {
        for (block in blocks.values) {
            if (block.blockType == blockType) {
                return block.variablesByName(name).firstOrNull()?.valueInt() ?: 0
            }
        }
        return 0
    }

    private fun variableString(name: String, blockType: PlayerBlockType): String {
        for (block in blocks.values) {
            if (block.blockType == blockType) {
                return block.variablesByName(name).firstOrNull()?.valueString() ?: ""
            }
        }
        return ""
    }
}
