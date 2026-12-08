package com.perso.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class BouquetStyle(val label: String, val background: Color, val strength: Float) {
    NUIT("Nuit", Color(0xFF000000), 0.8f),
    JOUR("Jour", Color(0xFFFFFFFF), 0.85f),
}

private const val GrowMillis = 3000
private const val ShimmerMillis = 120L
private const val WindFrameMillis = 25L
private const val RowRatio = 1.25f
private const val RampSize = 14
private const val GustSeconds = 9f
private const val SparkChars = ".*+'"

private fun commonShader(n: Int) = """
    uniform shader glyphs;
    uniform shader cells;
    uniform shader colors;
    uniform shader orders;
    uniform shader masks;
    uniform float2 cell;
    uniform float2 slot;
    uniform float maskWidth;
    uniform float4 headSprite[$n];
    uniform float4 headAtlas[$n];
    uniform float2 headState[$n];
    uniform float reveal;
    uniform float tick;
    uniform float strength;
    uniform float3 backdrop;
    uniform float2 veil;

    float glyphAt(float2 c, float2 f, float gi) {
        float period = 4.0 + mod(c.x * 7.0 + c.y * 3.0, 9.0);
        float h = fract(sin(dot(c, float2(12.9898, 78.233)) + floor(tick / period) * 0.618) * 43758.5453);
        float k = gi - 1.0;
        if (h < 0.08 && k < $RampSize.0) {
            k = mod(k + (mod(c.x + c.y, 2.0) == 0.0 ? 1.0 : ${RampSize - 1}.0), $RampSize.0);
        }
        return glyphs.eval(float2(k * slot.x + 1.0 + f.x, 1.0 + f.y)).a;
    }

    float shownAt(float2 a) {
        return reveal >= 1.0 ? 1.0 : clamp((reveal - orders.eval(a).a) * 30.0, 0.0, 1.0);
    }

    half4 ink(half3 rgb, float g, float shown, float opaque) {
        float ga = g * strength;
        float alpha = max(opaque, ga);
        return half4(rgb * ga + backdrop * (alpha - ga), alpha) * half(shown);
    }

    float glyphIndex(float2 c, float4 sp, float2 origin, out float2 a) {
        float2 l = c - sp.xy;
        a = origin + l + 0.5;
        if (l.x < 0.0 || l.y < 0.0 || l.x >= sp.z || l.y >= sp.w) return 0.0;
        return floor(cells.eval(a).a * 255.0 + 0.5);
    }

    half4 tap(float2 q, float4 sp, float2 origin, float opaque) {
        float2 c = floor(q / cell);
        float2 a;
        float gi = glyphIndex(c, sp, origin, a);
        if (gi < 1.0) return half4(0.0);
        return ink(colors.eval(a).rgb, glyphAt(c, q - c * cell, gi), shownAt(a), opaque);
    }

    half4 over(half4 top, half4 under) {
        return top + under * (1.0 - top.a);
    }

    float maskByte(float2 q) {
        return floor(masks.eval(q).a * 255.0 + 0.5);
    }

    float maskAt(float2 q) {
        return maskByte(q) + 256.0 * maskByte(float2(q.x + maskWidth, q.y));
    }

    half4 heads(float2 p, float2 mq, half4 acc) {
        float m = maskAt(float2(mq.x + 2.0 * maskWidth, mq.y));
        for (int i = 0; i < $n; i++) {
            if (m < 0.5) break;
            float bit = mod(m, 2.0);
            m = floor(m * 0.5);
            float2 s = headState[i];
            if (bit > 0.5 && s.x > 0.0) {
                half4 h = tap(p, headSprite[i], headAtlas[i].xy, 1.0);
                if (s.y > 0.0) h = mix(h, tap(p, headSprite[i], headAtlas[i].zw, 1.0), half(s.y));
                acc = over(h * half(s.x), acc);
            }
        }
        return acc;
    }

    float veilAt(float x) {
        float t = x / veil.y;
        float v = t < 0.2 ? mix(0.55, 0.32, t / 0.2) : t < 0.4 ? mix(0.32, 0.12, (t - 0.2) / 0.2) : mix(0.12, 0.0, clamp((t - 0.4) / 0.22, 0.0, 1.0));
        return v * veil.x;
    }
"""

