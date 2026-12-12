package com.perso.launcher

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

const val GardenMillis = 2500

// ~6 images/s : chaque image redessine des milliers de glyphes ; au-delà, le coût CPU ne se voit pas à l'écran.
private const val TickMillis = 160L
// Rythme des changements de caractères, en ms, indépendant de TickMillis.
private const val GlyphStepMillis = 90
private const val GardenAlphaLight = 0.5f
private const val GardenAlphaDark = 0.6f

@Composable
fun AsciiGarden(intro: LogoIntro, alpha: () -> Float, modifier: Modifier = Modifier, paused: () -> Boolean = { false }) {
    val density = LocalDensity.current
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    val paint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textSize = with(density) { 6.5.sp.toPx() }
        }
    }
    val cellW = remember(paint) { paint.measureText("M") }
    val cellH = cellW * RowRatio
    val baseline = remember(paint) { cellH / 2f - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f }
    val glyph = remember { CharArray(1) }
    var tick by remember { mutableIntStateOf(0) }
    val isPaused by rememberUpdatedState(paused)

    LaunchedEffect(Unit) {
        while (true) {
            snapshotFlow { alpha() > 0f && !isPaused() }.first { it }
            delay(TickMillis)
            withFrameNanos { }
            tick++
        }
    }

    BoxWithConstraints(modifier) {
        val cols = (constraints.maxWidth / cellW).toInt()
        val rows = (constraints.maxHeight / cellH).toInt()
        val cells = remember(cols, rows) { buildGarden(cols, rows) }
        val colors = remember(cells, dark) { IntArray(cells.size) { if (dark) cells[it].dark else cells[it].light } }
        val occupied = remember(cols, rows) { BooleanArray(cols * rows) }

        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                this.alpha = (if (dark) GardenAlphaDark else GardenAlphaLight) * alpha()
                clip = true
            },
        ) {
            if (alpha() <= 0f) return@Canvas
            val ms = intro.flower.value * GardenMillis
            val t = tick
            val seconds = t * TickMillis / 1000f
            val left = (size.width - cols * cellW) / 2f
            val top = size.height - rows * cellH
            occupied.fill(false)
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                for (i in cells.indices) {
                    val cell = cells[i]
                    val index = cell.row * cols + cell.col
                    if (occupied[index]) continue
                    var a = ((ms - cell.at) / if (cell.spark) 300f else 70f).coerceIn(0f, 1f)
                    if (cell.until < ms + 120f) a *= ((cell.until - ms) / 120f).coerceIn(0f, 1f)
                    if (cell.spark) a *= 0.5f + 0.5f * sin(seconds * (1.5f + (cell.seed % 7) * 0.4f) + cell.seed)
                    if (a <= 0.02f) continue
                    if (a >= 0.5f) occupied[index] = true
                    val chars = cell.chars
                    glyph[0] = if (chars.length == 1) chars[0] else {
                        val h = mixHash(cell.seed, (t * TickMillis / (GlyphStepMillis * (5 + cell.seed % 11))).toInt())
                        if (cell.spark || h % 4 == 0) chars[1 + (h ushr 3) % (chars.length - 1)] else chars[0]
                    }
                    paint.color = colors[i]
                    paint.alpha = (a * 255f).toInt()
                    native.drawText(glyph, 0, 1, left + cell.col * cellW, top + cell.row * cellH + baseline, paint)
                }
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val w = min(size.width * 0.96f, 360.dp.toPx())
            val h = size.height * 0.82f
            scale(1f, h / w, center) {
                drawCircle(
                    Brush.radialGradient(
                        0f to surface.copy(alpha = 0.75f),
                        0.55f to surface.copy(alpha = 0.5f),
                        1f to Color.Transparent,
                        center = center,
                        radius = w / 2f,
                    ),
                    radius = w / 2f,
                    center = center,
                )
            }
        }
    }
}

private const val RowRatio = 1.2f

private class GardenCell(
    val col: Int,
    val row: Int,
    val rank: Int,
    val at: Float,
    val until: Float,
    val chars: String,
    val light: Int,
    val dark: Int,
    val seed: Int,
    val spark: Boolean,
)

private class Tint(val light: Long, val dark: Long)

private class Bloom(val centerLight: Long, val tipLight: Long, val centerDark: Long, val tipDark: Long)

