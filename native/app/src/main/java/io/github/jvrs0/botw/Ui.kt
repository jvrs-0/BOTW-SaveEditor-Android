package io.github.jvrs0.botw

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlin.math.roundToInt
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SECTIONS = listOf("Statistik" to "Stats", "Inventaris" to "Inventory", "Dunia" to "World", "Lanjutan" to "Advanced")
private val CATEGORIES = listOf(
    Triple("weapons", "Senjata", "Weapons"), Triple("bows", "Busur", "Bows"), Triple("shields", "Perisai", "Shields"),
    Triple("clothes", "Pakaian", "Armor"), Triple("materials", "Bahan", "Materials"), Triple("food", "Makanan", "Food"),
    Triple("other", "Lainnya", "Other"))
private val MASTER = Regex("Weapon_Sword_07\\d")
private val full = Modifier.fillMaxWidth()

@Composable
fun Screen(app: MainActivity) {
    var section by remember { mutableIntStateOf(0) }
    var category by remember { mutableStateOf("weapons") }
    var horses by remember { mutableStateOf(false) }
    var shrines by remember { mutableStateOf(false) }
    var unlock by remember { mutableStateOf(false) }
    var quest by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let { u -> app.open(u) } }
    val saver = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { it?.let { u -> app.save(u) } }
    val file = app.loaded
    var manage by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var guide by remember { mutableStateOf(false) }
    fun open() = opener.launch(arrayOf("*/*"))

    Column(Modifier.fillMaxSize().glassBackground().safeDrawingPadding()) {
        Row(full.padding(horizontal = 16.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BOTW", style = MaterialTheme.typography.titleLarge)
                val info = file?.let { "${it.info.console} · ${it.info.version}" + if (it.info.modded) " (mod)" else "" }
                Text(listOfNotNull(info ?: tr("Editor save · Wii U / Switch", "Save editor · Wii U / Switch"), app.message.ifEmpty { null }).joinToString(" · "),
                    color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            GlassButton(Glyph.OPEN, tr("Buka", "Open"), enabled = !app.busy) { open() }
            if (file != null) GlassButton(Glyph.SAVE, tr("Simpan", "Save"), primary = true, enabled = !app.busy) { saving = true }
            GlassButton(Glyph.SETTINGS, tr("Pengaturan", "Settings")) { settings = true }
            if (file == null) GlassButton(Glyph.INFO, tr("Panduan", "Guide")) { guide = true }
        }
        if (app.busy) LinearProgressIndicator(full)
        if (file == null) {
            Home(Modifier.weight(1f), !app.busy) { open() }
        } else {
            Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (section == 1) ChipRow {
                    CATEGORIES.forEach { (key, id, en) -> GlassChip(tr(id, en), category == key) { category = key } }
                }
                if (section == 2) ChipRow {
                    GlassChip(tr("Peta", "Map"), !horses && !shrines && !unlock && !quest) { horses = false; shrines = false; unlock = false; quest = false }
                    GlassChip(tr("Kuda", "Horses"), horses) { horses = true; shrines = false; unlock = false; quest = false }
                    GlassChip("Shrine", shrines) { shrines = true; horses = false; unlock = false; quest = false }
                    GlassChip(tr("Buka", "Unlock"), unlock) { unlock = true; horses = false; shrines = false; quest = false }
                    GlassChip("Quest", quest) { quest = true; horses = false; shrines = false; unlock = false }
                }
                // key: isi dan posisi scroll dibuat ulang saat file atau halaman berganti
                key(file, section, category, listOf(horses, shrines, unlock, quest)) {
                    when (section) {
                        0 -> Stats(app.game, file.editor)
                        1 -> Items(app, file.editor, category)
                        2 -> if (quest) Quests(app.game, file.editor) else if (unlock) Unlock(app.game, file.editor) else if (shrines) Shrines(app.game, file.editor) else if (horses) Horses(app.game, file.editor) else World(app.game, file.editor)
                        else -> Master(app.game, file.editor)
                    }
                }
            }
        }
        // menu bawah selalu tampil; baru bisa dipakai setelah ada file
        Row(full.glass(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))) {
            SECTIONS.forEachIndexed { i, (id, en) ->
                val on = section == i
                val color = if (on) Cyan else Muted
                Column(Modifier.weight(1f).clickable(enabled = file != null) { section = i }.padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(36.dp, 4.dp).background(if (on) Cyan else Color.Transparent, RoundedCornerShape(2.dp)))
                    GlyphIcon(listOf(Glyph.STATS, Glyph.BAG, Glyph.GLOBE, Glyph.GEAR)[i], color)
                    Text(tr(id, en), color = color, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }

    if (guide) Guide { guide = false }
    app.pending?.let { p ->
        AlertDialog(
            onDismissRequest = { app.pending = null },
            title = { Text(tr("Pilih slot save", "Pick a save slot")) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(p.slots) { slot -> SlotRow(p, slot) { app.select(p, slot) } }
                }
            },
            confirmButton = { TextButton({ app.pending = null }) { Text(tr("Batal", "Cancel")) } }
        )
    }
    if (settings) Settings(app, onRestore = { settings = false; manage = true }) { settings = false }
    if (manage) BackupManager(app) { manage = false }
    if (saving) app.loaded?.let { f ->
        SaveDialog(app, f, onDismiss = { saving = false },
            onSaveAs = { saving = false; saver.launch(if (f.files == null) "game_data.sav" else "save-edit.zip") },
            onOverwrite = { saving = false; app.save(f.uri) })
    }
}

/** Satu slot di dalam ZIP: gambar caption.jpg, nama folder, dan tanggal file. */
@Composable
private fun SlotRow(p: Pending, slot: String, pick: () -> Unit) {
    val image = remember(p, slot) {
        Zip.caption(p.files, slot)?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
    }
    Row(full.clickable(onClick = pick), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (image != null) Image(image, null, Modifier.width(128.dp).aspectRatio(16f / 9f), contentScale = ContentScale.Crop)
        Column {
            Text(slot.substringBeforeLast('/', "").ifEmpty { slot })
            p.times[slot]?.let {
                Text(SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(Date(it)),
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

fun time(backup: File) = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US)
    .format(Date(backup.name.substringBefore('-').toLong()))

/** Kolom angka; hanya menulis ke save kalau isinya valid. */
@Composable
private fun Field(label: String, initial: String, decimal: Boolean = false, modifier: Modifier = full,
                  color: Color = Color.Unspecified, big: Boolean = false, apply: (String) -> Boolean) {
    var text by remember { mutableStateOf(initial) }
    var bad by remember { mutableStateOf(false) }
    val ink = when {
        bad -> MaterialTheme.colorScheme.error
        color != Color.Unspecified -> color
        else -> MaterialTheme.colorScheme.onSurface
    }
    val style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.bodyLarge
    BasicTextField(text, { text = it; bad = !apply(it) }, modifier, singleLine = true,
        textStyle = style.copy(color = ink), cursorBrush = SolidColor(Cyan),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Text else KeyboardType.Number),
        decorationBox = { inner ->
            Column(Modifier.glass(RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 10.dp)) {
                Text(label, color = if (bad) ink else Muted, style = MaterialTheme.typography.bodySmall)
                inner()
            }
        })
}

@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    Row(full.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp), content = content)
}

private fun whole(text: String, range: LongRange, write: (Long) -> Unit): Boolean {
    val v = text.toLongOrNull()?.takeIf { it in range } ?: return false
    write(v)
    return true
}

private fun real(text: String, range: ClosedFloatingPointRange<Float>, write: (Float) -> Unit): Boolean {
    val v = text.toFloatOrNull()?.takeIf { it in range } ?: return false
    write(v)
    return true
}

@Composable
private fun Stats(game: GameData, e: Editor) {
    var version by remember { mutableIntStateOf(0) }
    var undo by remember { mutableStateOf<ByteArray?>(null) }
    var teleport by remember { mutableStateOf(false) }

    fun preset(change: () -> Unit) {
        undo = e.snapshot()
        change()
        version++
    }
    fun eachItem(change: (Int, String, String) -> Unit) =
        e.items().forEachIndexed { i, id -> change(i, id, game.item(id).category) }
    fun arrow(id: String) = id.endsWith("Arrow") || id.endsWith("Arrow_A")

    val presets = listOf<Pair<String, () -> Unit>>(
        tr("Rupee & mon maksimal", "Max rupees & mons") to {
            listOf(RUPEES, MONS).filter { e.has(it) }.forEach { e.setU32(it, 999999) }
        },
        tr("Hati & stamina penuh", "Max hearts & stamina") to {
            if (e.has(HEARTS)) e.setU32(HEARTS, 120)
            if (e.has(STAMINA)) e.setFloat(STAMINA, 3000f)
        },
        tr("Senjata, busur, perisai awet", "Max durability") to {
            eachItem { i, id, c -> if (c in MODIFIERS && !arrow(id) && !MASTER.matches(id)) e.setQuantity(i, 6553500) }
        },
        tr("Bahan & panah 999", "Materials & arrows 999") to {
            eachItem { i, id, c -> if (c == "materials" || arrow(id)) e.setQuantity(i, 999) }
        }
    )

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            ChipRow {
                undo?.let { old -> GlassChip(tr("Batalkan preset", "Undo preset"), true) { e.restore(old); undo = null; version++ } }
                presets.forEach { (label, change) -> GlassChip(label, tint = Gold) { preset(change) } }
            }
        }
        item(key = version) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (e.has(RUPEES)) Field("Rupee", e.u32(RUPEES).toString(), modifier = Modifier.weight(1f), color = Gold, big = true) { s -> whole(s, 0L..999999L) { e.setU32(RUPEES, it) } }
                    if (e.has(MONS)) Field("Mon", e.u32(MONS).toString(), modifier = Modifier.weight(1f), big = true) { s -> whole(s, 0L..999999L) { e.setU32(MONS, it) } }
                }
                if (e.has(HEARTS)) Hearts(e)
                if (e.has(STAMINA)) Stamina(e)
                if (e.has(POSITION)) GlassCard(full) {
                    Row(full, Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(tr("Koordinat Link", "Link's coordinates"), color = Muted)
                        GlassChip("Teleport", tint = Gold) { teleport = true }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("X", "Y", "Z").forEachIndexed { i, axis ->
                            Field(axis, e.float(POSITION, i).toString(), true, Modifier.weight(1f)) { s -> real(s, -20000f..20000f) { e.setFloat(POSITION, it, i) } }
                        }
                    }
                }
            }
        }
    }

    if (teleport) Teleport(game, onClose = { teleport = false }) { position ->
        preset { position.forEachIndexed { i, v -> e.setFloat(POSITION, v, i) } }
        teleport = false
    }
}

