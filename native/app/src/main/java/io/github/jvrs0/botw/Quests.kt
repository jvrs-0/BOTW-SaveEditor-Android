package io.github.jvrs0.botw

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.zip.CRC32

class Quest(val category: String, val title: String, finished: String, activated: String, val dlc: Boolean) {
    // hash flag = CRC32 dari namanya
    val finished = hash(finished)
    val activated = hash(activated)

    private fun hash(name: String) = CRC32().apply { update(name.toByteArray()) }.value.toInt()
}

/** 0 belum mulai, 1 aktif, 2 selesai, -1 tidak ada di save. */
private fun status(e: Editor, q: Quest) = when {
    !e.has(q.finished) -> -1
    e.u32(q.finished) != 0L -> 2
    e.has(q.activated) && e.u32(q.activated) != 0L -> 1
    else -> 0
}

/** Daftar quest dan statusnya. Hanya membaca; flag tidak diubah. */
@Composable
fun Quests(game: GameData, e: Editor) {
    var category by remember { mutableStateOf("main") }
    var filter by remember { mutableStateOf(-1) } // -1 semua
    var search by remember { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("main" to "Main", "shrine" to "Shrine", "side" to "Side").forEach { (key, label) ->
                GlassChip(label, category == key) { category = key }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassChip(tr("Semua", "All"), filter == -1) { filter = -1 }
            GlassChip(tr("Belum mulai", "Not started"), filter == 0) { filter = 0 }
            GlassChip(tr("Aktif", "Active"), filter == 1) { filter = 1 }
            GlassChip(tr("Selesai", "Completed"), filter == 2) { filter = 2 }
        }
        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(tr("Cari quest", "Search quests")) })
        val group = game.quests.filter { it.category == category }
        val done = group.count { status(e, it) == 2 }
        val total = group.count { status(e, it) >= 0 }
        Text(tr("$done/$total selesai", "$done/$total completed"), style = MaterialTheme.typography.bodySmall)
        val shown = group.filter {
            it.title.contains(search.trim(), true) && (filter == -1 || status(e, it) == filter)
        }
        key(category, filter) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown) { q ->
                    val (label, color) = when (status(e, q)) {
                        2 -> tr("✓ Selesai", "✓ Completed") to Green
                        1 -> tr("Aktif", "Active") to Gold
                        0 -> tr("Belum mulai", "Not started") to Color.White
                        else -> tr("Tidak ada di save ini", "Not in this save") to Muted
                    }
                    GlassCard(Modifier.fillMaxWidth()) {
                        Text(q.title + if (q.dlc) " · DLC" else "", style = MaterialTheme.typography.titleMedium)
                        Text(label, color = color)
                    }
                }
            }
        }
    }
}