private val Pink = Bloom(0xFFC2185B, 0xFFF06292, 0xFFE91E63, 0xFFF8BBD0)
private val Red = Bloom(0xFFB71C1C, 0xFFE53935, 0xFFD32F2F, 0xFFFF8A80)
private val Yellow = Bloom(0xFFE65100, 0xFFF9A825, 0xFFF9A825, 0xFFFFF176)
private val Cream = Bloom(0xFF8D6E63, 0xFFBCAAA4, 0xFFD7CCC8, 0xFFFFF8E1)
private val Orange = Bloom(0xFFBF360C, 0xFFFB8C00, 0xFFF4511E, 0xFFFFB74D)

private val StemTint = Tint(0xFF2E7D32, 0xFF66BB6A)
private val StemTint2 = Tint(0xFF1B5E20, 0xFF4CAF50)
private val LeafLight = Tint(0xFF388E3C, 0xFF81C784)
private val LeafDark = Tint(0xFF1B5E20, 0xFF43A047)
private val Grass1 = Tint(0xFF558B2F, 0xFF9CCC65)
private val Grass2 = Tint(0xFF33691E, 0xFF7CB342)
private val Filament = Tint(0xFF9E9D24, 0xFFE6EE9C)
private val Anther = Tint(0xFFBF360C, 0xFFFF8A50)
private val Anther2 = Tint(0xFF6D4C41, 0xFFA1887F)
private val Spark1 = Tint(0xFFE0A800, 0xFFFFF59D)
private val Spark2 = Tint(0xFFD81B60, 0xFFFFFFFF)

private fun mixArgb(from: Long, to: Long, t: Float): Int {
    val k = t.coerceIn(0f, 1f)
    fun ch(shift: Int) = (((from shr shift) and 0xFF) + (((to shr shift) and 0xFF) - ((from shr shift) and 0xFF)) * k).toInt()
    return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
}

private fun shade(c: Long, k: Float): Int = mixArgb(c, 0xFF000000, k)

private fun mixHash(a: Int, b: Int): Int {
    var h = a * 0x27d4eb2d xor b * -0x61c88647
    h = h xor (h ushr 15)
    h *= 0x2c1b3c6d
    return (h xor (h ushr 13)) and 0x7fffffff
}

private fun eased(start: Float, length: Float, f: Float) = start + length * (1f - sqrt(1f - f.coerceIn(0f, 1f)))

private fun lineChar(dx: Float, dy: Float): String {
    var a = Math.toDegrees(atan2(-dy, dx).toDouble()).toFloat() % 180f
    if (a < 0f) a += 180f
    return when {
        a < 22f || a >= 158f -> "-~"
        a < 67f -> "/"
        a < 113f -> "|!"
        else -> "\\"
    }
}

private fun edgeChar(gx: Float, gy: Float): String {
    var a = Math.toDegrees(atan2(gx, gy).toDouble()).toFloat() % 180f
    if (a < 0f) a += 180f
    return when {
        a < 22f || a >= 158f -> if (gy > 0f) "_" else "-"
        a < 67f -> "/"
        a < 113f -> if (gx > 0f) "(" else ")"
        else -> "\\"
    }
}

private class Garden(val cols: Int, val rows: Int) {
    val rnd = Random(11)
    val height = rows * RowRatio
    val cells = ArrayList<GardenCell>()
    val taken = BooleanArray(cols * rows)

    fun add(col: Int, row: Int, rank: Int, at: Float, chars: String, light: Int, dark: Int, until: Float = Float.MAX_VALUE, spark: Boolean = false) {
        if (col !in 0 until cols || row !in 0 until rows) return
        cells += GardenCell(col, row, rank, at, until, chars, light, dark, rnd.nextInt(1 shl 20), spark)
        taken[row * cols + col] = true
    }

    fun add(col: Int, row: Int, rank: Int, at: Float, chars: String, tint: Tint, until: Float = Float.MAX_VALUE) =
        add(col, row, rank, at, chars, tint.light.toInt(), tint.dark.toInt(), until)

    fun shuffled(set: String) = set.toList().shuffled(rnd).joinToString("")