@Composable
private fun Hearts(e: Editor) {
    var quarters by remember { mutableLongStateOf(e.u32(HEARTS)) }
    fun change(by: Long) {
        quarters = (quarters + by).coerceIn(4L, 120L)
        e.setU32(HEARTS, quarters)
    }
    fun hearts(q: Long) = if (q % 4 == 0L) "${q / 4}" else "${q / 4f}"
    Row(full.glass().padding(14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(tr("Hati", "Hearts"), color = Muted)
            Text("${hearts(quarters)} " + tr("dari 30", "of 30"), style = MaterialTheme.typography.headlineSmall)
        }
        GlassButton(Glyph.MINUS, tr("Kurangi hati", "Remove a heart")) { change(-4) }
        GlassButton(Glyph.PLUS, tr("Tambah hati", "Add a heart")) { change(4) }
    }
}

@Composable
private fun Stamina(e: Editor) {
    var value by remember { mutableFloatStateOf(e.float(STAMINA)) }
    GlassCard(full) {
        Text("Stamina · ${"%.1f".format(value / 1000f)} " + tr("roda", "wheels"), color = Muted)
        // langkah 200 = seperlima roda
        Slider(value.coerceIn(1000f, 3000f), { value = (it / 200f).roundToInt() * 200f; e.setFloat(STAMINA, value) },
            valueRange = 1000f..3000f,
            colors = SliderDefaults.colors(thumbColor = Green, activeTrackColor = Green))
    }
}

