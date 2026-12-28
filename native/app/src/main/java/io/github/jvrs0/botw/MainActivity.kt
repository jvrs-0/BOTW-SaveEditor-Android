package io.github.jvrs0.botw

import android.content.ClipData
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.*
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** File yang sedang dibuka; files != null jika berasal dari ZIP. */
class Loaded(
    val uri: Uri, val editor: Editor, val info: SaveInfo,
    val files: LinkedHashMap<String, ByteArray>?, val path: String?,
    private val times: Map<String, Long> = emptyMap()
) {
    /** Isi saat dibuka (atau terakhir ditimpa), untuk ringkasan perubahan. */
    var original = editor.snapshot()

    fun output() = if (files == null) editor.data.clone()
        else Zip.write(LinkedHashMap(files).apply { put(path!!, editor.data) }, times)
}

class Pending(
    val uri: Uri, val files: LinkedHashMap<String, ByteArray>, val slots: List<String>,
    val times: Map<String, Long>
)

var english by mutableStateOf(false)
fun tr(id: String, en: String) = if (english) en else id

class MainActivity : ComponentActivity() {
    private val storage by lazy { Storage(applicationContext) }
    val game by lazy { GameData(applicationContext) }
    var loaded by mutableStateOf<Loaded?>(null)
    var pending by mutableStateOf<Pending?>(null)
    var message by mutableStateOf("")
    var busy by mutableStateOf(false)

    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    var fullScreen by mutableStateOf(true)
        private set

    fun changeFullScreen(on: Boolean) {
        fullScreen = on
        prefs.edit().putBoolean("fullscreen", on).apply()
        applyStatusBar()
    }

    fun changeLanguage(toEnglish: Boolean) {
        english = toEnglish
        prefs.edit().putBoolean("english", toEnglish).apply()
        message = ""
    }

    private fun task(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        lifecycleScope.launch {
            try { block() } catch (e: Exception) { message = tr("Gagal: ${e.message}", "Failed: ${e.message}") } finally { busy = false }
        }
    }

    private fun parse(uri: Uri, data: ByteArray, files: LinkedHashMap<String, ByteArray>?, path: String?,
                      times: Map<String, Long> = emptyMap()): Loaded {
        val info = SaveFile.detect(data) ?: error(tr("Bukan game_data.sav BOTW yang dikenali", "Not a recognized BOTW game_data.sav"))
        return Loaded(uri, Editor(data.clone(), info), info, files, path, times)
    }

    fun open(uri: Uri) = task { load(uri) }

    private fun extension(file: Loaded) = if (file.files == null) "sav" else "zip"

    fun backups() = loaded?.let { storage.backups(extension(it)) }.orEmpty()

    fun backupLabel(backup: java.io.File) = storage.label(backup)
    fun renameBackup(backup: java.io.File, label: String) = storage.rename(backup, label)
    fun deleteBackup(backup: java.io.File) = storage.delete(backup)

    fun backupCount() = storage.allBackups().size

    fun exportBackups(uri: Uri) = task {
        val n = withContext(Dispatchers.IO) { storage.export(uri) }
        message = tr("$n backup diekspor", "$n backups exported")
    }

    fun shareBackup(backup: java.io.File) {
        try {
            val uri = FileProvider.getUriForFile(this, "$packageName.files", backup)
            val send = Intent(Intent.ACTION_SEND).setType("application/octet-stream")
                .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = ClipData.newRawUri("", uri)
            startActivity(Intent.createChooser(send, tr("Bagikan backup", "Share backup")))
        } catch (e: Exception) { message = tr("Gagal: ${e.message}", "Failed: ${e.message}") }
    }

    /** Set favorit disimpan per kategori sebagai JSON: {nama: [[id, jumlah, flag, nilai], ...]}. */
    fun sets(category: String): Map<String, List<SetEntry>> {
        val json = JSONObject(getSharedPreferences("sets", MODE_PRIVATE).getString(category, "{}")!!)
        return json.keys().asSequence().sorted().associateWith { name ->
            val a = json.getJSONArray(name)
            (0 until a.length()).map { a.getJSONArray(it) }
                .map { SetEntry(it.getString(0), it.getLong(1), it.getLong(2), it.getLong(3)) }
        }
    }