    inline fun raster(x0: Float, y0: Float, x1: Float, y1: Float, block: (col: Int, row: Int, x: Float, y: Float) -> Unit) {
        val c0 = max(0, floor(x0).toInt())
        val c1 = min(cols - 1, floor(x1).toInt())
        val r0 = max(0, floor(y0 / RowRatio).toInt())
        val r1 = min(rows - 1, floor(y1 / RowRatio).toInt())
        for (row in r0..r1) for (col in c0..c1) block(col, row, col + 0.5f, (row + 0.5f) * RowRatio)
    }

    inline fun trace(points: Int, crossinline at: (Float) -> Pair<Float, Float>, block: (col: Int, row: Int, f: Float, dx: Float, dy: Float) -> Unit) {
        var last = -1
        for (i in 0..points) {
            val f = i / points.toFloat()
            val (x, y) = at(f)
            val col = floor(x).toInt()
            val row = floor(y / RowRatio).toInt()
            val key = row * cols + col
            if (key == last) continue
            last = key
            val g = min(1f, f + 0.02f)
            val h = max(0f, f - 0.02f)
            val (xa, ya) = at(g)
            val (xb, yb) = at(h)
            block(col, row, f, xa - xb, ya - yb)
        }
    }

    fun shape(rank: Int, x0: Float, y0: Float, x1: Float, y1: Float, field: (Float, Float) -> Float, paint: (x: Float, y: Float, edge: String?) -> Unit) {
        raster(x0, y0, x1, y1) { _, _, x, y ->
            val f = field(x, y)
            if (f < 0f) return@raster
            val edge = field(x - 1f, y) < 0f || field(x + 1f, y) < 0f || field(x, y - RowRatio) < 0f || field(x, y + RowRatio) < 0f
            if (edge) {
                val e = 0.35f
                val gx = field(x + e, y) - field(x - e, y)
                val gy = field(x, y + e) - field(x, y - e)
                paint(x, y, edgeChar(gx, gy))
            } else {
                paint(x, y, null)
            }
        }
    }

    fun col(x: Float) = floor(x).toInt()
    fun row(y: Float) = floor(y / RowRatio).toInt()

    fun stem(rank: Int, x0: Float, x1: Float, y1: Float, sway: Float, start: Float): (Float) -> Pair<Float, Float> {
        val y0 = height - 0.3f
        val cx = x0 + sway
        val cy = (y0 + y1) / 2f
        val curve = { f: Float ->
            val u = 1f - f
            Pair(u * u * x0 + 2 * u * f * cx + f * f * x1, u * u * y0 + 2 * u * f * cy + f * f * y1)
        }
        val tint = if (rnd.nextBoolean()) StemTint else StemTint2
        trace(((y0 - y1) * 2).toInt().coerceAtLeast(8), curve) { c, r, f, dx, dy ->
            add(c, r, rank + 4, eased(start, 600f, f), lineChar(dx, dy), tint)
        }
        return curve
    }

    fun leaf(rank: Int, bx: Float, by: Float, angle: Float, length: Float, width: Float, bend: Float, start: Float) {
        val ux = cos(angle)
        val uy = sin(angle)
        val local = { x: Float, y: Float ->
            val dx = x - bx
            val dy = y - by
            Pair(dx * ux + dy * uy, -dx * uy + dy * ux)
        }
        val field = { x: Float, y: Float ->
            val (s, p) = local(x, y)
            if (s < 0f || s > length) -1f else {
                val k = s / length
                width * sin(PI.toFloat() * k.pow(0.7f)).pow(0.8f) - abs(p - bend * length * k * k)
            }
        }
        val reach = length + 2f
        shape(rank + 3, bx - reach, by - reach, bx + reach, by + reach, field) { x, y, edge ->
            val (s, p) = local(x, y)
            val k = s / length
            val tint = if (p > bend * length * k * k) LeafLight else LeafDark
            add(col(x), row(y), rank + 3, eased(start, 350f, k), edge ?: shuffled("%#&8"), tint)
        }
    }