private fun bouquetShader(n: Int) = commonShader(n) + """
    uniform float4 stemSprite[$n];
    uniform float2 stemAtlas[$n];
    uniform float4 leaves;
    uniform float2 leavesAtlas;
    uniform float sparkle;
    uniform float sparkGlyph;
    uniform float3 sparkA;
    uniform float3 sparkB;

    half4 main(float2 p) {
        float2 c = floor(p / cell);
        float2 mq = c + 0.5;
        half4 acc = half4(0.0);
        float m = maskAt(mq);
        for (int i = 0; i < $n; i++) {
            if (m < 0.5) break;
            float bit = mod(m, 2.0);
            m = floor(m * 0.5);
            if (bit > 0.5) acc = over(tap(p, stemSprite[i], stemAtlas[i], 0.0), acc);
        }
        acc = over(tap(p, leaves, leavesAtlas, 0.0), acc);
        acc = heads(p, mq, acc);
        float seed = maskByte(float2(mq.x + 4.0 * maskWidth, mq.y));
        if (seed > 0.5 && sparkle > 0.0) {
            float a = sparkle * (0.5 + 0.5 * sin(tick * 0.12 * (1.0 + mod(seed, 5.0) * 0.3) + seed));
            if (a >= 0.05) {
                float k = sparkGlyph + mod(seed + floor(tick / (6.0 + mod(seed, 7.0))), 4.0);
                float2 f = p - c * cell;
                float g = glyphs.eval(float2(k * slot.x + 1.0 + f.x, 1.0 + f.y)).a * a * strength;
                half3 rgb = mod(seed, 2.0) < 0.5 ? sparkA : sparkB;
                acc = over(half4(rgb * g, g), acc);
            }
        }
        float v = veilAt(p.x);
        return half4(acc.rgb * (1.0 - v) + backdrop * v, acc.a * (1.0 - v) + v);
    }
"""

private fun grassShader(n: Int) = commonShader(n) + """
    uniform float4 grass;
    uniform float2 grassAtlas;
    uniform float4 wave;

    float gust(float t) {
        float k = floor(t / $GustSeconds);
        float tau = t - k * $GustSeconds;
        float strength = 0.65 + 0.35 * fract(sin(k * 12.9898) * 43758.5453);
        float g = tau < 1.4 ? (1.0 - cos(3.14159265 * tau / 1.4)) * 0.5 : exp(-(tau - 1.4) / 1.6) * cos(6.2831853 * (tau - 1.4) / 2.6);
        return 0.9 * strength * g;
    }

    half4 main(float2 p) {
        float y = p.y / cell.y;
        float u = clamp((grass.y + grass.w - y) / grass.w, 0.0, 1.0);
        float o = wave.x * wave.z * (0.25 * sin(6.2831853 * wave.y / 3.3 + p.x * 0.011) + 0.12 * sin(wave.y * 1.7 + p.x * 0.045) + gust(wave.y - 1.5 - 1.4 * p.x / veil.y)) * u * u;
        float oi = floor(o);
        float of = o - oi;
        float2 q = float2(p.x - oi, p.y);
        float2 c = floor(q / cell);
        float2 a;
        float gi = glyphIndex(c, grass, grassAtlas, a);
        half4 acc = half4(0.0);
        half3 rgb = half3(0.0);
        float shown = 0.0;
        if (gi >= 1.0) {
            rgb = colors.eval(a).rgb;
            shown = shownAt(a);
            acc = ink(rgb, glyphAt(c, q - c * cell, gi), shown, 1.0);
        }
        if (of > 0.0) {
            float2 q2 = float2(q.x - 1.0, q.y);
            // The left neighbour pixel usually lies in the same cell: reuse its index, colour and reveal.
            half4 r2 = floor(q2.x / cell.x) == c.x ? (gi >= 1.0 ? ink(rgb, glyphAt(c, q2 - c * cell, gi), shown, 1.0) : half4(0.0)) : tap(q2, grass, grassAtlas, 1.0);
            acc = mix(acc, r2, half(of));
        }
        acc = heads(p, floor(p / cell) + 0.5, acc);
        float v = veilAt(p.x);
        return half4(acc.rgb * (1.0 - v) + backdrop * (v * acc.a), acc.a);
    }
"""

