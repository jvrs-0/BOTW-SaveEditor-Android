package io.github.jvrs0.botw

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

val Cyan = Color(0xFF6FD3FF)
val Gold = Color(0xFFF2CC7A)
val Green = Color(0xFF7BE08A)
val Muted = Color(0xFF9DB4C6)
private val Night = Color(0xFF081420)
private val Panel = Color(0xFF12222F)

val Glassy = darkColorScheme(
    primary = Cyan, onPrimary = Color(0xFF06202E),
    secondaryContainer = Color(0xFF1E4054), onSecondaryContainer = Color(0xFFE8F4FB),
    background = Night, onBackground = Color(0xFFE8F1F8),
    surface = Panel, onSurface = Color(0xFFE8F1F8), onSurfaceVariant = Muted,
    surfaceVariant = Color(0xFF1B2E3D), outline = Color(0xFF52697A),
    surfaceContainerLow = Panel, surfaceContainer = Panel,
    surfaceContainerHigh = Panel, surfaceContainerHighest = Color(0xFF1B2E3D)
)

/** Latar dengan cahaya warna, supaya permukaan kaca terlihat. */
fun Modifier.glassBackground() = drawBehind {
    drawRect(Night)
    fun glow(color: Color, x: Float, y: Float, r: Float) {
        val center = Offset(size.width * x, size.height * y)
        drawRect(Brush.radialGradient(listOf(color, Color.Transparent), center, size.width * r))
    }
    glow(Color(0xFF0E5A6E), 0f, 0f, 1.0f)
    glow(Color(0xFF8A4F1E), 1.05f, 0.42f, 0.9f)
    glow(Color(0xFF12655F), 0.15f, 1f, 1.1f)
}

/**
 * Kaca tiruan: isi tembus pandang dan tepi berkilau.
 * Tanpa blur, supaya scroll tetap ringan.
 */
fun Modifier.glass(shape: Shape = RoundedCornerShape(20.dp), tint: Color = Color.White, strong: Boolean = false) = this
    .clip(shape)
    .background(Brush.verticalGradient(listOf(tint.copy(alpha = if (strong) 0.34f else 0.13f), tint.copy(alpha = if (strong) 0.16f else 0.05f))))
    .border(1.dp, Brush.linearGradient(listOf(tint.copy(alpha = 0.55f), tint.copy(alpha = 0.08f), tint.copy(alpha = 0.3f))), shape)

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.glass().padding(14.dp), content = content)
}

@Composable
fun GlassChip(label: String, selected: Boolean = false, tint: Color = Color.White, onClick: () -> Unit) {
    val color = if (selected) Cyan else tint
    Box(
        Modifier.heightIn(min = 44.dp).glass(RoundedCornerShape(22.dp), color, selected)
            .clickable(onClick = onClick).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) { Text(label, color = if (tint == Color.White) Color(0xFFE8F1F8) else tint, style = MaterialTheme.typography.labelLarge) }
}

enum class Glyph { OPEN, SAVE, SETTINGS, MINUS, PLUS }

/** Tombol ikon; ikonnya digambar sendiri supaya tidak perlu pustaka ikon. */
@Composable
fun GlassButton(glyph: Glyph, description: String, primary: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {
    val color = if (enabled) Color(0xFFE8F1F8) else Muted.copy(alpha = 0.4f)
    Box(
        Modifier.size(46.dp).glass(RoundedCornerShape(14.dp), if (primary) Cyan else Color.White, primary)
            .clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(22.dp)) {
            val u = size.width / 24
            val width = 2 * u
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), width)
            fun box(x: Float, y: Float, w: Float, h: Float) =
                drawRect(color, Offset(x * u, y * u), Size(w * u, h * u), style = Stroke(width))
            when (glyph) {
                Glyph.OPEN -> { box(3f, 8f, 18f, 11f); line(3f, 8f, 3f, 5f); line(3f, 5f, 9f, 5f); line(9f, 5f, 11f, 8f) }
                Glyph.SAVE -> { box(4f, 4f, 16f, 16f); box(8f, 13f, 8f, 7f); line(8f, 8f, 15f, 8f) }
                Glyph.SETTINGS -> {
                    line(3f, 7f, 21f, 7f); line(3f, 17f, 21f, 17f)
                    drawCircle(color, 3 * u, Offset(9 * u, 7 * u)); drawCircle(color, 3 * u, Offset(15 * u, 17 * u))
                }
                Glyph.MINUS -> line(5f, 12f, 19f, 12f)
                Glyph.PLUS -> { line(5f, 12f, 19f, 12f); line(12f, 5f, 12f, 19f) }
            }
        }
    }
}