    /** entries null = hapus set. */
    fun saveSet(category: String, name: String, entries: List<SetEntry>?) {
        val prefs = getSharedPreferences("sets", MODE_PRIVATE)
        val json = JSONObject(prefs.getString(category, "{}")!!)
        if (entries == null) json.remove(name)
        else json.put(name, JSONArray(entries.map { JSONArray(listOf(it.id, it.quantity, it.flag, it.value)) }))
        prefs.edit().putString(category, json.toString()).apply()
    }

    /** Timpa file yang sedang dibuka dengan backup; isi sekarang di-backup dulu. */
    fun restore(backup: java.io.File) {
        val file = loaded ?: return
        task {
            withContext(Dispatchers.IO) {
                // baca dulu: backup baru bisa menghapus backup tertua
                val data = backup.readBytes()
                storage.backup(storage.read(file.uri), extension(file))
                storage.write(file.uri, data)
            }
            load(file.uri)
            message = tr("Backup dipulihkan", "Backup restored")
        }
    }

    private suspend fun load(uri: Uri) {
        loaded = null
        pending = null
        // siapkan ikon di latar belakang selagi file dibuka
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { game.items.values.filter { it.icon >= 0 }.map { it.sheet }.distinct().forEach { game.sheet(it) } }
        }
        message = ""
        withContext(Dispatchers.IO) { game.items }
        val raw = withContext(Dispatchers.IO) { storage.read(uri) }
        val zip = Zip.isZip(raw)
        val copied = withContext(Dispatchers.IO) { storage.backup(raw, if (zip) "zip" else "sav") }
        message = if (copied) tr("Backup dibuat", "Backup created") else tr("Backup hanya tersimpan di dalam app", "Backup only stored inside the app")
        if (!zip) loaded = parse(uri, raw, null, null)
        else {
            val files = withContext(Dispatchers.IO) { Zip.read(raw) }
            val times = withContext(Dispatchers.IO) { Zip.times(raw) }
            // terbaru di atas, seperti daftar Load di game
            val slots = Zip.saves(files).sortedByDescending { times[it] ?: 0L }
            require(slots.isNotEmpty()) { tr("Tidak ada game_data.sav di dalam ZIP", "No game_data.sav in the ZIP") }
            val next = Pending(uri, files, slots, times)
            if (slots.size == 1) select(next, slots[0]) else pending = next
        }
    }

    fun select(from: Pending, path: String) {
        pending = null
        try { loaded = parse(from.uri, from.files.getValue(path), from.files, path, from.times) }
        catch (e: Exception) { message = tr("Gagal: ${e.message}", "Failed: ${e.message}") }
    }

    fun save(uri: Uri) = task {
        val file = loaded ?: error(tr("Buka ulang file save dulu", "Reopen the save file first"))
        withContext(Dispatchers.IO) { storage.write(uri, file.output()) }
        if (uri == file.uri) file.original = file.editor.snapshot()
        message = tr("Tersimpan dan sudah diverifikasi", "Saved and verified")
    }

    /** Layar penuh menyembunyikan status bar; geser dari atas untuk memunculkannya sebentar. */
    private fun applyStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (fullScreen) hide(WindowInsetsCompat.Type.statusBars())
            else show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyStatusBar()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Catat crash, lalu tampilkan saat app dibuka lagi (tanpa Compose, supaya pasti muncul)
        val log = java.io.File(filesDir, "crash.txt")
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { log.writeText(error.stackTraceToString().take(4000)) }
            previous?.uncaughtException(thread, error)
        }
        if (log.exists()) {
            val text = log.readText()
            log.delete()
            android.app.AlertDialog.Builder(this).setTitle("App tadi crash").setMessage(text)
                .setPositiveButton("Lanjut") { _, _ -> recreate() }.setCancelable(false).show()
            return
        }
        english = prefs.getBoolean("english", false)
        fullScreen = prefs.getBoolean("fullscreen", true)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        // izinkan latar mengisi area notch
        if (Build.VERSION.SDK_INT >= 28) window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        applyStatusBar()
        setContent {
            MaterialTheme(colorScheme = Glassy) {
                Surface(Modifier.fillMaxSize()) { Screen(this) }
            }
        }
    }
}
