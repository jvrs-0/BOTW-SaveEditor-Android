package io.github.jvrs0.botw

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Menu Buka: shrine per wilayah menara, semua shrine non-quest, dan menara. */
@Composable
fun Unlock(game: GameData, e: Editor) {
    var done by remember { mutableStateOf(emptyList<Place>()) }
    // dibaca di sini supaya hitungan diperbarui setelah membuka atau membatalkan
    var revision by remember { mutableIntStateOf(0) }
    val full = Modifier.fillMaxWidth()
    fun unlock(places: List<Place>) {
        val todo = places.filter { e.has(it.hash) && e.u32(it.hash) == 0L }
        e.mark(todo)
        done = done + todo
        revision++
    }
    val regions = remember(revision) {
        game.shrines.groupBy { it.region }.toSortedMap().map { (region, list) ->
            region to list.filter { bulkShrine(it.name, it.dlc) && status(e, it) >= 0 }
                .map { shrineFlags(it.found) }
                .filter { flags -> flags.any { e.has(it.hash) && e.u32(it.hash) == 0L } }
        }.filter { (region, _) -> game.shrines.any { it.region == region && bulkShrine(it.name, it.dlc) } }
    }
    val dark = remember(revision) { TOWER_FLAGS.filter { e.has(it.hash) && e.u32(it.hash) == 0L } }
    val shrines = regions.flatMap { it.second }
    val dlc = remember(revision) {
        game.shrines.filter { it.dlc && status(e, it) >= 0 }.map { shrineFlags(it.found) }
            .filter { flags -> flags.any { e.has(it.hash) && e.u32(it.hash) == 0L } }
    }

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(tr("Tanpa DLC, Shrine Quest, dan Great Plateau. Status selesai tidak diubah. Simpan setelah membuka.",
                "Skips DLC, Shrine Quest, and Great Plateau. Cleared status is unchanged. Save after unlocking."),
                style = MaterialTheme.typography.bodySmall)
        }
        item {
            Button({ unlock(shrines.flatten()) }, full, enabled = shrines.isNotEmpty()) {
                Text(tr("Buka semua shrine (${shrines.size})", "Unlock all shrines (${shrines.size})"))
            }
        }
        item {
            Button({ unlock(dark) }, full, enabled = dark.isNotEmpty()) {
                Text(tr("Buka semua menara dan peta", "Unlock all towers and map"))
            }
        }
        item {
            Text(tr("Shrine DLC butuh DLC The Champions' Ballad terpasang. Shrine ini bagian dari quest DLC, jadi membukanya bisa mengganggu quest itu. Pakai salinan save.",
                "DLC shrines require The Champions' Ballad DLC. They belong to the DLC quest, so unlocking them may break it. Use a copy of your save."),
                style = MaterialTheme.typography.bodySmall)
        }
        item {
            GlassOutlinedButton({ unlock(dlc.flatten()) }, full, enabled = dlc.isNotEmpty()) {
                Text(tr("Buka shrine DLC (${dlc.size})", "Unlock DLC shrines (${dlc.size})"))
            }
        }
        if (done.isNotEmpty()) item {
            TextButton({
                done.forEach { e.setU32(it.hash, 0) }
                done = emptyList()
                revision++
            }) { Text(tr("Batalkan semua yang baru dibuka", "Undo everything just unlocked")) }
        }
        item { Text(tr("Per wilayah menara", "By tower region"), style = MaterialTheme.typography.titleMedium) }
        items(regions, key = { it.first }) { (region, closed) ->
            GlassCard(full) {
                Text(region, style = MaterialTheme.typography.titleMedium)
                TextButton({ unlock(closed.flatten()) }, enabled = closed.isNotEmpty()) {
                    Text(tr("Buka (${closed.size})", "Unlock (${closed.size})"))
                }
            }
        }
    }
}
