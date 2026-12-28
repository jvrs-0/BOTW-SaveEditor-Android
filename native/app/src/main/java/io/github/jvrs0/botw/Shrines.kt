package io.github.jvrs0.botw

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class Shrine(val name: String, val position: FloatArray, val region: String, val dlc: Boolean,
             val found: Int, val done: Int)

/** 0 belum ditemukan, 1 belum selesai, 2 selesai, -1 tidak ada di save (misalnya tanpa DLC). */
private fun status(e: Editor, s: Shrine) = when {
    !e.has(s.found) || !e.has(s.done) -> -1
    e.u32(s.done) != 0L -> 2
    e.u32(s.found) != 0L -> 1
    else -> 0
}

/** Menu Shrine: pindahkan Link ke titik fast travel sebuah shrine. */
@Composable
fun Shrines(game: GameData, e: Editor) {
    var search by remember { mutableStateOf("") }
    var undo by remember { mutableStateOf<FloatArray?>(null) }
    var opened by remember { mutableStateOf(emptyList<Place>()) }
    var chosen by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(-1) } // -1 semua
    var open by remember { mutableStateOf(setOf<String>()) }
    var towers by remember { mutableStateOf(emptyList<Place>()) }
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
            TextButton({ old.forEachIndexed { i, v -> e.setFloat(POSITION, v, i) }; undo = null }) {
                Text(tr("Batalkan teleport ke $chosen", "Undo teleport to $chosen"))
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassChip(tr("Semua", "All"), filter == -1) { filter = -1 }
            GlassChip(tr("Belum ditemukan", "Not found"), filter == 0) { filter = 0 }
            GlassChip(tr("Belum selesai", "Not cleared"), filter == 1) { filter = 1 }
            GlassChip(tr("Selesai", "Cleared"), filter == 2) { filter = 2 }
        }
        val locked = game.shrines.filter { bulkShrine(it.name, it.dlc) && status(e, it) == 0 }
        Button({
            val places = locked.map { Place(it.found, it.position) }
            e.mark(places)
            opened = opened + places
        }, Modifier.fillMaxWidth(), enabled = locked.isNotEmpty()) {
            Text(tr("Buka shrine non-quest (${locked.size})", "Unlock non-quest shrines (${locked.size})"))
        }
        Text(tr("Tanpa DLC, Shrine Quest, dan Great Plateau. Status selesai tidak diubah.",
            "Skips DLC, Shrine Quest, and Great Plateau shrines. Cleared status is unchanged."),
            style = MaterialTheme.typography.bodySmall)
        if (opened.isNotEmpty()) TextButton({
            opened.forEach { e.setU32(it.hash, 0) }
            opened = emptyList()
        }) { Text(tr("Batalkan buka ${opened.size} shrine", "Undo unlocking ${opened.size} shrines")) }
        val dark = TOWER_FLAGS.filter { e.has(it.hash) && e.u32(it.hash) == 0L }
        Button({
            e.mark(dark)
            towers = dark
        }, Modifier.fillMaxWidth(), enabled = dark.isNotEmpty()) {
            Text(tr("Buka semua menara dan peta", "Unlock all towers and map"))
        }
        if (towers.isNotEmpty()) TextButton({
            towers.forEach { e.setU32(it.hash, 0) }
            towers = emptyList()
        }) { Text(tr("Batalkan buka menara", "Undo unlocking towers")) }
        val cleared = game.shrines.count { status(e, it) == 2 }
        val total = game.shrines.count { status(e, it) >= 0 }
        Text(tr("$cleared/$total selesai", "$cleared/$total cleared"))
        // "Belum selesai" mencakup yang belum ditemukan
        val shown = game.shrines.filter {
            val st = status(e, it)
            it.name.contains(search.trim(), true) &&
                (filter == -1 || (filter == 1 && (st == 0 || st == 1)) || st == filter)
        }.groupBy { it.region }.toSortedMap()
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            shown.forEach { (region, list) ->
                val expanded = region in open || search.isNotBlank()
                item(key = region) {
                    val all = game.shrines.filter { it.region == region }
                    val n = all.count { status(e, it) == 2 }
                    GlassCard(Modifier.fillMaxWidth().clickable {
                        open = if (region in open) open - region else open + region
                    }) {
                        opened.size // baca state agar kartu diperbarui
                        Text("${if (expanded) "▾" else "▸"} $region · $n/${all.count { status(e, it) >= 0 }}",
                            style = MaterialTheme.typography.titleMedium)
                        val closed = all.filter { bulkShrine(it.name, it.dlc) && status(e, it) == 0 }
                        TextButton({
                            val places = closed.map { Place(it.found, it.position) }
                            e.mark(places)
                            opened = opened + places
                        }, enabled = closed.isNotEmpty()) {
                            Text(tr("Buka wilayah ini (${closed.size})", "Unlock this region (${closed.size})"))
                        }
                    }
                }
                if (expanded) items(list, key = { it.name }) { s ->
                    GlassCard(Modifier.fillMaxWidth().padding(start = 12.dp).clickable {
                        if (undo == null) undo = FloatArray(3) { e.float(POSITION, it) }
                        s.position.forEachIndexed { i, v -> e.setFloat(POSITION, v, i) }
                        chosen = s.name
                    }) {
                        opened.size // baca state agar kartu diperbarui
                        Text(s.name + if (s.dlc) " · DLC" else "")
                        Text(when (status(e, s)) {
                            2 -> tr("✓ Selesai", "✓ Cleared")
                            1 -> tr("Ditemukan, belum selesai", "Found, not cleared")
                            0 -> tr("Belum ditemukan", "Not found")
                            else -> tr("Tidak ada di save ini", "Not in this save")
                        }, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
