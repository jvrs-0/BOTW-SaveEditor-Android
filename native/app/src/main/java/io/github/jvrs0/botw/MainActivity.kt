package io.github.jvrs0.botw

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private class Loaded(val uri: Uri, val data: ByteArray, val info: SaveInfo)

class MainActivity : ComponentActivity() {
    private val storage by lazy { Storage(applicationContext) }
    private var loaded by mutableStateOf<Loaded?>(null)
    private var message by mutableStateOf("")
    private var busy by mutableStateOf(false)

    private fun task(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        lifecycleScope.launch {
            try {
                block()
            } catch (e: Exception) {
                message = "Gagal: ${e.message}"
            } finally {
                busy = false
            }
        }
    }

    private fun open(uri: Uri) = task {
        loaded = null
        message = ""
        val (file, copied) = withContext(Dispatchers.IO) {
            val data = storage.read(uri)
            val info = SaveFile.detect(data) ?: error("Bukan game_data.sav BOTW yang dikenali")
            Loaded(uri, data, info) to storage.backup(data)
        }
        loaded = file
        message = if (copied) "Backup dibuat" else "Backup hanya tersimpan di dalam app"
    }

    private fun save(uri: Uri) = task {
        val file = loaded ?: error("Buka ulang file save dulu")
        withContext(Dispatchers.IO) { storage.write(uri, file.data) }
        message = "Tersimpan, identik byte per byte"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) { Screen() }
            }
        }
    }

    @Composable
    private fun Screen() {
        var confirm by remember { mutableStateOf(false) }
        val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(::open) }
        val saver = rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/octet-stream")
        ) { it?.let(::save) }
        val full = Modifier.fillMaxWidth()

        Column(Modifier.safeDrawingPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("BOTW Toolbox Native", style = MaterialTheme.typography.headlineSmall)
            Button({ opener.launch(arrayOf("*/*")) }, full, enabled = !busy) { Text("Buka game_data.sav") }
            loaded?.let {
                val mod = if (it.info.modded) " (mod)" else ""
                Card(full) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Versi: ${it.info.version}$mod")
                        Text("Konsol: ${it.info.console}")
                        Text("Ukuran: ${it.data.size} byte")
                    }
                }
                Button({ saver.launch("game_data.sav") }, full, enabled = !busy) { Text("Simpan sebagai") }
                OutlinedButton({ confirm = true }, full, enabled = !busy) { Text("Timpa file asli") }
            }
            if (busy) LinearProgressIndicator(full)
            Text(message)
        }

        if (confirm) AlertDialog(
            onDismissRequest = { confirm = false },
            text = { Text("Timpa file asli?") },
            confirmButton = { TextButton({ confirm = false; loaded?.let { save(it.uri) } }) { Text("Timpa") } },
            dismissButton = { TextButton({ confirm = false }) { Text("Batal") } }
        )
    }
}
