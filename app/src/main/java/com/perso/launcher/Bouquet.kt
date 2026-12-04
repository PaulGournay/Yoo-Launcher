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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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
import kotlin.math.sin

enum class BouquetStyle(val label: String, val background: Color, val strength: Float) {
    NUIT("Nuit", Color(0xFF000000), 0.8f),
    JOUR("Jour", Color(0xFFF3EEE3), 0.85f),
}

private const val GrowMillis = 3000
private const val ShimmerMillis = 120L
private const val RowRatio = 1.25f
private const val Ramp = ":=+*oxae%#&$8@"

private val BouquetShader = """
    uniform shader glyphs;
    uniform shader alts;
    uniform shader colors;
    uniform shader orders;
    uniform float2 cell;
    uniform float progress;
    uniform float tick;
    uniform float strength;

    half4 main(float2 p) {
        float2 c = floor(p / cell);
        float2 q = c + 0.5;
        float o = orders.eval(q).a;
        float a = clamp((progress - o) * 30.0, 0.0, 1.0);
        float period = 4.0 + mod(c.x * 7.0 + c.y * 3.0, 9.0);
        float h = fract(sin(dot(c, float2(12.9898, 78.233)) + floor(tick / period) * 0.618) * 43758.5453);
        float g = mix(glyphs.eval(p).a, alts.eval(p).a, step(h, 0.08));
        half3 rgb = colors.eval(q).rgb;
        return half4(rgb, 1.0) * half(g * a * strength);
    }
"""

private class BouquetGrid(val cols: Int, val rows: Int, val chars: ByteArray, val rgb: ByteArray, val order: ByteArray)

private object BouquetSource {
    @Volatile private var grid: BouquetGrid? = null

    fun load(context: Context): BouquetGrid = grid ?: synchronized(this) {
        grid ?: InflaterInputStream(context.resources.openRawResource(R.raw.bouquet)).use { input ->
            val buffer = ByteBuffer.wrap(input.readBytes())
            val magic = ByteArray(4).also(buffer::get)
            check(String(magic) == "BQT1")
            val cols = buffer.short.toInt()
            val rows = buffer.short.toInt()
            val n = cols * rows
            BouquetGrid(cols, rows, ByteArray(n).also(buffer::get), ByteArray(n * 3).also(buffer::get), ByteArray(n).also(buffer::get))
        }.also { grid = it }
    }
}

private class Spark(val x: Float, val y: Float, val seed: Int)

private class BouquetLayers(val shader: RuntimeShader, val sparks: List<Spark>, val paint: Paint, val height: Float)

private fun dayColor(r: Int, g: Int, b: Int): Int {
    val hsl = FloatArray(3)
    ColorUtils.RGBToHSL(r, g, b, hsl)
    hsl[1] = (hsl[1] * 1.5f).coerceAtMost(1f)
    hsl[2] = 0.12f + 0.4f * hsl[2]
    return ColorUtils.HSLToColor(hsl)
}

