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

    fun write(files: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, bytes) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }
}
