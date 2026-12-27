package io.github.jvrs0.botw

import java.nio.ByteBuffer

const val RUPEES = 0x23149bf8
const val MONS = 0xce7afed3.toInt()
const val HEARTS = 0x2906f327
const val STAMINA = 0x3adff047
const val POSITION = 0xa40ba103.toInt()
const val HORSE_SADDLES = 0x333aa6e5
const val HORSE_REINS = 0x6150c6be
const val HORSE_NAMES = 0x7b74e117
const val HORSE_MANES = 0x9c6cfd3f.toInt()
const val HORSE_TYPES = 0xc247b696.toInt()
const val ITEMS = 0x5f283289
const val QUANTITY = 0x6a09fc59
const val EQUIPPED = 0x824892be.toInt()
/** Data masakan, urut sesuai barang di kategori makanan: hash ke jumlah rekaman per barang. */
private val COOK = listOf(0xff95a905.toInt() to 2, 0x88929993.toInt() to 2, 0xda60b8cd.toInt() to 2) +
    listOf("CookMaterialName0", "CookMaterialName1", "CookMaterialName2", "CookMaterialName3", "CookMaterialName4")
        .map { java.util.zip.CRC32().apply { update(it.toByteArray()) }.value.toInt() to 16 }

// jenis dasar (ganjil); jenis larik = jenis dasar + 1
const val BOOL = 1
const val S32 = 3
const val F32 = 5
const val VEC2 = 7
const val VEC3 = 9
const val VEC4 = 11
const val STR32 = 13
const val STR64 = 15
const val STR256 = 17

/** Kategori yang punya modifier: hash flag dan hash nilainya. */
val MODIFIERS = mapOf(
    "weapons" to (0x57ee221d to 0xa6d926bc.toInt()),
    "bows" to (0x0cbf052a to 0x1e3fd294),
    "shields" to (0xc5238d2b.toInt() to 0x69f17e8a)
)

/** Mengubah data di tempat; byte yang tidak disentuh tetap sama. */
class Editor(val data: ByteArray, info: SaveInfo) {
    private val buf = ByteBuffer.wrap(data).order(info.order)
    private val offsets = HashMap<Int, Int>().apply {
        for (j in 12..data.size - 8 step 8) putIfAbsent(buf.getInt(j), j + 4)
    }

    fun has(hash: Int) = hash in offsets
    /** Panjang larik: banyaknya rekaman berurutan dengan hash yang sama. */
    fun size(hash: Int): Int {
        var p = (offsets[hash] ?: return 0) - 4
        var n = 0
        while (p + 8 <= data.size && buf.getInt(p) == hash) { n++; p += 8 }
        return n
    }
    private fun at(hash: Int, index: Int) = offsets.getValue(hash) + index * 8
    fun u32(hash: Int, i: Int = 0) = buf.getInt(at(hash, i)).toLong() and 0xffffffffL
    fun setU32(hash: Int, value: Long, i: Int = 0) { buf.putInt(at(hash, i), value.toInt()) }
    fun float(hash: Int, i: Int = 0) = buf.getFloat(at(hash, i))
    fun setFloat(hash: Int, value: Float, i: Int = 0) { buf.putFloat(at(hash, i), value) }

    // Teks: potongan 4 byte berjarak 8 byte; panjangnya 32, 64, atau 256
    private fun textByte(hash: Int, i: Int, k: Int, length: Int) =
        offsets.getValue(hash) + i * length * 2 + k / 4 * 8 + k % 4

    fun text(hash: Int, i: Int, length: Int = 64): String {
        val bytes = ByteArray(length) { data[textByte(hash, i, it, length)] }
        val end = bytes.indexOf(0).let { if (it < 0) length else it }
        return String(bytes, 0, end, Charsets.UTF_8)
    }

    fun setText(hash: Int, i: Int, value: String, length: Int = 64) {
        val raw = value.toByteArray()
        var used = minOf(raw.size, length - 1)
        // jangan memotong di tengah karakter UTF-8
        while (used > 0 && used < raw.size && raw[used].toInt() and 0xc0 == 0x80) used--
        val bytes = raw.copyOf(used).copyOf(length)
        for (k in 0 until length) data[textByte(hash, i, k, length)] = bytes[k]
    }

    fun itemName(i: Int) = text(ITEMS, i)

    fun setItemName(i: Int, id: String) {
        setText(ITEMS, i, id)
        names = null
    }

    private var names: List<String>? = null
    fun items(): List<String> = names ?: readItems().also { names = it }

    private fun readItems(): List<String> =
        if (!has(ITEMS) || !has(QUANTITY)) emptyList()
        else (0 until 420).asSequence().map(::itemName).takeWhile { it.isNotEmpty() }.toList()

    /** Tambah di urutan terakhir; false jika daftar penuh. */
    fun addItem(id: String, quantity: Long): Boolean {
        val n = items().size
        if (!has(ITEMS) || !has(QUANTITY) || n >= 420) return false
        setItemName(n, id)
        setQuantity(n, quantity)
        return true
    }

    /** Geser isi larik naik satu barang mulai dari from; sisa slot kosong tetap seperti aslinya. */
    private fun shift(hash: Int, words: Int, from: Int) {
        val count = size(hash) / words
        if (from !in 0 until count) return
        for (r in from * words until (count - 1) * words) buf.putInt(at(hash, r), buf.getInt(at(hash, r + words)))
    }

    /**
     * Hapus barang ke-i beserta data yang urutannya mengikuti.
     * rank: posisinya di antara barang sekategori (untuk busur, panah tidak dihitung); -1 jika tidak ada.
     */
    fun removeItem(i: Int, category: String, rank: Int) {
        val count = items().size
        if (i !in 0 until count) return
        val full = count == size(ITEMS) / 16
        shift(ITEMS, 16, i)
        shift(QUANTITY, 1, i)
        shift(EQUIPPED, 1, i)
        // daftar penuh: slot terakhir harus dikosongkan sendiri
        if (full) {
            setText(ITEMS, count - 1, "")
            setQuantity(count - 1, 0)
        }
        MODIFIERS[category]?.let { (flags, values) -> shift(flags, 1, rank); shift(values, 1, rank) }
        if (category == "food") COOK.forEach { (hash, words) -> shift(hash, words, rank) }
        names = null
    }

    fun snapshot() = data.clone()
    fun restore(old: ByteArray) { old.copyInto(data); names = null }

    fun quantity(i: Int) = u32(QUANTITY, i)
    fun setQuantity(i: Int, value: Long) = setU32(QUANTITY, value, i)
}