    fun bud(rank: Int, bx: Float, by: Float, angle: Float, length: Float, width: Float, bloom: Bloom, start: Float, until: Float) {
        val ux = cos(angle)
        val uy = sin(angle)
        val local = { x: Float, y: Float ->
            val dx = x - bx
            val dy = y - by
            Pair(dx * ux + dy * uy, -dx * uy + dy * ux)
        }
        val field = { x: Float, y: Float ->
            val (s, p) = local(x, y)
            if (s < 0f || s > length) -1f else width * sin(PI.toFloat() * (s / length).pow(1.4f)).pow(0.6f) - abs(p)
        }
        val reach = length + 2f
        shape(rank + 2, bx - reach, by - reach, bx + reach, by + reach, field) { x, y, edge ->
            val k = local(x, y).first / length
            val light = mixArgb(StemTint.light, bloom.tipLight, k.pow(1.3f))
            val dark = mixArgb(StemTint.dark, bloom.tipDark, k.pow(1.3f))
            add(col(x), row(y), rank + 2, eased(start, 300f, k), edge ?: shuffled("%#&"), light, dark, until)
        }
    }

    fun lily(rank: Int, cx: Float, cy: Float, r: Float, bloom: Bloom, delay: Float) {
        val squash = 0.75f + rnd.nextFloat() * 0.2f
        val rot = rnd.nextFloat() * PI.toFloat() / 3f
        val curl = (rnd.nextFloat() - 0.5f) * 0.3f
        val openStart = delay + 900f
        val openLength = 700f
        val lengths = FloatArray(6) { r * (if (it % 2 == 0) 1f else 0.86f) * (0.8f + rnd.nextFloat() * 0.2f) }
        val widths = FloatArray(6) { lengths[it] * (if (it % 2 == 0) 0.3f else 0.36f) }
        val angles = FloatArray(6) { rot + it * PI.toFloat() / 3f + (rnd.nextFloat() - 0.5f) * 0.28f }
        val best = FloatArray(3)
        fun petals(x: Float, y: Float): Float {
            val dx = x - cx
            val dy = (y - cy) / squash
            var f = 1.3f - hypot(dx, dy)
            best[0] = 0f
            best[1] = 1f
            best[2] = -1f
            for (k in 0 until 6) {
                val ux = cos(angles[k])
                val uy = sin(angles[k])
                val u = dx * ux + dy * uy
                val v = -dx * uy + dy * ux
                val length = lengths[k]
                if (u < 0f || u > length) continue
                val s = u / length
                val w = widths[k] * sin(PI.toFloat() * (0.06f + 0.94f * s).pow(0.75f)).pow(0.7f)
                val off = abs(v - curl * length * s.pow(2.5f))
                val g = w - off
                if (g > f) {
                    f = g
                    best[0] = s
                    best[1] = off / max(w, 0.01f)
                    best[2] = k.toFloat()
                }
            }
            return f
        }
        val reach = r + 1.5f
        shape(rank + 1, cx - reach, cy - reach, cx + reach, cy + reach, { x, y -> petals(x, y) }) { x, y, edge ->
            petals(x, y)
            val s = best[0]
            val k = best[2].toInt()
            val at = eased(openStart, openLength, s)
            val light = mixArgb(bloom.centerLight, bloom.tipLight, s.pow(0.8f))
            val dark = mixArgb(bloom.centerDark, bloom.tipDark, s.pow(0.8f))
            when {
                edge != null -> add(col(x), row(y), rank + 1, at, edge, light, dark)
                k < 0 -> add(col(x), row(y), rank + 1, at, "@#", shade(bloom.centerLight, 0.3f), shade(bloom.centerDark, 0.2f))
                best[1] < 0.15f && s in 0.2f..0.85f -> {
                    val a = angles[k]
                    add(col(x), row(y), rank + 1, at, lineChar(cos(a), sin(a) * squash), shade(bloom.centerLight, 0.3f), shade(bloom.centerDark, 0.15f))
                }
                s < 0.42f && rnd.nextFloat() < 0.22f ->
                    add(col(x), row(y), rank + 1, at, ".:'", shade(bloom.centerLight, 0.55f), shade(bloom.centerDark, 0.45f))
                else -> add(col(x), row(y), rank + 1, at, shuffled(if (s < 0.5f) "#@%&8" else if (s < 0.8f) "%#&*=" else "*+=:"), light, dark)
            }
        }
        for (k in 0 until 6) {
            val a = rot + PI.toFloat() / 6f + k * PI.toFloat() / 3f + (rnd.nextFloat() - 0.5f) * 0.3f
            val ux = cos(a)
            val uy = sin(a) * squash
            val length = r * (0.3f + rnd.nextFloat() * 0.12f)
            val stamenStart = openStart + openLength * 0.55f
            trace((length * 3).toInt(), { f -> Pair(cx + ux * (0.8f + length * f), cy + uy * (0.8f + length * f)) }) { c, rr, f, dx, dy ->
                add(c, rr, rank, eased(stamenStart, 300f, f), lineChar(dx, dy), Filament)
            }
            add(col(cx + ux * (1.4f + length)), row(cy + uy * (1.4f + length)), rank, stamenStart + 300f, "o@0", if (k % 2 == 0) Anther else Anther2)
        }
        bud(rank, cx, cy + 1f, -PI.toFloat() / 2f + (rnd.nextFloat() - 0.5f) * 0.4f, r * 0.6f, 1.3f, bloom, delay + 550f, openStart + 150f)
    }

