package io.github.jvrs0.botw

import java.util.zip.CRC32

/**
 * Quest yang syaratnya hanya barang: flag dinyalakan dan barang ditambahkan,
 * lalu hadiah serta flag selesai diberikan skrip NPC di game.
 */
class Preparation(
    val prefix: String,
    val flags: List<String>,
    val item: String,
    val itemName: String,
    val count: Int,
    val npc: String,
    val rupees: Int,
    val tested: Boolean = false
)

private val SIMPLE = listOf("Ready", "Activated")

val PREPARATIONS = listOf(
    Preparation("HatenoMini_LoveInsects", listOf("Activated", "Answer", "Ready", "Report"),
        "Animal_Insect_H", "Restless Cricket", 10, "Manny (Hateno)", 100, tested = true),
    Preparation("GoronMini_ImportGem", SIMPLE, "Item_Ore_F", "Amber", 10, "Ramella (Goron City)", 500),
    Preparation("RitoMini_Flint", SIMPLE, "Item_Ore_I", "Flint", 1, "Jogo (Rito Village)", 100),
    Preparation("RitoUmayadoMini_HotRecipe", SIMPLE, "Item_Material_02", "Goron Spice", 1, "Rito Stable", 50),
    Preparation("Gerudo_Ch_SandWarm", SIMPLE, "Item_Enemy_25", "Molduga Guts", 1, "Malena (Kara Kara Bazaar)", 300)
)

private fun flagHash(name: String) = CRC32().apply { update(name.toByteArray()) }.value.toInt()

fun preparation(finishedHash: Int) = PREPARATIONS.firstOrNull { flagHash("${it.prefix}_Finish") == finishedHash }

/** false kalau flag tidak ada di save atau inventaris penuh; data tidak diubah sama sekali. */
fun Editor.prepare(p: Preparation): Boolean {
    val flags = p.flags.map { flagHash("${p.prefix}_$it") }
    if (!flags.all(::has) || !has(ITEMS) || !has(QUANTITY)) return false
    val at = items().indexOf(p.item)
    if (at >= 0) {
        if (quantity(at) < p.count) setQuantity(at, p.count.toLong())
    } else if (!addItem(p.item, p.count.toLong())) return false
    flags.forEach { setU32(it, 1) }
    return true
}
