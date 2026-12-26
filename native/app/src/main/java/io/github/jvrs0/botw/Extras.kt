package io.github.jvrs0.botw

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Ringkasan perubahan sebelum menyimpan. */
@Composable
fun SaveDialog(app: MainActivity, file: Loaded, onDismiss: () -> Unit, onSaveAs: () -> Unit, onOverwrite: () -> Unit) {
    val en = english
    val list by produceState<List<Change>?>(null, file) {
        value = withContext(Dispatchers.Default) {
            val keys = app.game.master.associateBy { it.hash }
            changes(file.original, file.editor, file.info, en, { app.game.item(it).name }) { hash ->
                keys[hash]?.let { it.name to it.base }
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Simpan perubahan", "Save changes")) },
        text = {
            val found = list
            if (found == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (found.isEmpty()) Text(tr("Belum ada yang diubah.", "Nothing has been changed."))
            else LazyColumn(Modifier.heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { Text("${found.size} " + tr("perubahan", "changes"), color = Cyan) }
                items(found.take(200)) {
                    Column {
                        Text(it.label, color = Muted, style = MaterialTheme.typography.bodySmall)
                        Text(it.detail)
                    }
                }
                if (found.size > 200) item { Text("+${found.size - 200}") }
            }
        },
        confirmButton = {
            Row {
                TextButton(onOverwrite, enabled = list != null) { Text(tr("Timpa", "Overwrite"), color = Gold) }
                TextButton(onSaveAs, enabled = list != null) { Text(tr("Simpan sebagai", "Save as")) }
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(tr("Batal", "Cancel")) } }
    )
}

@Composable
fun Teleport(game: GameData, onClose: () -> Unit, pick: (FloatArray) -> Unit) {
    var search by remember { mutableStateOf("") }
    val all by produceState<List<Pair<String, FloatArray>>?>(null) {
        value = withContext(Dispatchers.Default) { game.teleports() }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Teleport") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Pakai saat Link berada di luar ruangan (bukan di dalam shrine).",
                    "Use when Link is outdoors (not inside a shrine)."), color = Muted, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(tr("Cari lokasi", "Search locations")) })
                val list = all?.filter { it.first.contains(search.trim(), true) }
                if (list == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                    items(list) { (name, position) ->
                        Text(name, Modifier.fillMaxWidth().clickable { pick(position) }.padding(vertical = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(tr("Tutup", "Close")) } }
    )
}

/** revision: naikkan setelah penanda diubah supaya hitungan diperbarui. */
@Composable
fun Progress(game: GameData, e: Editor, kinds: List<Pair<String, String>>, revision: Int) {
    val places = remember { kinds.associate { it.first to game.places(it.first) } }
    GlassCard(Modifier.fillMaxWidth()) {
        Text(tr("Progres", "Progress"), style = MaterialTheme.typography.titleSmall)
        kinds.forEach { (kind, name) ->
            val all = places.getValue(kind)
            val done = remember(revision, kind) { all.count { e.has(it.hash) && e.u32(it.hash) != 0L } }
            val part = if (all.isEmpty()) 0f else done.toFloat() / all.size
            Spacer(Modifier.height(8.dp))
            Text("$name  $done/${all.size}", style = MaterialTheme.typography.bodySmall)
            LinearProgressIndicator(progress = { part }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun BackupManager(app: MainActivity, onClose: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    val list = remember(version) { app.backups() }
    var chosen by remember { mutableStateOf<File?>(null) }
    var action by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    fun ask(backup: File, what: String) { chosen = backup; action = what; label = app.backupLabel(backup) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("Kelola backup", "Manage backups")) },
        text = {
            if (list.isEmpty()) Text(tr("Belum ada backup", "No backups yet"))
            else LazyColumn(Modifier.heightIn(max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list, key = { "$version-${it.name}" }) { backup ->
                    GlassCard(Modifier.fillMaxWidth()) {
                        val name = app.backupLabel(backup)
                        if (name.isNotEmpty()) Text(name, color = Gold)
                        Text(time(backup))
                        Row {
                            TextButton({ ask(backup, "restore") }) { Text(tr("Pulihkan", "Restore")) }
                            TextButton({ ask(backup, "rename") }) { Text(tr("Nama", "Name")) }
                        }
                        Row {
                            TextButton({ app.shareBackup(backup) }) { Text(tr("Bagikan", "Share")) }
                            TextButton({ ask(backup, "delete") }) { Text(tr("Hapus", "Delete")) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(tr("Tutup", "Close")) } }
    )

    chosen?.let { backup ->
        AlertDialog(
            onDismissRequest = { chosen = null },
            text = {
                when (action) {
                    "rename" -> OutlinedTextField(label, { label = it }, singleLine = true, label = { Text(tr("Nama backup", "Backup name")) })
                    "delete" -> Text(tr("Hapus backup ${time(backup)}?", "Delete the ${time(backup)} backup?"))
                    else -> Text(tr("Timpa file yang dibuka dengan backup ${time(backup)}? Perubahan yang belum disimpan hilang.",
                        "Overwrite the open file with the ${time(backup)} backup? Unsaved changes will be lost."))
                }
            },
            confirmButton = {
                TextButton({
                    chosen = null
                    when (action) {
                        "rename" -> app.renameBackup(backup, label)
                        "delete" -> app.deleteBackup(backup)
                        else -> { app.restore(backup); onClose() }
                    }
                    version++
                }) { Text("OK") }
            },
            dismissButton = { TextButton({ chosen = null }) { Text(tr("Batal", "Cancel")) } }
        )
    }
}

@Composable
fun SetsDialog(app: MainActivity, e: Editor, category: String, onClose: () -> Unit, apply: (List<SetEntry>) -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    val sets = remember(version) { app.sets(category) }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("Set favorit", "Favorite sets")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(tr("Nama set baru", "New set name")) })
                TextButton({
                    app.saveSet(category, name.trim(), e.captureSet(category) { app.game.item(it).category })
                    name = ""
                    version++
                }, enabled = name.isNotBlank()) { Text(tr("Simpan susunan sekarang", "Save current items")) }
                Text(
                    if (category in MODIFIERS) tr("Terapkan mengganti isi slot sesuai urutan.", "Applying replaces slots in order.")
                    else tr("Terapkan menambah barang dan menyamakan jumlah atau warna.", "Applying adds items and sets quantity or color."),
                    color = Muted, style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items(sets.keys.toList()) { key ->
                        Column {
                            Text("$key (${sets.getValue(key).size})")
                            Row {
                                TextButton({ apply(sets.getValue(key)) }) { Text(tr("Terapkan", "Apply")) }
                                TextButton({ app.saveSet(category, key, null); version++ }) { Text(tr("Hapus", "Delete")) }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(tr("Tutup", "Close")) } }
    )
}