    fun plant(rank: Int, xFrac: Float, heightFrac: Float, r: Float, bloom: Bloom, open: Boolean) {
        val delay = rnd.nextFloat() * 600f
        val x0 = cols * xFrac + (rnd.nextFloat() - 0.5f) * 3f
        val sway = (rnd.nextFloat() - 0.5f) * 8f
        val x1 = x0 + (rnd.nextFloat() - 0.5f) * 6f
        val y1 = max(height * (1f - heightFrac), if (open) r * 0.95f + 1f else 6f)
        val curve = stem(rank, x0, x1, y1, sway, delay)
        val stemLength = height - y1
        for (side in listOf(-1f, 1f)) {
            val f = 0.06f + rnd.nextFloat() * 0.3f
            val (bx, by) = curve(f)
            val tilt = (0.35f + rnd.nextFloat() * 0.45f) * side
            val angle = -PI.toFloat() / 2f + tilt
            val length = (stemLength * (0.3f + rnd.nextFloat() * 0.15f)).coerceIn(7f, 17f)
            leaf(rank, bx, by, angle, length, 0.9f + rnd.nextFloat() * 0.35f, 0.12f * side, delay + 300f + f * 300f)
        }
        if (open) lily(rank, x1, y1, r, bloom, delay)
        else bud(rank, x1, y1 + 0.5f, -PI.toFloat() / 2f + (rnd.nextFloat() - 0.5f) * 0.5f, 5f + rnd.nextFloat() * 1.5f, 1.4f, bloom, delay + 550f, Float.MAX_VALUE)
    }

    fun grass() {
        repeat((cols / 3.5f).toInt()) {
            val x = rnd.nextFloat() * cols
            val h = 2f + rnd.nextFloat() * 4f
            val lean = (rnd.nextFloat() - 0.5f) * 1.1f
            val start = rnd.nextFloat() * 500f
            val tint = if (rnd.nextBoolean()) Grass1 else Grass2
            trace((h * 3).toInt(), { f -> Pair(x + lean * h * f * f, height - 0.2f - h * f) }) { c, r, f, dx, dy ->
                add(c, r, 0, eased(start, 400f, f), lineChar(dx, dy), tint)
            }
        }
    }

    fun sparks() {
        var placed = 0
        var tries = 0
        while (placed < 32 && tries < 800) {
            tries++
            val c = rnd.nextInt(cols)
            val r = rnd.nextInt((rows * 0.75f).toInt())
            if (taken[r * cols + c]) continue
            val tint = if (rnd.nextBoolean()) Spark1 else Spark2
            add(c, r, -1, 1500f + rnd.nextFloat() * 700f, ".*+'", tint.light.toInt(), tint.dark.toInt(), spark = true)
            placed++
        }
    }
}

private fun buildGarden(cols: Int, rows: Int): List<GardenCell> {
    val g = Garden(cols, rows)
    g.grass()
    g.plant(10, 0.62f, 0.62f, 12f, Yellow, true)
    g.plant(20, 0.08f, 0.5f, 10.5f, Pink, true)
    g.plant(30, 0.93f, 0.42f, 9.5f, Pink, true)
    g.plant(40, 0.37f, 0.55f, 0f, Red, false)
    g.plant(50, 0.22f, 0.78f, 12f, Red, true)
    g.plant(60, 0.82f, 0.8f, 11f, Orange, true)
    g.plant(70, 0.72f, 0.92f, 0f, Pink, false)
    g.plant(80, 0.45f, 0.86f, 12.5f, Cream, true)
    g.sparks()
    return g.cells.sortedBy { it.rank }
}
