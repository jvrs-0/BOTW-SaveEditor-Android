package io.github.jvrs0.botw

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Menu Shrine: pindahkan Link ke titik fast travel sebuah shrine. */
@Composable
fun Shrines(game: GameData, e: Editor) {
    var search by remember { mutableStateOf("") }
    var undo by remember { mutableStateOf<ByteArray?>(null) }
    var chosen by remember { mutableStateOf("") }
    if (!e.has(POSITION)) {
        Text(tr("Koordinat Link tidak ditemukan", "Link's position not found"))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Pakai saat Link berada di luar ruangan. Simpan setelah memilih.",
            "Use when Link is outdoors. Save after choosing."), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(tr("Cari shrine", "Search shrines")) })
        undo?.let { old ->
            TextButton({ e.restore(old); undo = null }) {
                Text(tr("Batalkan teleport ke $chosen", "Undo teleport to $chosen"))
            }
        }
        val list = game.shrines.filter { it.first.contains(search.trim(), true) }
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(list) { (name, position) ->
                GlassCard(Modifier.fillMaxWidth().clickable {
                    if (undo == null) undo = e.snapshot()
                    position.forEachIndexed { i, v -> e.setFloat(POSITION, v, i) }
                    chosen = name
                }) { Text(name) }
            }
        }
    }
}
