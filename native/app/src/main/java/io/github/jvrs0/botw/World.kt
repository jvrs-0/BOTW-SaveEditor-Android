package io.github.jvrs0.botw

const val KOROK_COUNTER = 0x8a94e07a.toInt()
private const val KOROK_COMPLETE = 0x64622a86
const val PIN_TYPES = 0x9383490e.toInt()
const val PIN_POSITIONS = 0xea9def3f.toInt()
private const val EMPTY_X = -100000f

/** Shrine yang terkait Shrine Quest (42). */
private val QUEST_SHRINES = setOf(
    "Zuna Kai", "Ritaag Zumo", "Tu Ka'loh", "Tutsuwa Nima", "Gorae Torr",
    "Kayra Mah", "Tah Muhl", "Misae Suma", "Joloo Nah", "Sasa Kai",
    "Kema Zoos", "Dila Maag", "Korsh O'hu", "Dako Tah", "Suma Sahma",
    "Raqa Zunzo", "Hila Rao", "Tawa Jinn", "Tahno O'ah", "Kam Urog",
    "Kah Yah", "Lakna Rokee", "Shoqa Tatone", "Qukah Nata", "Shae Katha",
    "Korgu Chideh", "Mozo Shenno", "Voo Lota", "Bareeda Naag", "Qaza Tokki",
    "Jitan Sa'mi", "Dagah Keek", "Mezza Lo", "Shai Yota", "Daag Chokah",
    "Sheem Dagoze", "Ketoh Wawai", "Mijah Rokee", "Keeha Yoog", "Kuhn Sidajj",
    "Maag Halan", "Toh Yahsa")
/** Shrine Great Plateau, bagian dari quest utama. */
private val PLATEAU_SHRINES = setOf(
    "Oman Au", "Ja Baij", "Keh Namut", "Owa Daim")

/** Boleh dibuka massal: bukan DLC dan tidak terkait quest. */
fun bulkShrine(name: String, dlc: Boolean): Boolean {
    val short = name.removeSuffix(" Shrine")
    return !dlc && short !in QUEST_SHRINES && short !in PLATEAU_SHRINES
}

/** Penanda di peta: hash penandanya dan posisinya (null jika tidak diketahui). */
class Place(val hash: Int, val position: FloatArray?)

/** Tandai semua sebagai selesai; mengembalikan jumlah yang baru ditandai. */
fun Editor.mark(places: List<Place>): Int {
    val todo = places.filter { has(it.hash) && u32(it.hash) == 0L }
    todo.forEach { setU32(it.hash, 1) }
    return todo.size
}

/** Sama seperti app lama: penanda, penghitung, dan jumlah Korok Seed di tas ikut naik. */
fun Editor.unlockKoroks(places: List<Place>): Int {
    val added = mark(places)
    if (has(KOROK_COUNTER)) setU32(KOROK_COUNTER, u32(KOROK_COUNTER) + added)
    if (has(KOROK_COMPLETE)) setU32(KOROK_COMPLETE, 1)
    items().forEachIndexed { i, id -> if (id == "Obj_KorokNuts") setQuantity(i, quantity(i) + added) }
    return added
}

fun Editor.pinCount() = (0 until size(PIN_TYPES)).count { u32(PIN_TYPES, it) != 0xffffffffL }

/** Pasang pin untuk yang belum selesai, mulai dari yang terdekat dengan Link. */
fun Editor.addPins(places: List<Place>, icon: Int, limit: Int): Int {
    if (!has(POSITION)) return 0
    val x = float(POSITION, 0)
    val z = float(POSITION, 2)
    val targets = places.filter { it.position != null && has(it.hash) && u32(it.hash) == 0L }
        .sortedBy { val p = it.position!!; (p[0] - x) * (p[0] - x) + (p[2] - z) * (p[2] - z) }
    var added = 0
    for (place in targets) {
        if (added >= limit) break
        val slot = (0 until size(PIN_TYPES)).firstOrNull { u32(PIN_TYPES, it) == 0xffffffffL } ?: break
        // tiap pin punya tiga angka: x, y, z
        val at = (0 until size(PIN_POSITIONS) - 2 step 3).firstOrNull { float(PIN_POSITIONS, it) == EMPTY_X } ?: break
        setU32(PIN_TYPES, icon.toLong(), slot)
        for (axis in 0..2) setFloat(PIN_POSITIONS, place.position!![axis], at + axis)
        added++
    }
    return added
}

fun Editor.clearPins() {
    for (i in 0 until size(PIN_TYPES)) setU32(PIN_TYPES, 0xffffffffL, i)
    for (i in 0 until size(PIN_POSITIONS)) setFloat(PIN_POSITIONS, if (i % 3 == 0) EMPTY_X else 0f, i)
}

private fun crc(name: String) = java.util.zip.CRC32().apply { update(name.toByteArray()) }.value.toInt()

/** Flag menara: peta wilayah (MapTower_NN) dan titik fast travel. Nomor 07 (Great Plateau, quest utama) dilewati. */
val TOWER_FLAGS: List<Place> = (1..15).filter { it != 7 }.flatMap {
    val n = "%02d".format(java.util.Locale.ROOT, it)
    listOf(Place(crc("MapTower_$n"), null), Place(crc("Location_MapTower$n"), null))
}

/** Flag Location_DungeonNNN ke Open_DungeonNNN (pintu terbuka, bisa fast travel). */
private val OPEN_FLAGS: Map<Int, Int> = (0..150).associate {
    val n = "%03d".format(java.util.Locale.ROOT, it)
    crc("Location_Dungeon$n") to crc("Open_Dungeon$n")
}

/** Dua flag yang dibutuhkan supaya sebuah shrine aktif: ditemukan dan terbuka. */
fun shrineFlags(found: Int): List<Place> =
    listOfNotNull(Place(found, null), OPEN_FLAGS[found]?.let { Place(it, null) })
