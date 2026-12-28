package io.github.jvrs0.botw

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val LIMIT = 30_000_000

class Storage(private val context: Context) {
    private val labels = context.getSharedPreferences("backup_names", Context.MODE_PRIVATE)
    fun label(backup: File) = labels.getString(backup.name, "").orEmpty()
    fun rename(backup: File, label: String) {
        labels.edit().apply { if (label.isBlank()) remove(backup.name) else putString(backup.name, label.trim()) }.apply()
    }
    fun delete(backup: File) {
        backup.delete()
        rename(backup, "")
    }

    /** Semua backup internal (sav dan zip). */
    fun allBackups(): List<File> = File(context.filesDir, "backups").listFiles()
        ?.filter { it.isFile }?.sortedByDescending { it.name }.orEmpty()

    /** Kemas semua backup ke satu ZIP; nama backup ikut di depan nama file. Mengembalikan jumlahnya. */
    fun export(uri: Uri): Int {
        val files = allBackups()
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("File tidak bisa ditulis")
        ZipOutputStream(out).use { zip ->
            for (file in files) {
                val label = label(file).replace(Regex("""[\\/:*?"<>|]"""), "_")
                zip.putNextEntry(ZipEntry(if (label.isEmpty()) file.name else "${label}_${file.name}"))
                file.inputStream().use { it.copyTo(zip) }
                zip.closeEntry()
            }
        }
        return files.size
    }

    fun read(uri: Uri): ByteArray {
        val input = context.contentResolver.openInputStream(uri) ?: throw IOException("File tidak bisa dibuka")
        return input.use {
            val out = ByteArrayOutputStream()
            val chunk = ByteArray(32768)
            while (true) {
                val n = it.read(chunk)
                if (n < 0) break
                out.write(chunk, 0, n)
                if (out.size() > LIMIT) throw IOException("File terlalu besar")
            }
            out.toByteArray()
        }
    }

    /** Tulis lalu baca ulang; gagal jika hasilnya tidak identik. */
    fun write(uri: Uri, data: ByteArray) {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("File tidak bisa ditulis")
        out.use { it.write(data) }
        if (!read(uri).contentEquals(data)) throw IOException("Hasil tulis berbeda dengan data")
    }

    /** Backup internal, terbaru dulu. */
    fun backups(extension: String): List<File> = File(context.filesDir, "backups").listFiles()
        ?.filter { it.name.endsWith(".$extension") }?.sortedByDescending { it.name }.orEmpty()

    /** Salinan internal wajib berhasil. Mengembalikan true jika salinan di Download juga berhasil. */
    fun backup(data: ByteArray, extension: String): Boolean {
        val name = "${System.currentTimeMillis()}-game_data.$extension"
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        File(dir, name).writeBytes(data)
        // backup yang diberi nama tidak ikut terhapus otomatis
        dir.listFiles()?.filter { label(it).isEmpty() }?.sortedByDescending { it.name }?.drop(20)?.forEach { it.delete() }
        if (Build.VERSION.SDK_INT < 29) {
            val external = context.getExternalFilesDir(null) ?: return false
            return runCatching { File(external, name).writeBytes(data) }.isSuccess
        }
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, name)
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/BOTW-Backup")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)!!
            context.contentResolver.openOutputStream(uri)!!.use { it.write(data) }
        }.isSuccess
    }
}