@Composable
private fun World(game: GameData, e: Editor) {
    var undo by remember { mutableStateOf<ByteArray?>(null) }
    var result by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("100") }
    var pins by remember { mutableIntStateOf(e.pinCount()) }
    var revision by remember { mutableIntStateOf(0) }

    fun run(action: () -> String) {
        val before = e.snapshot()
        result = action()
        pins = e.pinCount()
        undo = before
        revision++
    }
    // jenis, nama Indonesia, nama Inggris, ikon pin (sama dengan app lama)
    val kinds = listOf(
        listOf("koroks", "Korok", "Koroks", "34"),
        listOf("locations", "Lokasi", "Locations", "31"),
        listOf("hinox", "Hinox", "Hinox", "33"),
        listOf("talus", "Talus", "Talus", "29"),
        listOf("molduga", "Molduga", "Molduga", "32")
    )

    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Progress(game, e, kinds.map { it[0] to tr(it[1], it[2]) }, revision)
        }
        item {
            GlassCard(full) {
                Text(tr("Pin di peta", "Map pins") + ": $pins/100")
                if (result.isNotEmpty()) Text(result)
                undo?.let { old ->
                    TextButton({ e.restore(old); pins = e.pinCount(); undo = null; result = ""; revision++ }) { Text(tr("Batalkan", "Undo")) }
                }
                OutlinedTextField(limit, { limit = it }, full, singleLine = true,
                    label = { Text(tr("Maks pin sekali pasang", "Max pins to add")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                kinds.forEach { (kind, id, en, icon) ->
                    val name = tr(id, en)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassOutlinedButton({
                            run {
                                val n = e.addPins(game.places(kind), icon.toInt(), limit.toIntOrNull()?.coerceIn(0, 100) ?: 0)
                                "$n " + tr("pin ditambahkan", "pins added") + " ($name)"
                            }
                        }) { Text("Pin $name") }
                        TextButton({
                            run {
                                val places = game.places(kind)
                                val n = if (kind == "koroks") e.unlockKoroks(places) else e.mark(places)
                                "$n $name " + tr("ditandai selesai", "marked done")
                            }
                        }) { Text(tr("Selesaikan semua", "Complete all")) }
                    }
                }
                GlassOutlinedButton({ run { e.clearPins(); tr("Semua pin dihapus", "All pins cleared") } }, full) {
                    Text(tr("Hapus semua pin", "Clear all pins"))
                }
            }
        }
    }
}

