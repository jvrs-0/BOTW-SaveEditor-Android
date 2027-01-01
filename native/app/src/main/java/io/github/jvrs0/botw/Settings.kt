package io.github.jvrs0.botw

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp

@Composable
fun Settings(app: MainActivity, onRestore: () -> Unit, onClose: () -> Unit) {
    val version = remember { app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty() }
    val count = remember(app.busy) { app.backupCount() }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) app.exportBackups(uri)
    }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("Pengaturan", "Settings")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Bahasa", "Language"), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(!english, { app.changeLanguage(false) }, { Text("Indonesia") })
                    FilterChip(english, { app.changeLanguage(true) }, { Text("English") })
                }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Layar penuh", "Full screen"), Modifier.weight(1f))
                    Switch(app.fullScreen, { app.changeFullScreen(it) })
                }
                HorizontalDivider()
                Text("Backup", style = MaterialTheme.typography.titleSmall)
                Text(tr("Dibuat otomatis saat file dibuka. 20 terbaru disimpan di dalam app; yang diberi nama tidak terhapus otomatis.",
                    "Made automatically when a file is opened. The newest 20 are kept inside the app; named ones are never auto-deleted."),
                    style = MaterialTheme.typography.bodySmall)
                GlassOutlinedButton(onRestore, enabled = app.loaded != null && !app.busy) {
                    Text(tr("Kelola backup", "Manage backups"))
                }
                if (app.loaded == null) Text(tr("Buka file save dulu untuk mengelola backup.", "Open a save file first to manage backups."),
                    style = MaterialTheme.typography.bodySmall)
                GlassOutlinedButton({ exporter.launch("BOTW-backups.zip") }, enabled = count > 0 && !app.busy) {
                    Text(tr("Ekspor semua backup (ZIP)", "Export all backups (ZIP)"))
                }
                if (app.message.isNotEmpty()) Text(app.message, style = MaterialTheme.typography.bodySmall)
                HorizontalDivider()
                Text(tr("Tentang", "About"), style = MaterialTheme.typography.titleSmall)
                Text("BOTW Save Editor $version", style = MaterialTheme.typography.bodyMedium)
                Text(tr("Fork oleh jvrs-0. Editor asli: Marc Robledo (MIT). Data: MrCheeze, captncraig, cutecryptid, yalincc.\nProyek penggemar, tidak berafiliasi dengan Nintendo.",
                    "Forked by jvrs-0. Original editor: Marc Robledo (MIT). Data: MrCheeze, captncraig, cutecryptid, yalincc.\nFan project, not affiliated with Nintendo."),
                    style = MaterialTheme.typography.bodySmall)
                val links = LocalUriHandler.current
                Text(tr("Cek versi terbaru", "Check for latest version"),
                    Modifier.fillMaxWidth().clickable { runCatching { links.openUri("https://github.com/jvrs-0/BOTW-SaveEditor-Android/releases/latest") } }
                        .padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                listOf(
                    "Marc Robledo: savegame-editors" to "https://github.com/marcrobledo/savegame-editors",
                    "MrCheeze: botw-tools" to "https://github.com/MrCheeze/botw-tools",
                    "yalincc: BOTWmap" to "https://github.com/yalincc/BOTWmap",
                    "GitHub: BOTW Save Editor" to "https://github.com/jvrs-0/BOTW-SaveEditor-Android"
                ).forEach { (label, url) ->
                    Text(label, Modifier.fillMaxWidth().clickable { runCatching { links.openUri(url) } }.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = { TextButton(onClose) { Text(tr("Tutup", "Close")) } }
    )
}
