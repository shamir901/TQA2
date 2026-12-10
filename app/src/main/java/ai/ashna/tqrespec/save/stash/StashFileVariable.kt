package ai.ashna.tqrespec.save.stash

import ai.ashna.tqrespec.core.StashBlockType as SBT
import ai.ashna.tqrespec.core.VariableType as VT
import ai.ashna.tqrespec.save.FileVariable

/**
 * Catalog of variables found in stash files (winsys.dxb/dxg) and vault files.
 * Generated from TQRespec (GPL-3.0) StashFileVariable.java, https://github.com/epinter/tqrespec
 */
object StashFileVariable {

    val CATALOG: Map<String, FileVariable> = mapOf(
        "stashVersion" to FileVariable("stashVersion", VT.INTEGER, SBT.STASH_MAIN),
        "fName" to FileVariable("fName", VT.STRING, SBT.STASH_MAIN),
        "sackWidth" to FileVariable("sackWidth", VT.INTEGER, SBT.STASH_MAIN),
        "sackHeight" to FileVariable("sackHeight", VT.INTEGER, SBT.STASH_MAIN),
        "numItems" to FileVariable("numItems", VT.INTEGER, SBT.STASH_MAIN),
        "stackCount" to FileVariable("stackCount", VT.INTEGER, SBT.STASH_MAIN),
        "baseName" to FileVariable("baseName", VT.STRING, SBT.STASH_ITEM),
        "prefixName" to FileVariable("prefixName", VT.STRING, SBT.STASH_ITEM),
        "suffixName" to FileVariable("suffixName", VT.STRING, SBT.STASH_ITEM),
        "relicName" to FileVariable("relicName", VT.STRING, SBT.STASH_ITEM),
        "relicBonus" to FileVariable("relicBonus", VT.STRING, SBT.STASH_ITEM),
        "seed" to FileVariable("seed", VT.INTEGER, SBT.STASH_ITEM),
        "var1" to FileVariable("var1", VT.INTEGER, SBT.STASH_ITEM),
        "relicName2" to FileVariable("relicName2", VT.STRING, SBT.STASH_ITEM),
        "relicBonus2" to FileVariable("relicBonus2", VT.STRING, SBT.STASH_ITEM),
        "var2" to FileVariable("var2", VT.INTEGER, SBT.STASH_ITEM),
        "xOffset" to FileVariable("xOffset", VT.INTEGER, SBT.STASH_MAIN),
        "yOffset" to FileVariable("yOffset", VT.INTEGER, SBT.STASH_MAIN),
    )
}
