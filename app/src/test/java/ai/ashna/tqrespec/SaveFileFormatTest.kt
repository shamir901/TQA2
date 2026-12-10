package ai.ashna.tqrespec

import ai.ashna.tqrespec.save.FileDataMap
import ai.ashna.tqrespec.save.FileWriter
import ai.ashna.tqrespec.save.player.PlayerParser
import ai.ashna.tqrespec.save.stash.StashParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Characterization tests for the save-file format engine, using synthetic
 * save data built with the same begin_block/end_block layout the game uses.
 */
class SaveFileFormatTest {

    private fun leInt(v: Int): ByteArray = ByteBuffer.allocate(4)
        .order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    private fun lpString(s: String): ByteArray {
        val bytes = s.toByteArray(Charsets.UTF_8)
        return leInt(bytes.size) + bytes
    }

    private fun beginBlock(): ByteArray = lpString("begin_block") + leInt(0)

    private fun endBlock(): ByteArray = lpString("end_block") + leInt(0)

    /** Synthetic stash file (winsys.dxb layout): header + sack blocks. */
    private fun syntheticStash(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(leInt(0))            // crc placeholder at offset 0
        out.write(leInt(3))            // stashVersion = 3 at offset 4
        out.write(leInt(0))            // reserved
        out.write(beginBlock())
        out.write(lpString("sackWidth")); out.write(leInt(10))
        out.write(lpString("sackHeight")); out.write(leInt(6))
        out.write(beginBlock())
        out.write(lpString("baseName")); out.write(lpString("Records/Item/Rings/Ring01.dbr"))
        out.write(lpString("seed")); out.write(leInt(123456))
        out.write(lpString("var1")); out.write(leInt(0))
        out.write(lpString("var2")); out.write(leInt(0))
        out.write(lpString("stackCount")); out.write(leInt(1))
        out.write(endBlock())
        out.write(endBlock())
        return out.toByteArray()
    }

    /** Synthetic Player.chr: header vars + main block with nested blocks. */
    private fun syntheticPlayer(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(lpString("headerVersion")); out.write(leInt(3))  // TQAE
        out.write(lpString("playerCharacterClass")); out.write(lpString("a004_class01.dbr"))
        out.write(lpString("playerVersion")); out.write(leInt(7))
        out.write(lpString("playerLevel")); out.write(leInt(10))
        out.write(beginBlock())
        out.write(lpString("myPlayerName"))
        val nb = "Hero".toByteArray(Charsets.UTF_16LE)
        out.write(leInt(nb.size / 2)); out.write(nb)
        out.write(lpString("money")); out.write(leInt(9999))
        out.write(lpString("isInMainQuest")); out.write(leInt(1))
        out.write(beginBlock())
        out.write(lpString("modifierPoints")); out.write(leInt(3))
        out.write(lpString("skillPoints")); out.write(leInt(5))
        out.write(lpString("currentStats.experiencePoints")); out.write(leInt(5000))
        out.write(lpString("currentStats.charLevel")); out.write(leInt(10))
        out.write(endBlock())
        out.write(beginBlock())
        out.write(lpString("max")); out.write(leInt(30))
        out.write(lpString("masteriesAllowed")); out.write(leInt(2))
        out.write(lpString("skillReclamationPointsUsed")); out.write(leInt(0))
        out.write(beginBlock())
        out.write(lpString("skillName")); out.write(lpString("Records/Skill/Storm/ChainLightning.dbr"))
        out.write(lpString("skillLevel")); out.write(leInt(7))
        out.write(lpString("skillActive")); out.write(leInt(0))
        out.write(lpString("skillEnabled")); out.write(leInt(1))
        out.write(lpString("skillSubLevel")); out.write(leInt(0))
        out.write(lpString("skillTransition")); out.write(leInt(0))
        out.write(endBlock())
        out.write(endBlock())
        out.write(endBlock())
        return out.toByteArray()
    }

    // ------------------------------------------------------------ stash