private class Sprite(val gx: Int, val gy: Int, val w: Int, val h: Int, val ax: Int, val ay: Int)

private class Flower(val head: Sprite, val stages: Int, val perRow: Int, val stem: Sprite, val start: Float, val end: Float)

private class BouquetData(
    val cols: Int,
    val rows: Int,
    val atlasW: Int,
    val atlasH: Int,
    val glyphs: String,
    val leaves: Sprite,
    val grass: Sprite,
    val grassAmp: Float,
    val flowers: List<Flower>,
    val sparks: List<Pair<Int, Int>>,
    val cells: ByteArray,
    val rgb: ByteArray,
    val order: ByteArray,
)

private object BouquetSource {
    @Volatile private var data: BouquetData? = null

    private fun ByteBuffer.sprite() = Sprite(short.toInt(), short.toInt(), char.code, char.code, char.code, char.code)

    fun load(context: Context): BouquetData = data ?: synchronized(this) {
        data ?: InflaterInputStream(context.resources.openRawResource(R.raw.bouquet)).use { input ->
            val buffer = ByteBuffer.wrap(input.readBytes())
            val magic = ByteArray(4).also(buffer::get)
            check(String(magic) == "BQT3")
            val cols = buffer.char.code
            val rows = buffer.char.code
            val atlasW = buffer.char.code
            val atlasH = buffer.char.code
            val glyphs = String(ByteArray(buffer.get().toInt() and 0xFF).also(buffer::get), Charsets.US_ASCII)
            val leaves = buffer.sprite()
            val grass = buffer.sprite()
            val grassAmp = buffer.float
            val flowers = List(buffer.get().toInt() and 0xFF) {
                val head = buffer.sprite()
                val stages = buffer.get().toInt() and 0xFF
                val perRow = buffer.get().toInt() and 0xFF
                Flower(head, stages, perRow, buffer.sprite(), buffer.float, buffer.float).also {
                    // baseRow, attachRow and the flower wind parameters are no longer used.
                    buffer.position(buffer.position() + 6 * 4)
                }
            }
            val sparks = List(buffer.char.code) { buffer.char.code to buffer.char.code }
            val n = atlasW * atlasH
            BouquetData(cols, rows, atlasW, atlasH, glyphs, leaves, grass, grassAmp, flowers, sparks, ByteArray(n).also(buffer::get), ByteArray(n * 3).also(buffer::get), ByteArray(n).also(buffer::get))
        }.also { data = it }
    }
}

private class BouquetLayers(
    val bouquet: RuntimeShader,
    val grass: RuntimeShader,
    val bouquetPaint: Paint,
    val grassPaint: Paint,
    val flowers: List<Flower>,
    val headAtlas: FloatArray,
    val headState: FloatArray,
    val grassAmp: Float,
    val grassTop: Int,
    val width: Int,
    val height: Int,
) {
    fun updateHeads(p: Float) {
        for (i in flowers.indices) {
            val f = flowers[i]
            val stage = (-1f + f.stages * (p - f.start) / (f.end - f.start)).coerceAtMost(f.stages - 1f)
            val s0 = max(stage, 0f).toInt()
            val s1 = min(s0 + 1, f.stages - 1)
            val head = f.head
            headAtlas[4 * i] = (head.ax + s0 % f.perRow * head.w).toFloat()
            headAtlas[4 * i + 1] = (head.ay + s0 / f.perRow * head.h).toFloat()
            headAtlas[4 * i + 2] = (head.ax + s1 % f.perRow * head.w).toFloat()
            headAtlas[4 * i + 3] = (head.ay + s1 / f.perRow * head.h).toFloat()
            headState[2 * i] = (stage + 1f).coerceIn(0f, 1f)
            headState[2 * i + 1] = if (s1 > s0) max(stage, 0f) - s0 else 0f
        }
    }
}

