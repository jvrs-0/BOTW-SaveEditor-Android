package io.github.jvrs0.botw

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object Zip {
    fun isZip(data: ByteArray) = data.size > 4 && data[0] == 'P'.code.toByte() && data[1] == 'K'.code.toByte()

    fun read(data: ByteArray): LinkedHashMap<String, ByteArray> {
        val files = LinkedHashMap<String, ByteArray>()
        var total = 0L
        ZipInputStream(data.inputStream()).use { zip ->
            val chunk = ByteArray(32768)
            while (true) {
                val entry = zip.nextEntry ?: break
                val out = ByteArrayOutputStream()
                while (true) {
                    val n = zip.read(chunk)
                    if (n < 0) break
                    total += n
                    require(total <= 100_000_000) { "Isi ZIP terlalu besar" }
                    out.write(chunk, 0, n)
                }
                files[entry.name] = out.toByteArray()
            }
        }
        return files
    }

    fun saves(files: Map<String, ByteArray>) = files.keys
        .filter { it.substringAfterLast('/').equals("game_data.sav", true) && "__MACOSX" !in it }.sorted()

    /** Waktu ubah tiap file di dalam ZIP. */
    fun times(data: ByteArray): Map<String, Long> {
        val times = HashMap<String, Long>()
        ZipInputStream(data.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.time > 0) times[entry.name] = entry.time
            }
        }
        return times
    }

    /** Gambar slot: caption.jpg di folder yang sama dengan game_data.sav. */
    fun caption(files: Map<String, ByteArray>, save: String): ByteArray? {
        val folder = save.substring(0, save.lastIndexOf('/') + 1)
        return files.entries.firstOrNull { it.key.equals(folder + "caption.jpg", true) }?.value
    }

    /** times: waktu asli tiap file, supaya tanggal slot tidak berubah setelah disimpan. */
    fun write(files: Map<String, ByteArray>, times: Map<String, Long> = emptyMap()): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name).also { entry -> times[name]?.let { entry.time = it } })
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
