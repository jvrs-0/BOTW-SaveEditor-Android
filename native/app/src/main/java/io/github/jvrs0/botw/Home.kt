package io.github.jvrs0.botw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Layar saat belum ada file yang dibuka. */
@Composable
fun Home(modifier: Modifier, enabled: Boolean, onOpen: () -> Unit) {
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Emblem()
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(24.dp)).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(tr("Belum ada file yang dibuka", "No file opened yet"), style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(tr("Buka game_data.sav atau ZIP untuk mulai mengedit statistik, item, dan koordinat.",
                "Open game_data.sav or a ZIP to start editing stats, items, and coordinates."),
                color = Muted, textAlign = TextAlign.Center)
            Row(Modifier.fillMaxWidth().height(56.dp).glass(RoundedCornerShape(28.dp), Cyan, true)
                .clickable(enabled = enabled, onClick = onOpen),
                Arrangement.Center, Alignment.CenterVertically) {
                GlyphIcon(Glyph.OPEN, Color.White)
                Spacer(Modifier.width(10.dp))
                Text(tr("Buka Save", "Open Save"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        GlassCard(Modifier.fillMaxWidth()) {
            Text(tr("Fitur editor", "Editor features"), style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Feature(Glyph.HEART, Color(0xFFFF7A72), tr("Statistik & item", "Stats & items"))
                Feature(Glyph.SWORD, Gold, tr("Senjata & busur", "Weapons & bows"))
                Feature(Glyph.PIN, Cyan, tr("Koordinat & peta", "Coordinates & map"))
            }
        }
    }
}

@Composable
private fun RowScope.Feature(glyph: Glyph, color: Color, label: String) {
    Column(Modifier.weight(1f).height(104.dp).glass(RoundedCornerShape(16.dp)).padding(8.dp),
        Arrangement.Center, Alignment.CenterHorizontally) {
        GlyphIcon(glyph, color, 36.dp)
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

/** Judul dengan hiasan buatan sendiri: gelembung dan rasi titik. */
@Composable
private fun Emblem() {
    Box(Modifier.fillMaxWidth().height(130.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            fun at(x: Float, y: Float) = Offset(size.width * x, size.height * y)
            val dots = listOf(at(0.80f, 0.34f), at(0.87f, 0.12f), at(0.96f, 0.22f), at(0.94f, 0.66f), at(0.82f, 0.60f))
            dots.indices.forEach { drawLine(Cyan.copy(alpha = 0.35f), dots[it], dots[(it + 1) % dots.size], 1.dp.toPx()) }
            dots.forEach { drawCircle(Cyan.copy(alpha = 0.7f), 3.dp.toPx(), it) }
            listOf(Triple(0.09f, 0.66f, 22), Triple(0.19f, 0.22f, 6), Triple(0.73f, 0.90f, 9)).forEach { (x, y, r) ->
                drawCircle(Color.White.copy(alpha = 0.08f), r.dp.toPx(), at(x, y))
                drawCircle(Color.White.copy(alpha = 0.35f), r.dp.toPx(), at(x, y), style = Stroke(1.dp.toPx()))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("BREATH OF THE WILD", color = Muted, style = MaterialTheme.typography.labelLarge)
            Text("SAVE EDITOR", color = Cyan, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun Guide(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(tr("Panduan", "Guide")) },
        text = {
            Text(tr(
                "1. Siapkan salinan save.\n2. Ketuk Buka Save, pilih game_data.sav atau ZIP.\n3. Edit lewat menu bawah.\n4. Ketuk ikon simpan: Simpan sebagai atau Timpa.\n5. Muat di game dan periksa hasilnya.",
                "1. Keep a copy of your save.\n2. Tap Open Save and pick game_data.sav or a ZIP.\n3. Edit using the bottom menu.\n4. Tap the save icon: Save as or Overwrite.\n5. Load it in the game and check."),
                Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = { TextButton(onClose) { Text(tr("Tutup", "Close")) } }
    )
}