private fun dayColor(r: Int, g: Int, b: Int): Int {
    val hsl = FloatArray(3)
    ColorUtils.RGBToHSL(r, g, b, hsl)
    hsl[1] = (hsl[1] * 1.5f).coerceAtMost(1f)
    hsl[2] = 0.12f + 0.4f * hsl[2]
    return ColorUtils.HSLToColor(hsl)
}

private fun smoothstep(e0: Float, e1: Float, x: Float): Float {
    val t = ((x - e0) / (e1 - e0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun Sprite.uniform() = floatArrayOf(gx.toFloat(), gy.toFloat(), w.toFloat(), h.toFloat())

private fun buildLayers(data: BouquetData, style: BouquetStyle, maxWidth: Int, maxHeight: Int, veil: Boolean): BouquetLayers {
    val n = data.flowers.size
    check(n <= 16)
    val cols = data.cols
    val rows = data.rows
    val cellW = min(maxWidth / cols.toFloat(), maxHeight / (rows * RowRatio))
    val width = if (cellW * cols < maxWidth) ceil(cellW * cols).toInt() else maxWidth
    val cellH = cellW * RowRatio
    val height = (rows * cellH).toInt().coerceAtLeast(1)
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 100f
        textSize = 100f * cellW / measureText("M")
    }
    val baseline = cellH / 2f - (textPaint.fontMetrics.ascent + textPaint.fontMetrics.descent) / 2f
    val slotW = ceil(cellW).toInt() + 2
    val slotH = ceil(cellH).toInt() + 2
    val glyphString = data.glyphs + SparkChars
    val glyphs = Bitmap.createBitmap(slotW * glyphString.length, slotH, Bitmap.Config.ALPHA_8)
    val glyphCanvas = android.graphics.Canvas(glyphs)
    glyphString.forEachIndexed { i, ch -> glyphCanvas.drawText(ch.toString(), i * slotW + 1f, 1f + baseline, textPaint) }

    val size = data.atlasW * data.atlasH
    val cellPixels = IntArray(size)
    val orderPixels = IntArray(size)
    val colorPixels = IntArray(size)
    for (i in 0 until size) {
        val code = data.cells[i].toInt() and 0xFF
        orderPixels[i] = (data.order[i].toInt() and 0xFF) shl 24
        if (code == 0) continue
        cellPixels[i] = code shl 24
        val r = data.rgb[i * 3].toInt() and 0xFF
        val g = data.rgb[i * 3 + 1].toInt() and 0xFF
        val b = data.rgb[i * 3 + 2].toInt() and 0xFF
        colorPixels[i] = if (style == BouquetStyle.NUIT) android.graphics.Color.rgb(r, g, b) else dayColor(r, g, b)
    }

    val stemBits = IntArray(cols * rows)
    val headBits = IntArray(cols * rows)
    fun mark(bits: IntArray, bit: Int, sprite: Sprite, ox: Int, oy: Int) {
        for (r in 0 until sprite.h) for (c in 0 until sprite.w) {
            val row = sprite.gy + r
            val col = sprite.gx + c
            if (row !in 0 until rows || col !in 0 until cols || data.cells[(oy + r) * data.atlasW + ox + c].toInt() == 0) continue
            bits[row * cols + col] = bits[row * cols + col] or bit
        }
    }
    data.flowers.forEachIndexed { i, f ->
        mark(stemBits, 1 shl i, f.stem, f.stem.ax, f.stem.ay)
        for (stage in 0 until f.stages) mark(headBits, 1 shl i, f.head, f.head.ax + stage % f.perRow * f.head.w, f.head.ay + stage / f.perRow * f.head.h)
    }
    val sparkSeeds = IntArray(cols * rows)
    data.sparks.forEachIndexed { i, (col, row) -> sparkSeeds[row * cols + col] = 1 + (i * 37 + col * 7 + row * 3) % 254 }
    val maskPixels = IntArray(5 * cols * rows)
    for (r in 0 until rows) for (c in 0 until cols) {
        val k = r * cols + c
        val bytes = intArrayOf(stemBits[k] and 0xFF, stemBits[k] shr 8, headBits[k] and 0xFF, headBits[k] shr 8, sparkSeeds[k])
        bytes.forEachIndexed { block, v -> maskPixels[r * 5 * cols + block * cols + c] = v shl 24 }
    }

    fun alphaBitmap(pixels: IntArray, w: Int = data.atlasW, h: Int = data.atlasH) = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8).apply { setPixels(pixels, 0, w, 0, 0, w, h) }
    fun nearest(bitmap: Bitmap) = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_NEAREST }
    val glyphShader = nearest(glyphs)
    val cellShader = nearest(alphaBitmap(cellPixels))
    val colorShader = nearest(Bitmap.createBitmap(colorPixels, data.atlasW, data.atlasH, Bitmap.Config.ARGB_8888))
    val orderShader = nearest(alphaBitmap(orderPixels))
    val maskShader = nearest(alphaBitmap(maskPixels, 5 * cols, rows))

    val headSprite = FloatArray(4 * n)
    val stemSprite = FloatArray(4 * n)
    val stemAtlas = FloatArray(2 * n)
    data.flowers.forEachIndexed { i, f ->
        f.head.uniform().copyInto(headSprite, 4 * i)
        f.stem.uniform().copyInto(stemSprite, 4 * i)
        stemAtlas[2 * i] = f.stem.ax.toFloat()
        stemAtlas[2 * i + 1] = f.stem.ay.toFloat()
    }
    fun RuntimeShader.common() = apply {
        setInputShader("glyphs", glyphShader)
        setInputShader("cells", cellShader)
        setInputShader("colors", colorShader)
        setInputShader("orders", orderShader)
        setInputShader("masks", maskShader)
        setFloatUniform("cell", cellW, cellH)
        setFloatUniform("slot", slotW.toFloat(), slotH.toFloat())
        setFloatUniform("maskWidth", cols.toFloat())
        setFloatUniform("headSprite", headSprite)
        setFloatUniform("strength", style.strength)
        setFloatUniform("backdrop", style.background.red, style.background.green, style.background.blue)
        setFloatUniform("veil", if (veil) 1f else 0f, width.toFloat())
    }
    fun RuntimeShader.color(name: String, argb: Int) =
        setFloatUniform(name, android.graphics.Color.red(argb) / 255f, android.graphics.Color.green(argb) / 255f, android.graphics.Color.blue(argb) / 255f)

    val (sparkA, sparkB) = if (style == BouquetStyle.NUIT) 0xFFFFF59D.toInt() to 0xFFFFFFFF.toInt() else 0xFFC98A00.toInt() to 0xFFC2185B.toInt()
    val bouquet = RuntimeShader(bouquetShader(n)).common().apply {
        setFloatUniform("stemSprite", stemSprite)
        setFloatUniform("stemAtlas", stemAtlas)
        setFloatUniform("leaves", data.leaves.uniform())
        setFloatUniform("leavesAtlas", data.leaves.ax.toFloat(), data.leaves.ay.toFloat())
        setFloatUniform("sparkGlyph", data.glyphs.length.toFloat())
        color("sparkA", sparkA)
        color("sparkB", sparkB)
    }
    val grass = RuntimeShader(grassShader(n)).common().apply {
        setFloatUniform("grass", data.grass.uniform())
        setFloatUniform("grassAtlas", data.grass.ax.toFloat(), data.grass.ay.toFloat())
    }
    return BouquetLayers(
        bouquet = bouquet,
        grass = grass,
        bouquetPaint = Paint().apply { shader = bouquet },
        grassPaint = Paint().apply { shader = grass },
        flowers = data.flowers,
        headAtlas = FloatArray(4 * n),
        headState = FloatArray(2 * n),
        grassAmp = data.grassAmp * cellW,
        grassTop = floor(data.grass.gy * cellH).toInt(),
        width = width,
        height = height,
    )
}

