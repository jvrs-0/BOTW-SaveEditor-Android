package io.github.jvrs0.botw

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.util.zip.CRC32

// awalan flag dan judul; hash flag = CRC32 dari namanya
private val MAIN_QUESTS = listOf(
    "Water_Relic" to "Divine Beast Vah Ruta",
    "Fire_Relic" to "Divine Beast Vah Rudania",
    "Wind_Relic" to "Divine Beast Vah Medoh",
    "Electric_Relic" to "Divine Beast Vah Naboris",
    "GanonQuest" to "Destroy Ganon",
)

private fun hash(name: String) = CRC32().apply { update(name.toByteArray()) }.value.toInt()

/** Status main quest. Hanya membaca; flag tidak diubah. */
@Composable
fun Quests(e: Editor) {
    fun on(name: String) = hash(name).let { e.has(it) && e.u32(it) != 0L }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Dibaca dari file save. Tidak mengubah apa pun.", "Read from the save file. Changes nothing."),
            style = MaterialTheme.typography.bodySmall)
        MAIN_QUESTS.forEach { (flag, title) ->
            val (label, color) = when {
                !e.has(hash("${flag}_Finished")) -> tr("Tidak ada di save ini", "Not in this save") to Muted
                on("${flag}_Finished") -> tr("✓ Selesai", "✓ Completed") to Green
                on("${flag}_Activated") -> tr("Aktif", "Active") to Gold
                else -> tr("Belum mulai", "Not started") to Color.White
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(label, color = color)
            }
        }
    }
}
