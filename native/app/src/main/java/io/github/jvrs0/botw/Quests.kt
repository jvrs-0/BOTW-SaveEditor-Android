package io.github.jvrs0.botw

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.zip.CRC32

class Quest(val category: String, val title: String, finished: String, activated: String, val dlc: Boolean) {
    // hash flag = CRC32 dari namanya
    val finished = hash(finished)
    val activated = hash(activated)

    private fun hash(name: String) = CRC32().apply { update(name.toByteArray()) }.value.toInt()
}

/** Hubungan satu quest: main quest induk, quest sebelumnya, atau syarat lain. Kosong = tidak ada. */
private class Link(val main: String, val parent: String, val condition: String)

/** Baris daftar: satu quest, atau tombol buka/tutup kelompok di bawah main quest. */
private sealed class Line {
    class Item(val quest: Quest, val depth: Int, val note: String = "") : Line()
    class Group(val key: String, val label: String, val open: Boolean) : Line()
}

/** 0 belum mulai, 1 aktif, 2 selesai, -1 tidak ada di save. */
private fun status(e: Editor, q: Quest) = when {
    !e.has(q.finished) -> -1
    e.u32(q.finished) != 0L -> 2
    e.has(q.activated) && e.u32(q.activated) != 0L -> 1
    else -> 0
}

/** Urutkan supaya quest lanjutan berada tepat di bawah quest sebelumnya, menjorok satu tingkat. */
private fun chain(list: List<Quest>, links: Map<String, Link>): List<Pair<Quest, Int>> {
    val titles = list.map { it.title }.toSet()
    val children = list.groupBy { links[it.title]?.parent?.takeIf { p -> p in titles } ?: "" }
    fun walk(parent: String, depth: Int): List<Pair<Quest, Int>> =
        children[parent].orEmpty().flatMap { listOf(it to depth) + walk(it.title, depth + 1) }
    return walk("", 0)
}

/** Syarat yang ditulis di bawah judul. */
private fun requirement(link: Link?) = when {
    link == null -> ""
    link.parent.isNotEmpty() -> tr("Setelah ${link.parent}", "After ${link.parent}")
    link.main.isNotEmpty() -> tr("Butuh ${link.main}", "Requires ${link.main}")
    link.condition == "DLC1" -> tr("Butuh DLC 1", "Requires DLC 1")
    link.condition == "DLC2" -> tr("Butuh DLC 2", "Requires DLC 2")
    link.condition.isNotEmpty() -> tr("Syarat: ${link.condition}", "Requires: ${link.condition}")
    else -> ""
}

/** Daftar quest dan statusnya. Hanya membaca save. */
@Composable
fun Quests(game: GameData, e: Editor) {
    var category by remember { mutableStateOf("main") }
    var filter by remember { mutableStateOf(-1) } // -1 semua
    var search by remember { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf(emptySet<String>()) }
    val context = LocalContext.current
    val links = remember {
        context.assets.open("quest_links.txt").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() }.map { it.split(';') }
                .associate { it[0] to Link(it[1], it[2], it[3]) }
        }
    }
    val filters = listOf(-1 to tr("Semua", "All"), 0 to tr("Belum mulai", "Not started"),
        1 to tr("Aktif", "Active"), 2 to tr("Selesai", "Completed"))
    val query = search.trim()
    fun matches(q: Quest) = filter == -1 || status(e, q) == filter

    // main: semua main quest. Shrine dan side: yang tidak menempel ke main quest
    val group = game.quests.filter { it.category == category && links[it.title]?.main.isNullOrEmpty() }
    val lines = mutableListOf<Line>()
    if (query.isNotEmpty()) {
        // pencarian mencakup semua quest, termasuk yang ada di kelompok tertutup
        game.quests.filter { it.title.contains(query, true) && matches(it) }
            .forEach { lines += Line.Item(it, 0, requirement(links[it.title])) }
    } else if (category == "main") {
        group.forEach { main ->
            val related = game.quests.filter { links[it.title]?.main == main.title }
            if (!matches(main) && related.none(::matches)) return@forEach
            lines += Line.Item(main, 0)
            listOf("side" to "side quest", "shrine" to "shrine quest").forEach { (kind, name) ->
                val all = related.filter { it.category == kind }
                val shown = chain(all, links).filter { matches(it.first) }
                if (shown.isNotEmpty()) {
                    val key = "${main.title}|$kind"
                    // saat difilter, kelompok langsung terbuka supaya hasilnya kelihatan
                    val open = filter != -1 || key in opened
                    val done = all.count { status(e, it) == 2 }
                    lines += Line.Group(key, "${all.size} $name · $done/${all.size}", open)
                    if (open) shown.forEach { (q, depth) -> lines += Line.Item(q, depth + 1) }
                }
            }
        }
    } else {
        chain(group, links).filter { matches(it.first) }.forEach { (q, depth) ->
            lines += Line.Item(q, depth, requirement(links[q.title]))
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("main" to "Main", "shrine" to "Shrine", "side" to "Side").forEach { (key, label) ->
                Box(Modifier.weight(1f), propagateMinConstraints = true) {
                    GlassChip(label, category == key) { category = key }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(search, { search = it }, Modifier.weight(1f), singleLine = true,
                label = { Text(tr("Cari quest", "Search quests")) })
            Box {
                val current = filters.first { it.first == filter }.second
                GlassChip((if (filter == -1) "Filter" else current) + " ▾", filter != -1) { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    filters.forEach { (value, label) ->
                        DropdownMenuItem({ Text(label) }, { filter = value; menu = false })
                    }
                }
            }
        }
        val summary = if (query.isNotEmpty()) tr("${lines.size} hasil", "${lines.size} results") else {
            val done = group.count { status(e, it) == 2 }
            val total = group.count { status(e, it) >= 0 }
            tr("$done/$total selesai", "$done/$total completed")
        }
        Text(summary, style = MaterialTheme.typography.bodySmall)
        key(category, filter, query) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(lines) { line ->
                    when (line) {
                        is Line.Group -> GlassCard(Modifier.fillMaxWidth().padding(start = 16.dp)
                            .clickable(enabled = filter == -1) {
                                opened = if (line.key in opened) opened - line.key else opened + line.key
                            }) {
                            Text(line.label + if (line.open) "  ▾" else "  ▸", color = Cyan,
                                style = MaterialTheme.typography.labelLarge)
                        }
                        is Line.Item -> QuestCard(e, line)
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestCard(e: Editor, line: Line.Item) {
    val q = line.quest
    val (label, color) = when (status(e, q)) {
        2 -> "✓" to Green
        1 -> tr("Aktif", "Active") to Gold
        0 -> tr("Belum mulai", "Not started") to Color.White
        else -> tr("Tidak ada", "Missing") to Muted
    }
    GlassCard(Modifier.fillMaxWidth().padding(start = (line.depth * 16).dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(q.title + if (q.dlc) " · DLC" else "", Modifier.weight(1f),
                style = if (line.depth == 0) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
            Text(label, color = color, style = MaterialTheme.typography.labelMedium)
        }
        if (line.note.isNotEmpty()) Text(line.note, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}