@Composable
fun Bouquet(
    style: BouquetStyle,
    progress: () -> Float,
    tick: () -> Int,
    modifier: Modifier = Modifier,
    wind: () -> Float = { 0f },
    veil: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val layers by produceState<BouquetLayers?>(null, width, height, style, veil) {
            value = withContext(Dispatchers.Default) { buildLayers(BouquetSource.load(context), style, width, height, veil) }
        }
        val current = layers ?: return@BoxWithConstraints
        val layerWidth = if (current.width < width) Modifier.width(with(density) { current.width.toDp() }) else Modifier.fillMaxWidth()
        Box(layerWidth.height(with(density) { current.height.toDp() }).align(Alignment.BottomEnd)) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val p = progress()
                current.updateHeads(p)
                current.bouquet.setFloatUniform("headAtlas", current.headAtlas)
                current.bouquet.setFloatUniform("headState", current.headState)
                current.bouquet.setFloatUniform("reveal", p)
                current.bouquet.setFloatUniform("tick", tick().toFloat())
                current.bouquet.setFloatUniform("sparkle", ((p - 0.85f) / 0.15f).coerceIn(0f, 1f))
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, current.bouquetPaint) }
            }
            Canvas(Modifier.fillMaxWidth().height(with(density) { (current.height - current.grassTop).toDp() }).align(Alignment.BottomCenter).graphicsLayer { }) {
                val p = progress()
                val w = wind()
                current.updateHeads(p)
                current.grass.setFloatUniform("headAtlas", current.headAtlas)
                current.grass.setFloatUniform("headState", current.headState)
                current.grass.setFloatUniform("reveal", p)
                current.grass.setFloatUniform("tick", tick().toFloat())
                current.grass.setFloatUniform("wave", current.grassAmp, w, smoothstep(0f, 3f, w), size.width)
                val top = current.height - size.height
                drawIntoCanvas {
                    val native = it.nativeCanvas
                    native.save()
                    native.translate(0f, -top)
                    native.drawRect(0f, top, size.width, top + size.height, current.grassPaint)
                    native.restore()
                }
            }
        }
    }
}