private fun buildLayers(grid: BouquetGrid, style: BouquetStyle, width: Int): BouquetLayers {
    val cols = grid.cols
    val rows = grid.rows
    val cellW = width / cols.toFloat()
    val cellH = cellW * RowRatio
    val height = (rows * cellH).toInt().coerceAtLeast(1)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 100f
        textSize = 100f * cellW / measureText("M")
    }
    val baseline = cellH / 2f - (paint.fontMetrics.ascent + paint.fontMetrics.descent) / 2f
    val glyphs = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8)
    val alts = Bitmap.createBitmap(width, height, Bitmap.Config.ALPHA_8)
    val glyphCanvas = android.graphics.Canvas(glyphs)
    val altCanvas = android.graphics.Canvas(alts)
    val colorPixels = IntArray(cols * rows)
    val orderPixels = IntArray(cols * rows)
    val text = CharArray(1)
    for (i in 0 until cols * rows) {
        val code = grid.chars[i].toInt() and 0xFF
        if (code == 0) continue
        val col = i % cols
        val row = i / cols
        val r = grid.rgb[i * 3].toInt() and 0xFF
        val g = grid.rgb[i * 3 + 1].toInt() and 0xFF
        val b = grid.rgb[i * 3 + 2].toInt() and 0xFF
        colorPixels[i] = if (style == BouquetStyle.NUIT) android.graphics.Color.rgb(r, g, b) else dayColor(r, g, b)
        orderPixels[i] = (grid.order[i].toInt() and 0xFF) shl 24
        val x = col * cellW
        val y = row * cellH + baseline
        val ch = code.toChar()
        text[0] = ch
        glyphCanvas.drawText(text, 0, 1, x, y, paint)
        val k = Ramp.indexOf(ch)
        text[0] = if (k < 0) ch else Ramp[(k + if ((i * 31 + 7) % 2 == 0) 1 else Ramp.length - 1) % Ramp.length]
        altCanvas.drawText(text, 0, 1, x, y, paint)
    }
    val colors = Bitmap.createBitmap(colorPixels, cols, rows, Bitmap.Config.ARGB_8888)
    val orders = Bitmap.createBitmap(cols, rows, Bitmap.Config.ALPHA_8).apply { setPixels(orderPixels, 0, cols, 0, 0, cols, rows) }
    fun nearest(bitmap: Bitmap) = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_NEAREST }
    val shader = RuntimeShader(BouquetShader).apply {
        setInputShader("glyphs", nearest(glyphs))
        setInputShader("alts", nearest(alts))
        setInputShader("colors", nearest(colors))
        setInputShader("orders", nearest(orders))
        setFloatUniform("cell", cellW, cellH)
        setFloatUniform("strength", style.strength)
    }
    val random = java.util.Random(17)
    val sparks = buildList {
        var tries = 0
        while (size < 70 && tries < 4000) {
            tries++
            val col = random.nextInt(cols)
            val row = random.nextInt((rows * 0.8f).toInt())
            if (grid.chars[row * cols + col].toInt() != 0) continue
            val near = (-4..4).any { dy -> (-6..6).any { dx ->
                val c = col + dx
                val r = row + dy
                c in 0 until cols && r in 0 until rows && (grid.order[r * cols + c].toInt() and 0xFF) > 140
            } }
            if (near) add(Spark(col * cellW, row * cellH + baseline, random.nextInt(1 shl 16)))
        }
    }
    return BouquetLayers(shader, sparks, paint, height.toFloat())
}

@Composable
fun Bouquet(style: BouquetStyle, progress: () -> Float, tick: () -> Int, modifier: Modifier = Modifier, veil: Boolean = true) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val layers by produceState<BouquetLayers?>(null, width, style) {
            value = withContext(Dispatchers.Default) { buildLayers(BouquetSource.load(context), style, width) }
        }
        val current = layers ?: return@BoxWithConstraints
        val brush = remember(current) { ShaderBrush(current.shader) }
        val sparkColors = if (style == BouquetStyle.NUIT) intArrayOf(0xFFFFF59D.toInt(), 0xFFFFFFFF.toInt()) else intArrayOf(0xFFC98A00.toInt(), 0xFFC2185B.toInt())
        val sparkChars = charArrayOf('.', '*', '+', '\'')
        val glyph = remember { CharArray(1) }
        Box(Modifier.fillMaxWidth().height(with(density) { current.height.toDp() }).align(Alignment.BottomCenter)) {
            Canvas(Modifier.fillMaxWidth().height(with(density) { current.height.toDp() })) {
                val p = progress()
                val t = tick()
                current.shader.setFloatUniform("progress", p * 1.05f)
                current.shader.setFloatUniform("tick", t.toFloat())
                drawRect(brush)
                val sparkle = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
                if (sparkle > 0f) {
                    drawIntoCanvas { canvas ->
                        val paint = current.paint
                        for (s in current.sparks) {
                            val a = sparkle * (0.5f + 0.5f * sin(t * 0.12f * (1f + (s.seed % 5) * 0.3f) + s.seed))
                            if (a < 0.05f) continue
                            paint.color = sparkColors[s.seed % 2]
                            paint.alpha = (a * 255f * style.strength).toInt()
                            glyph[0] = sparkChars[(s.seed + t / (6 + s.seed % 7)) % sparkChars.size]
                            canvas.nativeCanvas.drawText(glyph, 0, 1, s.x, s.y, paint)
                        }
                    }
                }
                if (veil) {
                    val bg = style.background
                    drawRect(
                        Brush.horizontalGradient(
                            0f to bg.copy(alpha = 0.55f),
                            0.2f to bg.copy(alpha = 0.32f),
                            0.4f to bg.copy(alpha = 0.12f),
                            0.62f to bg.copy(alpha = 0f),
                        ),
                    )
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
    val wake = remember { WakeState() }
    var shown by remember { mutableStateOf(style) }

    DisposableEffect(context, lifecycle) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                // Locking from home stops the activity ~0.1 s before SCREEN_OFF.
                val homeInFront = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED) ||
                    SystemClock.elapsedRealtime() - wake.stoppedAt < 1000
                if (homeInFront) scope.launch { growth.snapTo(0f) }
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
    }

    Bouquet(style, progress = { growth.value }, tick = { tick }, modifier = Modifier.fillMaxSize())
}