@Composable
private fun Master(game: GameData, e: Editor) {
    val original = remember { e.snapshot() }
    var version by remember { mutableIntStateOf(0) }
    var changed by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    // hanya hash yang memang ada di save ini; larik dipecah per elemen
    val all by produceState<List<MasterRow>?>(null) {
        value = withContext(Dispatchers.Default) {
            game.master.flatMap { key ->
                val count = e.size(key.hash) / key.records
                List(if (key.isArray) count else minOf(count, 1)) { MasterRow(key, it) }
            }
        }
    }
    val found by produceState<List<MasterRow>?>(null, all, search) {
        value = all?.let { list ->
            withContext(Dispatchers.Default) { list.filter { it.label.contains(search.trim(), true) } }
        }
    }

    Column {
        Text(tr("Salah ubah bisa merusak progres. Pakai save cadangan.", "Wrong edits can break progress. Use a backup save."),
            style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(search, { search = it }, full, label = { Text(tr("Cari nama hash", "Search hash name")) }, singleLine = true)
        if (changed) TextButton({ e.restore(original); changed = false; version++ }) {
            Text(tr("Batalkan semua ubahan master", "Undo all master changes"))
        }
        val list = found
        if (list == null) LinearProgressIndicator(full)
        else {
            Text("${list.size} " + tr("data", "entries"), style = MaterialTheme.typography.bodySmall)
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { "$version-${it.key.hash}-${it.index}" }, contentType = { it.key.base }) { row ->
                    GlassCard(full) {
                        Text(row.label)
                        MasterValue(e, row) { changed = true }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterValue(e: Editor, row: MasterRow, onChange: () -> Unit) {
    val key = row.key
    // posisi rekaman pertama elemen ini
    val at = row.index * key.records
    when (key.base) {
        BOOL -> {
            var on by remember { mutableStateOf(e.u32(key.hash, at) != 0L) }
            Switch(on, { on = it; e.setU32(key.hash, if (it) 1 else 0, at); onChange() })
        }
        S32 -> Field(tr("Angka", "Number"), e.u32(key.hash, at).toInt().toString(), true) { s ->
            val v = s.toIntOrNull()
            if (v != null) { e.setU32(key.hash, v.toLong(), at); onChange() }
            v != null
        }
        F32, VEC2, VEC3, VEC4 -> repeat(key.records) { axis ->
            val label = if (key.base == F32) tr("Desimal", "Decimal") else listOf("X", "Y", "Z", "W")[axis]
            Field(label, e.float(key.hash, at + axis).toString(), true) { s ->
                val v = s.toFloatOrNull()?.takeIf { it.isFinite() }
                if (v != null) { e.setFloat(key.hash, v, at + axis); onChange() }
                v != null
            }
        }
        STR32, STR64, STR256 -> {
            val length = key.records * 4
            var text by remember { mutableStateOf(e.text(key.hash, row.index, length)) }
            OutlinedTextField(text, { text = it; e.setText(key.hash, row.index, it, length); onChange() }, full,
                label = { Text(tr("Teks", "Text")) })
        }
    }
}

@Composable
private fun Horses(game: GameData, e: Editor) {
    val types = remember { game.horse("types") }
    val saddles = remember { game.horse("saddles") }
    val reins = remember { game.horse("reins") }
    val slots = remember {
        if (listOf(HORSE_NAMES, HORSE_TYPES, HORSE_SADDLES, HORSE_REINS, HORSE_MANES).all { e.has(it) })
            (0 until 6).filter { e.text(HORSE_TYPES, it).isNotEmpty() } else emptyList()
    }
    if (slots.isEmpty()) Text(tr("Belum ada kuda", "No horses"))
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(slots) { i ->
            GlassCard(full) {
                    Text(tr("Kuda", "Horse") + " ${i + 1}")
                    // slot ke-6 hanya punya jenis
                    if (i < 5) {
                        var name by remember { mutableStateOf(e.text(HORSE_NAMES, i)) }
                        OutlinedTextField(name, { name = it; e.setText(HORSE_NAMES, i, it) }, full,
                            label = { Text(tr("Nama", "Name")) }, singleLine = true)
                    }
                    TextChoice(types, e.text(HORSE_TYPES, i)) {
                        e.setText(HORSE_TYPES, i, it)
                        e.setText(HORSE_MANES, i, if (it == "GameRomHorse00L") "Horse_Link_Mane_00L" else "Horse_Link_Mane")
                    }
                    if (i < 5) {
                        TextChoice(saddles, e.text(HORSE_SADDLES, i)) { e.setText(HORSE_SADDLES, i, it) }
                        TextChoice(reins, e.text(HORSE_REINS, i)) { e.setText(HORSE_REINS, i, it) }
                    }
            }
        }
    }
}

@Composable
private fun TextChoice(options: List<Pair<String, String>>, initial: String, pick: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) { Text(options.firstOrNull { it.first == value }?.second ?: value) }
        DropdownMenu(open, { open = false }) {
            options.forEach { DropdownMenuItem({ Text(it.second) }, { open = false; value = it.first; pick(it.first) }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Items(app: MainActivity, e: Editor, category: String) {
    val game = app.game
    var favorites by remember { mutableStateOf(false) }
    var version by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Int?>(null) }
    var search by remember { mutableStateOf("") }
    var undo by remember { mutableStateOf<ByteArray?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var deleting by remember { mutableStateOf<Int?>(null) }
    var filter by remember { mutableStateOf("") }
    // naik setiap ada ubahan di panel, supaya kotak di grid ikut diperbarui
    var tick by remember { mutableIntStateOf(0) }
    val all = remember(version) { e.items() }
    // indeks item di save; urutannya dalam kategori menentukan indeks modifier
    val shown = remember(all) { all.indices.filter { game.item(all[it]).category == category } }
    // posisi tiap item di daftar modifier
    val modded = remember(shown) {
        shown.filter { category != "bows" || all[it].startsWith("Weapon_") }
            .withIndex().associate { (n, i) -> i to n }
    }

    fun add(id: String) {
        val arrow = id.endsWith("Arrow") || id.endsWith("Arrow_A")
        val start = when {
            category == "clothes" -> 0L
            category in MODIFIERS && !arrow -> 1000L
            else -> 1L
        }
        if (!e.addItem(id, start)) return
        // bersihkan modifier lama di posisi item baru
        val n = e.items().indices.filter {
            val other = e.items()[it]
            game.item(other).category == category && (category != "bows" || other.startsWith("Weapon_"))
        }.indexOf(e.items().lastIndex)
        MODIFIERS[category]?.let { (flags, values) ->
            if (n >= 0 && e.has(flags) && e.has(values)) { e.setU32(flags, 0, n); e.setU32(values, 0, n) }
        }
    }

    fun fill() {
        if (category == "clothes") {
            val owned = shown.map { game.item(all[it]).name.substringBefore(" ★") }.toMutableSet()
            game.items.values.filter { it.category == "clothes" }.forEach {
                if ('★' !in it.name && '?' !in it.name && "Divine Helm" !in it.name && owned.add(it.name)) add(it.id)
            }
        } else shown.filterNot { MASTER.matches(all[it]) }.forEach {
            val arrow = all[it].endsWith("Arrow") || all[it].endsWith("Arrow_A")
            e.setQuantity(it, if (category in MODIFIERS && !arrow) 6553500L else 999L)
        }
    }

    val visible = shown.filter { game.item(all[it]).name.contains(filter.trim(), true) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(filter, { filter = it }, full, singleLine = true, shape = RoundedCornerShape(16.dp),
            placeholder = { Text(tr("Cari di inventaris", "Search inventory")) })
        ChipRow {
            if (category != "other") GlassChip(if (category == "clothes") tr("Semua pakaian", "All armor") else tr("Isi maksimal", "Max all"), tint = Gold) {
                undo = e.snapshot(); fill(); version++
            }
            if (category in SET_CATEGORIES) GlassChip(tr("Set favorit", "Favorite sets")) { favorites = true }
            undo?.let { old -> GlassChip(tr("Batalkan", "Undo"), true) { e.restore(old); undo = null; selected = null; version++ } }
        }
        LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { "$version-$it-${all[it]}" }, contentType = { category }) { i ->
                val item = game.item(all[i])
                // dibaca supaya kotak ini digambar ulang
                val quantity = tick.let { e.quantity(i) }
                Column(Modifier.height(128.dp).glass(RoundedCornerShape(16.dp)).clickable { selected = i }.padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    ItemIcon(game, item, if (category == "clothes") quantity.toInt() else 0)
                    Text(item.name, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (category != "clothes") Text("$quantity", color = Gold, style = MaterialTheme.typography.labelMedium)
                }
            }
            item {
                Box(Modifier.height(128.dp).glass(RoundedCornerShape(16.dp), Cyan).clickable { undo = e.snapshot(); search = ""; editing = -1 },
                    Alignment.Center) { Text(tr("+ Tambah", "+ Add"), color = Cyan) }
            }
        }
    }

    if (favorites) SetsDialog(app, e, category, onClose = { favorites = false }) { entries ->
        undo = e.snapshot()
        e.applySet(category, entries) { game.item(it).category }
        selected = null
        version++
        favorites = false
    }

    deleting?.takeIf { it in shown }?.let { i ->
        val id = all[i]
        val risky = category == "other" || MASTER.matches(id)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(tr("Hapus barang?", "Delete item?")) },
            text = {
                Text(game.item(id).name + if (risky) "\n\n" + tr(
                    "Ini barang penting. Menghapusnya bisa merusak progres atau quest.",
                    "This is a key item. Deleting it can break progress or quests.") else "")
            },
            confirmButton = {
                TextButton({
                    undo = e.snapshot()
                    val rank = if (category in MODIFIERS) modded[i] ?: -1 else shown.indexOf(i)
                    e.removeItem(i, category, rank)
                    deleting = null; selected = null; version++
                }) { Text(tr("Hapus", "Delete")) }
            },
            dismissButton = { TextButton({ deleting = null }) { Text(tr("Batal", "Cancel")) } }
        )
    }

    selected?.takeIf { it in shown }?.let { i ->
        val item = game.item(all[i])
        ModalBottomSheet({ selected = null }) {
            key(version, i) {
                var color by remember { mutableLongStateOf(if (category == "clothes") e.quantity(i) else 0L) }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ItemIcon(game, item, color.toInt())
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium)
                            Text("Slot #$i", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    GlassChip(tr("Ganti barang", "Change item")) { search = ""; editing = i }
                    GlassChip(tr("Hapus barang", "Delete item"), tint = Gold) { deleting = i }
                    if (category == "clothes") {
                        Text(tr("Warna", "Color"), color = Muted)
                        Choice(game.dyes, color) { color = it; e.setQuantity(i, it); tick++ }
                    } else {
                        val arrow = all[i].endsWith("Arrow") || all[i].endsWith("Arrow_A")
                        val max = when {
                            arrow || category == "materials" || category == "food" -> 999L
                            category in MODIFIERS -> 6553500L
                            all[i] == "Obj_DungeonClearSeal" -> 120L
                            all[i] == "Obj_KorokNuts" -> 900L
                            else -> 0xffffffffL
                        }
                        Field(if (category in MODIFIERS && !arrow) tr("Daya tahan (x100)", "Durability (x100)") else tr("Jumlah", "Quantity"), e.quantity(i).toString()) { s ->
                            whole(s, 0L..max) { e.setQuantity(i, it); tick++ }
                        }
                    }
                    val hashes = MODIFIERS[category]
                    val n = modded[i] ?: -1
                    if (hashes != null && n >= 0 && e.has(hashes.first) && e.has(hashes.second)) {
                        var flag by remember { mutableLongStateOf(e.u32(hashes.first, n)) }
                        Text("Modifier", color = Muted)
                        Choice(game.modifiers, flag) { flag = it; e.setU32(hashes.first, it, n) }
                        Field(tr("Nilai modifier", "Modifier value"), e.u32(hashes.second, n).toString()) { s ->
                            whole(s, 0L..0xffffffffL) { e.setU32(hashes.second, it, n) }
                        }
                    }
                }
            }
        }
    }

    editing?.let { index ->
        val found = game.items.values.filter { it.category == category && it.name.contains(search, true) }.sortedBy { it.name }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { OutlinedTextField(search, { search = it }, label = { Text(tr("Cari barang", "Search items")) }, singleLine = true) },
            text = {
                LazyColumn {
                    items(found, key = { it.id }) {
                        Row(full.clickable { if (index < 0) add(it.id) else e.setItemName(index, it.id); version++; editing = null }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            ItemIcon(game, it, 0)
                            Text(it.name, Modifier.padding(start = 8.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton({ editing = null }) { Text(tr("Tutup", "Close")) } }
        )
    }
}

@Composable
private fun Choice(options: List<Pair<Long, String>>, value: Long, pick: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) { Text(options.firstOrNull { it.first == value }?.second ?: "0x%08x".format(value)) }
        DropdownMenu(open, { open = false }) {
            options.forEach { DropdownMenuItem({ Text(it.second) }, { open = false; pick(it.first) }) }
        }
    }
}

@Composable
private fun ItemIcon(game: GameData, item: Item, dye: Int) {
    val sheet by produceState(game.cached(item.sheet), item.sheet) {
        value = game.cached(item.sheet)
            ?: if (item.icon < 0) null else withContext(Dispatchers.IO) { game.sheet(item.sheet) }
    }
    Canvas(Modifier.size(48.dp)) {
        if (item.icon < 0) return@Canvas
        val image = sheet ?: return@Canvas
        // hanya ikon sampai batas ini yang punya 15 varian warna
        val last = mapOf("Armor_Head" to 272, "Armor_Upper" to 240, "Armor_Lower" to 256)[item.sheet] ?: -1
        val n = item.icon + if (item.icon <= last && dye in 1..15) dye else 0
        drawImage(image, srcOffset = IntOffset(n % 16 * 64, n / 16 * 64), srcSize = IntSize(64, 64),
            dstSize = IntSize(size.width.toInt(), size.height.toInt()))
    }
}
