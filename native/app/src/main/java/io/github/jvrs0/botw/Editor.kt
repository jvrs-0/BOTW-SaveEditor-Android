package io.github.jvrs0.botw

import java.nio.ByteBuffer

const val RUPEES = 0x23149bf8
const val MONS = 0xce7afed3.toInt()
const val HEARTS = 0x2906f327
const val STAMINA = 0x3adff047
const val POSITION = 0xa40ba103.toInt()
private const val ITEMS = 0x5f283289
private const val QUANTITY = 0x6a09fc59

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
    private fun at(hash: Int, index: Int) = offsets.getValue(hash) + index * 8
    fun u32(hash: Int, i: Int = 0) = buf.getInt(at(hash, i)).toLong() and 0xffffffffL
    fun setU32(hash: Int, value: Long, i: Int = 0) { buf.putInt(at(hash, i), value.toInt()) }
    fun float(hash: Int, i: Int = 0) = buf.getFloat(at(hash, i))
    fun setFloat(hash: Int, value: Float, i: Int = 0) { buf.putFloat(at(hash, i), value) }

    // Nama item: 16 potongan 4 byte, berjarak 8 byte, total 0x80 per item
    private fun nameByte(item: Int, k: Int) = offsets.getValue(ITEMS) + item * 0x80 + k / 4 * 8 + k % 4

    fun itemName(i: Int): String {
        val bytes = ByteArray(64) { data[nameByte(i, it)] }
        val end = bytes.indexOf(0).let { if (it < 0) 64 else it }
        return String(bytes, 0, end, Charsets.UTF_8)
    }

    fun setItemName(i: Int, id: String) {
        val bytes = id.toByteArray().copyOf(64)
        for (k in 0 until 64) data[nameByte(i, k)] = bytes[k]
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

    fun snapshot() = data.clone()
    fun restore(old: ByteArray) { old.copyInto(data); names = null }

    fun quantity(i: Int) = u32(QUANTITY, i)
    fun setQuantity(i: Int, value: Long) = setU32(QUANTITY, value, i)
}