private class WakeState {
    var stoppedAt = 0L
}

@Composable
fun HomeBouquet(style: BouquetStyle, running: Boolean) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val growth = remember { Animatable(0f) }
    var tick by remember { mutableIntStateOf(0) }
    var windClock by remember { mutableFloatStateOf(0f) }
    val wake = remember { WakeState() }
    var shown by remember { mutableStateOf(style) }

    DisposableEffect(context, lifecycle) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                // Locking from home stops the activity ~0.1 s before SCREEN_OFF.
                val homeInFront = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                    SystemClock.elapsedRealtime() - wake.stoppedAt < 1000
                if (homeInFront) scope.launch {
                    growth.snapTo(0f)
                    windClock = 0f
                }
            }
        }
        ContextCompat.registerReceiver(context, receiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) wake.stoppedAt = SystemClock.elapsedRealtime()
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            context.unregisterReceiver(receiver)
        }
    }

    LaunchedEffect(style) {
        if (style != shown) {
            shown = style
            growth.snapTo(0f)
            windClock = 0f
        }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        launch {
            while (true) {
                delay(ShimmerMillis)
                withFrameNanos { }
                tick++
            }
        }
        launch {
            if (growth.value < 1f) growth.animateTo(1f, tween(((1f - growth.value) * GrowMillis).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
        launch {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L && growth.value >= 1f) windClock += ((now - last) / 1e9f).coerceAtMost(0.1f)
                    last = now
                }
                delay(WindFrameMillis)
            }
        }
    }

    // Opaque cells and the veil are painted in style.background; the system wallpaper can be dimmed (e.g. Honor dark mode), so paint it ourselves.
    Bouquet(style, progress = { growth.value }, tick = { tick }, wind = { windClock }, modifier = Modifier.fillMaxSize().background(style.background))
}
