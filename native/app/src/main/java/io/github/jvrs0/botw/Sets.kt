package io.github.jvrs0.botw

/** Satu barang dalam set favorit. */
data class SetEntry(val id: String, val quantity: Long, val flag: Long = 0, val value: Long = 0)

/** Kategori yang bisa disimpan sebagai set. */
val SET_CATEGORIES = listOf("weapons", "bows", "shields", "clothes", "materials")

/** Barang berurutan yang punya modifier; panah tidak termasuk. */
private fun ordered(category: String, id: String) =
    category in MODIFIERS && (category != "bows" || id.startsWith("Weapon_"))

private fun Editor.slots(category: String, categoryOf: (String) -> String) =
    items().indices.filter { categoryOf(items()[it]) == category && ordered(category, items()[it]) }

private fun Editor.modifier(category: String) =
    MODIFIERS[category]?.takeIf { has(it.first) && has(it.second) }

fun Editor.captureSet(category: String, categoryOf: (String) -> String): List<SetEntry> {
    var n = 0
    val result = ArrayList<SetEntry>()
    items().forEachIndexed { i, id ->
        if (categoryOf(id) != category) return@forEachIndexed
        val hashes = if (ordered(category, id)) modifier(category) else null
        result.add(
            if (hashes == null) SetEntry(id, quantity(i))
            else SetEntry(id, quantity(i), u32(hashes.first, n), u32(hashes.second, n))
        )
        if (ordered(category, id)) n++
    }
    return result
}

/**
 * Senjata, busur, dan perisai mengganti isi slot sesuai urutan; sisanya ditambahkan.
 * Barang lain: jumlahnya disamakan, atau ditambahkan kalau belum punya.
 * Mengembalikan banyaknya barang yang diterapkan.
 */
fun Editor.applySet(category: String, entries: List<SetEntry>, categoryOf: (String) -> String): Int {
    var applied = 0
    var n = 0
    for (entry in entries) {
        if (ordered(category, entry.id)) {
            val slot = slots(category, categoryOf).getOrNull(n)
            if (slot != null) {
                setItemName(slot, entry.id)
                setQuantity(slot, entry.quantity)
            } else if (!addItem(entry.id, entry.quantity)) continue
            modifier(category)?.let { (flags, values) -> setU32(flags, entry.flag, n); setU32(values, entry.value, n) }
            n++
        } else {
            val at = items().indexOf(entry.id)
            if (at >= 0) setQuantity(at, entry.quantity)
            else if (!addItem(entry.id, entry.quantity)) continue
        }
        applied++
    }
    return applied
}
