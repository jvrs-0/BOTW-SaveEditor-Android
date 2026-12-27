package io.github.jvrs0.botw

import java.nio.ByteBuffer

class Change(val label: String, val detail: String)

/**
 * Daftar perbedaan antara isi save saat dibuka dan sekarang.
 * describe: nama dan jenis dasar sebuah hash dari data master (null jika tidak dikenal).
 */
fun changes(
    original: ByteArray, now: Editor, info: SaveInfo, english: Boolean,
    itemName: (String) -> String, describe: (Int) -> Pair<String, Int>?
): List<Change> {
    fun t(id: String, en: String) = if (english) en else id
    val result = ArrayList<Change>()

    val old = Editor(original, info)
    val before = old.items()
    val after = now.items()
    // urutan bersama terpanjang, berdasarkan nama barang
    val common = Array(before.size + 1) { IntArray(after.size + 1) }
    for (i in before.indices.reversed()) for (j in after.indices.reversed()) {
        common[i][j] = if (before[i] == after[j]) common[i + 1][j + 1] + 1
        else maxOf(common[i + 1][j], common[i][j + 1])
    }
    var i = 0
    var j = 0
    while (i < before.size || j < after.size) {
        val a = before.getOrNull(i)
        val b = after.getOrNull(j)
        if (a != null && a == b) {
            val qa = old.quantity(i)
            val qb = now.quantity(j)
            if (qa != qb) result.add(Change("Slot #$j", "${itemName(a)}: $qa → $qb"))
            i++; j++
        } else if (a != null && b != null && common[i + 1][j + 1] == common[i][j]) {
            result.add(Change("Slot #$j", "${itemName(a)} (${old.quantity(i)}) → ${itemName(b)} (${now.quantity(j)})"))
            i++; j++
        } else if (b == null || (a != null && common[i + 1][j] >= common[i][j + 1])) {
            result.add(Change("Slot #$i", t("dihapus", "removed") + ": ${itemName(a!!)}"))
            i++
        } else {
            result.add(Change("Slot #$j", t("ditambah", "added") + ": ${itemName(b)} (${now.quantity(j)})"))
            j++
        }
    }

    val x = ByteBuffer.wrap(original).order(info.order)
    val y = ByteBuffer.wrap(now.data).order(info.order)
    // hash -> posisi rekaman yang nilainya berubah
    val changed = LinkedHashMap<Int, MutableList<Int>>()
    for (p in 12..now.data.size - 8 step 8) {
        if (x.getInt(p + 4) != y.getInt(p + 4)) changed.getOrPut(y.getInt(p)) { ArrayList() }.add(p + 4)
    }
    changed.remove(ITEMS)
    changed.remove(QUANTITY)

    for ((hash, at) in changed) {
        val known = when (hash) {
            RUPEES -> "Rupee"
            MONS -> "Mon"
            HEARTS -> t("Hati (seperempat)", "Hearts (quarters)")
            STAMINA -> "Stamina"
            POSITION -> t("Koordinat Link", "Link's coordinates")
            KOROK_COUNTER -> t("Penghitung Korok", "Korok counter")
            PIN_TYPES -> t("Pin peta", "Map pins")
            PIN_POSITIONS -> t("Posisi pin", "Pin positions")
            HORSE_NAMES, HORSE_TYPES, HORSE_SADDLES, HORSE_REINS, HORSE_MANES -> t("Kuda", "Horses")
            MODIFIERS.getValue("weapons").first, MODIFIERS.getValue("weapons").second -> t("Modifier senjata", "Weapon modifiers")
            MODIFIERS.getValue("bows").first, MODIFIERS.getValue("bows").second -> t("Modifier busur", "Bow modifiers")
            MODIFIERS.getValue("shields").first, MODIFIERS.getValue("shields").second -> t("Modifier perisai", "Shield modifiers")
            else -> null
        }
        val key = describe(hash)
        val label = known ?: key?.first ?: "0x%08x".format(hash)
        val float = hash == STAMINA || hash == POSITION || (known == null && key != null && key.second in listOf(F32, VEC2, VEC3, VEC4))
        fun value(buf: ByteBuffer, p: Int) = if (float) buf.getFloat(p).toString() else buf.getInt(p).toString()
        val text = key != null && key.second >= STR32
        val detail = if (at.size == 1 && !text) "${value(x, at[0])} → ${value(y, at[0])}"
            else "${at.size} " + t("bagian berubah", "parts changed")
        result.add(Change(label, detail))
    }
    return result
}