    @Test
    fun `stash parse finds blocks and variables`() {
        val parser = StashParser(syntheticStash())
        parser.parseFile()
        assertTrue(parser.blockInfo.isNotEmpty())
        val sackBlock = parser.blockInfo.values.firstOrNull { it.variables.containsKey("sackWidth") }
        assertNotNull(sackBlock)
        assertEquals(10, sackBlock!!.variablesByName("sackWidth").first().valueInt())
        val itemBlock = parser.blockInfo.values.firstOrNull { it.variables.containsKey("baseName") }
        assertNotNull(itemBlock)
        assertEquals(
            "Records/Item/Rings/Ring01.dbr",
            itemBlock!!.variablesByName("baseName").first().valueString()
        )
    }

    @Test
    fun `stash write roundtrip changes value and preserves rest`() {
        val parser = StashParser(syntheticStash())
        parser.parseFile()
        val sackBlock = parser.blockInfo.values.first { it.variables.containsKey("sackWidth") }
        val widthVar = sackBlock.variablesByName("sackWidth").first()

        val dataMap = FileDataMap()
        dataMap.putIntChange(widthVar.valOffset, 20)
        val writer = object : FileWriter(parser) {
            override val crcOffset: Int = 0
            override val createCrc: Boolean = true
            override val dataMap: FileDataMap = dataMap
        }
        val newBytes = writer.writeBuffer()

        val parser2 = StashParser(newBytes)
        parser2.parseFile()
        val sack2 = parser2.blockInfo.values.first { it.variables.containsKey("sackWidth") }
        assertEquals(20, sack2.variablesByName("sackWidth").first().valueInt())
        val item2 = parser2.blockInfo.values.first { it.variables.containsKey("baseName") }
        assertEquals(
            "Records/Item/Rings/Ring01.dbr",
            item2.variablesByName("baseName").first().valueString()
        )
    }

    // ------------------------------------------------------------ player

    @Test
    fun `player parse reads header`() {
        val parser = PlayerParser(syntheticPlayer(), "Hero")
        val header = parser.parseFile()
        assertEquals(3, header.headerVersion)
        assertEquals("a004_class01.dbr", header.playerCharacterClass)
        assertEquals(10, header.playerLevel)
    }

    @Test
    fun `player write roundtrip changes money and preserves skills and name`() {
        val parser = PlayerParser(syntheticPlayer(), "Hero")
        parser.parseFile()
        val moneyVar = parser.blockInfo.values
            .filter { it.variables.containsKey("money") }
            .flatMap { it.variablesByName("money") }.first()

        val dataMap = FileDataMap()
        dataMap.putIntChange(moneyVar.valOffset, 7777)
        val writer = object : FileWriter(parser) {
            override val crcOffset: Int = 0
            override val createCrc: Boolean = false
            override val dataMap: FileDataMap = dataMap
        }
        val newBytes = writer.writeBuffer()

        val parser2 = PlayerParser(newBytes, "Hero")
        parser2.parseFile()
        val money2 = parser2.blockInfo.values
            .filter { it.variables.containsKey("money") }
            .flatMap { it.variablesByName("money") }.firstOrNull()
        assertNotNull(money2)
        assertEquals(7777, money2!!.valueInt())
        val skill2 = parser2.blockInfo.values
            .filter { it.variables.containsKey("skillLevel") }
            .flatMap { it.variablesByName("skillLevel") }.firstOrNull()
        assertNotNull(skill2)
        assertEquals(7, skill2!!.valueInt())
        val name2 = parser2.blockInfo.values
            .filter { it.variables.containsKey("myPlayerName") }
            .flatMap { it.variablesByName("myPlayerName") }.firstOrNull()
        assertNotNull(name2)
        assertEquals("Hero", name2!!.valueString())
    }

    @Test
    fun `crc32 matches zlib crc32`() {
        val data = "The quick brown fox jumps over the lazy dog".toByteArray()
        val parser = StashParser(data)
        val writer = object : FileWriter(parser) {
            override val crcOffset: Int = -1
            override val createCrc: Boolean = false
            override val dataMap: FileDataMap = FileDataMap()
        }
        val crc = writer.calculateCRC32(ByteBuffer.wrap(data))
        val expected = java.util.zip.CRC32().apply { update(data) }.value.toInt()
        assertEquals(expected, crc)
    }
}
