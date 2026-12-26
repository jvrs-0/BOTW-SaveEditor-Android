package io.github.jvrs0.botw

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

data class Item(val id: String, val name: String, val category: String, val sheet: String, val icon: Int)

const val BOOL = 1
const val S32 = 3
const val F32 = 5

class MasterKey(val hash: Int, val type: Int, val name: String)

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
