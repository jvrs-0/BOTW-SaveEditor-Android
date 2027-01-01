package io.github.jvrs0.botw

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class Item(val id: String, val name: String, val category: String, val sheet: String, val icon: Int)

class MasterKey(val hash: Int, val type: Int, val name: String) {
    val base = if (type % 2 == 0) type - 1 else type
    val isArray = type % 2 == 0
    /** Banyaknya rekaman 8 byte untuk satu nilai. */
    val records = when (base) { VEC2 -> 2; VEC3 -> 3; VEC4 -> 4; STR32 -> 8; STR64 -> 16; STR256 -> 64; else -> 1 }
}

/** Satu baris di editor master: elemen ke-index dari sebuah hash. */
class MasterRow(val key: MasterKey, val index: Int) {
    val label = if (key.isArray) "${key.name}[$index]" else key.name
}

class GameData(private val context: Context) {
    private val json by lazy { JSONObject(context.assets.open("data.json").bufferedReader().use { it.readText() }) }
    val items by lazy {
        val a = json.getJSONArray("items")
        (0 until a.length()).map { a.getJSONArray(it) }
            .associate { it.getString(0) to Item(it.getString(0), it.getString(1), it.getString(2), it.getString(3), it.getInt(4)) }
    }
    val modifiers by lazy { pairs(json.getJSONArray("mods")) }
    val dyes by lazy { pairs(json.getJSONArray("dyes")) }
    /** Pilihan kuda: "types", "saddles", atau "reins" sebagai (id, nama). */
    fun horse(kind: String) = json.getJSONObject("horse").getJSONArray(kind).let { a ->
        (0 until a.length()).map { a.getJSONArray(it).let { p -> p.getString(0) to p.getString(1) } }
    }
    fun places(kind: String) = json.getJSONObject("world").getJSONArray(kind).let { a ->
        (0 until a.length()).map { a.getJSONArray(it) }.map { p ->
            Place(p.getLong(0).toInt(),
                if (p.length() < 4) null else FloatArray(3) { p.getDouble(it + 1).toFloat() })
        }
    }
    /** Lokasi yang punya koordinat, dengan nama. Memuat data master: panggil dari thread latar. */
    fun teleports(): List<Pair<String, FloatArray>> {
        val names = master.associate { it.hash to it.name }
        return places("locations").mapNotNull { p ->
            val position = p.position ?: return@mapNotNull null
            val name = (names[p.hash] ?: "?").removePrefix("Location_")
                .replace(Regex("(?<=[a-z])(?=[A-Z0-9])"), " ").replace('_', ' ')
            name to position
        }.sortedBy { it.first }
    }
    /** Shrine: posisi teleport, wilayah menara, dan flag status. */
    val shrines by lazy {
        context.assets.open("shrines.txt").bufferedReader().useLines { lines ->
            lines.map { it.split(';') }.map { p ->
                Shrine(p[0], FloatArray(3) { p[it + 1].toFloat() }, p[4], p[5] == "1", p[6].toInt(), p[7].toInt())
            }.toList()
        }
    }
    /** Quest: kategori, judul, dan flag status. */
    val quests by lazy {
        context.assets.open("quests.txt").bufferedReader().useLines { lines ->
            lines.map { it.split(';') }.map { p -> Quest(p[0], p[1], p[2], p[3], p[4] == "1") }.toList()
        }
    }
    /** Data editor master (besar): akses pertama harus dari thread latar. */
    val master by lazy {
        context.assets.open("master.txt").bufferedReader().useLines { lines ->
            lines.map { it.split(';', limit = 3) }
                .map { MasterKey(it[0].toLong().toInt(), it[1].toInt(), it[2]) }.toList()
        }
    }
    private fun pairs(a: JSONArray) = (0 until a.length()).map { a.getJSONArray(it).let { p -> p.getLong(0) to p.getString(1) } }

    private val sheets = ConcurrentHashMap<String, ImageBitmap>()
    fun cached(name: String) = sheets[name]
    /** Decode PNG itu berat: panggil hanya dari thread latar. */
    @Synchronized
    fun sheet(name: String) = sheets.getOrPut(name) {
        context.assets.open("$name.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
    }

    fun item(id: String) = items[id] ?: Item(id, id, "other", "", -1)
}
