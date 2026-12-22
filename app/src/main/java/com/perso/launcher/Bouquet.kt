package com.perso.launcher

import kotlinx.coroutines.NonCancellable
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.derivedStateOf
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.snapshotFlow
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import java.util.zip.InflaterInputStream
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class BouquetStyle(val label: String, val background: Color, val strength: Float, val tone: FloatArray, val toneMix: FloatArray) {
    NUIT("Nuit", Color(0xFF000000), 0.8f, floatArrayOf(0.62f, 0.44f, 0.27f, 0.12f), floatArrayOf(0.6f, 1.18f, 0.55f, 0.9f)),
    JOUR("Jour", Color(0xFFFFFFFF), 1f, floatArrayOf(0.52f, 0.37f, 0.22f, 0.15f), floatArrayOf(0.8f, 1f, 0.8f, 0.5f)),
}

/** Façons de planter le jardin, pour les ranger dans le menu. */
enum class GardenKind(val label: String) { MASSIFS("Massifs"), PRAIRIES("Prairies"), DECORS("Décors"), BOUQUETS("Bouquets") }

/** Les fleurs du jardin : un fichier par bouquet, écrit par tools/bouquet, et une vignette de jour et de nuit pour le choix. */
enum class Flowers(val label: String, val res: Int, val night: Int, val day: Int, val kind: GardenKind = GardenKind.BOUQUETS) {
    LYS("Lys", R.raw.bouquet, R.drawable.flower_lys_night, R.drawable.flower_lys_day),
    ROSES("Roses", R.raw.bouquet_roses, R.drawable.flower_roses_night, R.drawable.flower_roses_day),
    TOURNESOLS("Tournesols", R.raw.bouquet_tournesols, R.drawable.flower_tournesols_night, R.drawable.flower_tournesols_day),
    COQUELICOTS("Coquelicots", R.raw.bouquet_coquelicots, R.drawable.flower_coquelicots_night, R.drawable.flower_coquelicots_day),
    TULIPES("Tulipes", R.raw.bouquet_tulipes, R.drawable.flower_tulipes_night, R.drawable.flower_tulipes_day),
    MARGUERITES("Marguerites", R.raw.bouquet_marguerites, R.drawable.flower_marguerites_night, R.drawable.flower_marguerites_day),
    DAHLIAS("Dahlias", R.raw.bouquet_dahlias, R.drawable.flower_dahlias_night, R.drawable.flower_dahlias_day),
    CURE("Jardin de curé", R.raw.bouquet_cure, R.drawable.flower_cure_night, R.drawable.flower_cure_day, GardenKind.MASSIFS),
    AVRIL("Avril", R.raw.bouquet_avril, R.drawable.flower_avril_night, R.drawable.flower_avril_day, GardenKind.MASSIFS),
    FIN_ETE("Fin d'été", R.raw.bouquet_ete, R.drawable.flower_ete_night, R.drawable.flower_ete_day, GardenKind.MASSIFS),
    BLANC("Jardin blanc", R.raw.bouquet_blanc, R.drawable.flower_blanc_night, R.drawable.flower_blanc_day, GardenKind.MASSIFS),
    CHAMP("Bord de champ", R.raw.bouquet_champ, R.drawable.flower_champ_night, R.drawable.flower_champ_day, GardenKind.PRAIRIES),
    PASTEL("Prairie pastel", R.raw.bouquet_pastel, R.drawable.flower_pastel_night, R.drawable.flower_pastel_day, GardenKind.PRAIRIES),
    MURET("Muret fleuri", R.raw.bouquet_muret, R.drawable.flower_muret_night, R.drawable.flower_muret_day, GardenKind.DECORS),
    TERRASSE("Terrasse", R.raw.bouquet_terrasse, R.drawable.flower_terrasse_night, R.drawable.flower_terrasse_day, GardenKind.DECORS),
}

private const val GrowMillis = 3000
private const val ShimmerMillis = 120L
// Une seule boucle cadence le vent et le scintillement : 66 ms + attente de la vsync ≈ 12 images/s, assez pour un
// balancement lent ; divise par ~3 le travail du RenderThread (shaders AGSL plein écran) par rapport aux 25 ms d'avant.
private const val FrameMillis = 66L
// Sans toucher ni retour sur l'accueil pendant ce délai, le bouquet se fige pour laisser le GPU au repos.
private const val RestMillis = 10_000L
private const val RowRatio = 1.25f
private const val RampSize = 14
private const val GustSeconds = 9f
private const val SparkChars = ".*+'"
private const val PetalCount = 24
private const val PetalFallSeconds = 1.6f
private const val PetalFadeSeconds = 0.4f
private const val WiltMillis = 2000
private const val DemoWiltMillis = 2600
private const val DemoHoldMillis = 800L
private const val DemoBackMillis = 2500
private const val DayDemoMillis = 12_000
private const val FlowerMoveHours = 1.5f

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
    uniform float4 headRot[$n];
    uniform float2 headMove[$n];
    uniform float4 headBox[$n];
    uniform float4 wilt;
    uniform float4 tone;
    uniform float4 toneMix;
    uniform float4 petal[$PetalCount];
    uniform float4 petalRgb[$PetalCount];

    half3 fade(half3 rgb, float k) {
        float3 c = float3(rgb);
        float l = dot(c, float3(0.299, 0.587, 0.114));
        c = l + (c - l) * ((1.0 + toneMix.x) * (1.0 - k) + 0.35 * k);
        c *= toneMix.y * (1.0 - k) + k;
        c = mix(c, tone.rgb * (toneMix.z + toneMix.w * l), smoothstep(0.25, 1.0, k));
        c = mix(c, backdrop, tone.a * k);
        return half3(clamp(c, 0.0, 1.0));
    }

    float glyphAt(float2 c, float2 f, float gi) {
        float period = 4.0 + mod(c.x * 7.0 + c.y * 3.0, 9.0);
        float h = fract(sin(dot(c, float2(12.9898, 78.233)) + floor(tick / period) * 0.618) * 43758.5453);
        float k = gi - 1.0;
        if (h < 0.08 && k < $RampSize.0) {
            k = clamp(k + (mod(c.x + c.y, 2.0) == 0.0 ? 1.0 : -1.0), 0.0, ${RampSize - 1}.0);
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

    half4 tap(float2 q, float4 sp, float2 origin, float opaque, float k) {
        float2 c = floor(q / cell);
        float2 a;
        float gi = glyphIndex(c, sp, origin, a);
        if (gi < 1.0) return half4(0.0);
        return ink(fade(colors.eval(a).rgb, k), glyphAt(c, q - c * cell, gi), shownAt(a), opaque);
    }

    half4 headTap(float2 src, float2 c, float2 f, float4 sp, float2 origin) {
        float2 a;
        float gi = glyphIndex(src, sp, origin, a);
        if (gi < 1.0) return half4(0.0);
        return ink(fade(colors.eval(a).rgb, wilt.x), glyphAt(c, f, gi), shownAt(a), 1.0);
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
        if (wilt.z > 0.5) {
            float2 c = floor(p / cell);
            float2 d = (c + 0.5) * cell;
            float2 f = p - c * cell;
            for (int i = 0; i < $n; i++) {
                float2 s = headState[i];
                float4 b = headBox[i];
                if (s.x > 0.0 && p.x >= b.x && p.y >= b.y && p.x < b.z && p.y < b.w) {
                    float4 r = headRot[i];
                    float2 src = floor((float2(r.x * d.x + r.y * d.y, r.z * d.x + r.w * d.y) + headMove[i]) / cell);
                    if (fract(sin(dot(src, float2(12.9898, 78.233)) + float(i) * 7.0) * 43758.5453) >= wilt.y) {
                        half4 h = headTap(src, c, f, headSprite[i], headAtlas[i].xy);
                        if (s.y > 0.0) h = mix(h, headTap(src, c, f, headSprite[i], headAtlas[i].zw), half(s.y));
                        acc = over(h * half(s.x), acc);
                    }
                }
            }
            return acc;
        }
        float m = maskAt(float2(mq.x + 2.0 * maskWidth, mq.y));
        for (int i = 0; i < $n; i++) {
            if (m < 0.5) break;
            float bit = mod(m, 2.0);
            m = floor(m * 0.5);
            float2 s = headState[i];
            if (bit > 0.5 && s.x > 0.0) {
                half4 h = tap(p, headSprite[i], headAtlas[i].xy, 1.0, wilt.x);
                if (s.y > 0.0) h = mix(h, tap(p, headSprite[i], headAtlas[i].zw, 1.0, wilt.x), half(s.y));
                acc = over(h * half(s.x), acc);
            }
        }
        return acc;
    }

    half4 petals(float2 p, half4 acc) {
        float2 c = floor(p / cell);
        for (int k = 0; k < $PetalCount; k++) {
            float4 q = petal[k];
            if (q.z <= 0.0) break;
            float dx = c.x - q.x;
            if (c.y == q.y && dx >= 0.0 && dx < 2.0) {
                float4 r = petalRgb[k];
                float2 f = p - c * cell;
                float g = glyphs.eval(float2((dx < 1.0 ? mod(q.w, 64.0) : floor(q.w / 64.0)) * slot.x + 1.0 + f.x, 1.0 + f.y)).a * strength * q.z;
                acc = over(half4(fade(half3(r.rgb), wilt.x * 0.6) * g, g), acc);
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
    uniform float stone[$n];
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
            // Le décor (muret) reste en retrait et ne fane pas ; chaque plante cache ce qui est derrière elle.
            if (bit > 0.5) acc = over(tap(p, stemSprite[i], stemAtlas[i], 1.0, wilt.w * (1.0 - stone[i])) * half(1.0 - 0.45 * stone[i]), acc);
        }
        acc = over(tap(p, leaves, leavesAtlas, 1.0, wilt.w), acc);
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
        acc = petals(p, acc);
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
            rgb = fade(colors.eval(a).rgb, wilt.w * 0.6);
            shown = shownAt(a);
            acc = ink(rgb, glyphAt(c, q - c * cell, gi), shown, 1.0);
        }
        if (of > 0.0) {
            float2 q2 = float2(q.x - 1.0, q.y);
            // The left neighbour pixel usually lies in the same cell: reuse its index, colour and reveal.
            half4 r2 = floor(q2.x / cell.x) == c.x ? (gi >= 1.0 ? ink(rgb, glyphAt(c, q2 - c * cell, gi), shown, 1.0) : half4(0.0)) : tap(q2, grass, grassAtlas, 1.0, wilt.w * 0.6);
            acc = mix(acc, r2, half(of));
        }
        acc = heads(p, floor(p / cell) + 0.5, acc);
        acc = petals(p, acc);
        float v = veilAt(p.x);
        return half4(acc.rgb * (1.0 - v) + backdrop * (v * acc.a), acc.a);
    }
"""

private class Sprite(val gx: Int, val gy: Int, val w: Int, val h: Int, val ax: Int, val ay: Int)

private class Flower(val head: Sprite, val stages: Int, val perRow: Int, val stem: Sprite, val start: Float, val end: Float, val droop: Float, val opens: Float, val closes: Float, val shut: Float, val decor: Boolean) {
    /** Part d'ouverture à l'heure [hour] ; NaN : horloge de fleurs coupée. */
    fun openAt(hour: Float): Float {
        if (hour.isNaN() || shut >= 1f) return 1f
        val length = (closes - opens).mod(24f)
        val since = (hour - opens).mod(24f)
        val open = if (since >= length) 0f else smoothstep(0f, FlowerMoveHours, since) * (1f - smoothstep(length - FlowerMoveHours, length, since))
        return shut + (1f - shut) * open
    }
}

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
    // Plusieurs Mo par bouquet : seul le dernier est retenu à coup sûr, les autres tant que la mémoire le permet.
    private var last: BouquetData? = null
    private val loaded = java.util.EnumMap<Flowers, java.lang.ref.SoftReference<BouquetData>>(Flowers::class.java)

    private fun ByteBuffer.sprite() = Sprite(short.toInt(), short.toInt(), char.code, char.code, char.code, char.code)

    fun load(context: Context, kind: Flowers): BouquetData = synchronized(this) {
        loaded[kind]?.get() ?: InflaterInputStream(context.resources.openRawResource(kind.res)).use { input ->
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
                Flower(head, stages, perRow, buffer.sprite(), buffer.float, buffer.float, buffer.float, buffer.float, buffer.float, buffer.float, buffer.float > 0f).also {
                    buffer.position(buffer.position() + 4)
                }
            }
            val sparks = List(buffer.char.code) { buffer.char.code to buffer.char.code }
            val n = atlasW * atlasH
            BouquetData(cols, rows, atlasW, atlasH, glyphs, leaves, grass, grassAmp, flowers, sparks, ByteArray(n).also(buffer::get), ByteArray(n * 3).also(buffer::get), ByteArray(n).also(buffer::get))
        }.also { loaded[kind] = java.lang.ref.SoftReference(it) }.also { last = it }
    }
}

private class Droop(val x: Float, val y: Float, val side: Float, val angle: Float, val squash: Float, val sink: Float, val start: Float, val box: FloatArray)

private class Petal(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val phase: Float)

private fun hash(x: Float): Float {
    val v = kotlin.math.sin(x * 12.9898f) * 43758.5453f
    return v - floor(v)
}

private fun petalThreshold(k: Int) = 0.35f + 0.6f * (k * 7 % PetalCount) / PetalCount

private class PetalFalls(level: Float) {
    val fall = FloatArray(PetalCount)
    val shown = FloatArray(PetalCount)
    var frame by mutableIntStateOf(0)

    init {
        settle(level)
    }

    fun settle(level: Float) {
        for (k in 0 until PetalCount) {
            val down = if (level >= petalThreshold(k)) 1f else 0f
            fall[k] = down
            shown[k] = down
        }
        frame++
    }

    fun step(level: Float, dt: Float): Boolean {
        var moving = false
        for (k in 0 until PetalCount) {
            if (level >= petalThreshold(k)) {
                shown[k] = 1f
                if (fall[k] < 1f) {
                    fall[k] = min(1f, fall[k] + dt / PetalFallSeconds)
                    moving = true
                }
            } else if (shown[k] > 0f) {
                shown[k] = max(0f, shown[k] - dt / PetalFadeSeconds)
                if (shown[k] == 0f) fall[k] = 0f
                moving = true
            }
        }
        if (moving) frame++
        return moving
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
    val cellW: Float,
    val cellH: Float,
    val droops: List<Droop>,
    val petals: List<Petal>,
    val petalGlyphs: IntArray,
) {
    val headRot = FloatArray(4 * flowers.size)
    val headMove = FloatArray(2 * flowers.size)
    val headBox = FloatArray(4 * flowers.size)
    val petal = FloatArray(4 * PetalCount)
    val wilt = FloatArray(4)

    fun updateWilt(level: Float, growth: Float, falls: PetalFalls) {
        val gate = smoothstep(0.85f, 1f, growth)
        var drooping = false
        for (i in droops.indices) {
            val d = droops[i]
            val t = smoothstep(d.start, d.start + 0.55f, level) * gate
            if (t > 0f) drooping = true
            val th = d.side * d.angle * t
            val sy = 1f - d.squash * t
            val c = kotlin.math.cos(th)
            val s = kotlin.math.sin(th)
            val ox = d.x + d.side * 1.5f * cellW * t
            val oy = d.y + d.sink * t
            val m10 = -s / sy
            val m11 = c / sy
            headRot[4 * i] = c
            headRot[4 * i + 1] = s
            headRot[4 * i + 2] = m10
            headRot[4 * i + 3] = m11
            headMove[2 * i] = d.x - (c * ox + s * oy)
            headMove[2 * i + 1] = d.y - (m10 * ox + m11 * oy)
            var x0 = Float.MAX_VALUE
            var y0 = Float.MAX_VALUE
            var x1 = -Float.MAX_VALUE
            var y1 = -Float.MAX_VALUE
            for (corner in 0 until 4) {
                val dx = d.box[corner % 2 * 2] - d.x
                val dy = (d.box[1 + corner / 2 * 2] - d.y) * sy
                val px = ox + c * dx - s * dy
                val py = oy + s * dx + c * dy
                x0 = min(x0, px); x1 = max(x1, px); y0 = min(y0, py); y1 = max(y1, py)
            }
            headBox[4 * i] = x0 - cellW
            headBox[4 * i + 1] = y0 - cellH
            headBox[4 * i + 2] = x1 + cellW
            headBox[4 * i + 3] = y1 + cellH
        }
        wilt[0] = level
        wilt[1] = 0.3f * smoothstep(0.55f, 1f, level)
        wilt[2] = if (drooping) 1f else 0f
        wilt[3] = 0.8f * level
        petal.fill(0f)
        var slot = 0
        val alpha = smoothstep(0.9f, 1f, growth)
        if (alpha > 0f) for (k in 0 until PetalCount) {
            if (falls.shown[k] <= 0f) continue
            val p = petals[k]
            val f = falls.fall[k]
            val x = p.x0 + (p.x1 - p.x0) * f + 2.5f * kotlin.math.sin(f * 9.4f + p.phase) * kotlin.math.sin(Math.PI.toFloat() * f)
            val y = p.y0 + (p.y1 - p.y0) * Math.pow(f.toDouble(), 1.6).toFloat()
            val row = floor(y)
            petal[4 * slot] = floor(x)
            petal[4 * slot + 1] = row
            petal[4 * slot + 2] = falls.shown[k] * alpha
            petal[4 * slot + 3] = (if (f >= 1f) petalGlyphs[0] else petalGlyphs[1 + Math.floorMod(row.toInt(), 4)]).toFloat()
            slot++
        }
    }

    fun applyWilt(shader: RuntimeShader, toneMix: FloatArray) {
        shader.setFloatUniform("toneMix", toneMix)
        shader.setFloatUniform("headRot", headRot)
        shader.setFloatUniform("headMove", headMove)
        shader.setFloatUniform("headBox", headBox)
        shader.setFloatUniform("wilt", wilt)
        shader.setFloatUniform("petal", petal)
    }

    fun updateHeads(p: Float, hour: Float) {
        for (i in flowers.indices) {
            val f = flowers[i]
            val stage = (-1f + f.stages * (p - f.start) / (f.end - f.start)).coerceAtMost((f.stages - 1f) * f.openAt(hour))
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
    // Un blanc cassé a une forte saturation HSL : sans ce frein, il deviendrait jaune fluo une fois assombri.
    hsl[1] = (hsl[1] * 1.5f).coerceAtMost(1f) * (1f - 0.65f * smoothstep(0.72f, 0.95f, hsl[2]))
    // Les pétales blancs restent pâles sur le fond blanc : seuls leurs creux se dessinent en gris.
    val white = smoothstep(0.6f, 0.92f, hsl[2]) * (1f - (maxOf(r, g, b) - minOf(r, g, b)) / 70f).coerceAtLeast(0f)
    hsl[2] = 0.12f + 0.4f * hsl[2] + 0.24f * white
    return ColorUtils.HSLToColor(hsl)
}

/** Sur fond blanc, l'encre fait l'ombre : les creux prennent les caractères denses, les parties éclairées les plus légers. */
private fun dayCode(code: Int) = if (code > RampSize) code else RampSize - (code - 1) * 7 / (RampSize - 1)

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
        cellPixels[i] = (if (style == BouquetStyle.NUIT) code else dayCode(code)) shl 24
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
    val maxStages = data.flowers.maxOf { it.stages }
    val droops = data.flowers.mapIndexed { i, f ->
        val stem = f.stem
        var topX = 0f
        var topY = 0f
        for (r in 0 until stem.h) {
            var sum = 0
            var count = 0
            for (c in 0 until stem.w) if (data.cells[(stem.ay + r) * data.atlasW + stem.ax + c].toInt() != 0) { sum += c; count++ }
            if (count > 0) {
                topX = stem.gx + sum.toFloat() / count + 0.5f
                topY = stem.gy + r + 0.5f
                break
            }
        }
        val bud = f.stages < maxStages
        val head = f.head
        Droop(
            x = topX * cellW,
            y = topY * cellH,
            side = if (topX < cols * 0.6f) -1f else 1f,
            angle = Math.toRadians((((if (bud) 95f else 28f) + 25f * hash(i + 1.3f)) * f.droop).toDouble()).toFloat(),
            squash = if (bud) 0f else 0.42f * f.droop,
            sink = (if (bud) 1.5f else 0.22f * head.h * f.droop) * cellH,
            start = 0.12f + 0.3f * hash(i + 7.1f),
            box = floatArrayOf(head.gx * cellW, head.gy * cellH, (head.gx + head.w) * cellW, (head.gy + head.h) * cellH),
        )
    }
    val big = data.flowers.indices.filter { data.flowers[it].stages == maxStages }
    fun headColor(f: Flower): FloatArray {
        val stage = f.stages - 1
        val ox = f.head.ax + stage % f.perRow * f.head.w
        val oy = f.head.ay + stage / f.perRow * f.head.h
        val picked = ArrayList<Int>()
        for (r in 0 until f.head.h) for (c in 0 until f.head.w) {
            val k = (oy + r) * data.atlasW + ox + c
            if (data.cells[k].toInt() != 0) picked.add(colorPixels[k])
        }
        fun sat(argb: Int) = maxOf(android.graphics.Color.red(argb), android.graphics.Color.green(argb), android.graphics.Color.blue(argb)) -
            minOf(android.graphics.Color.red(argb), android.graphics.Color.green(argb), android.graphics.Color.blue(argb))
        val mean = picked.sumOf(::sat).toFloat() / picked.size
        val vivid = picked.filter { sat(it) >= mean }
        return floatArrayOf(
            vivid.sumOf { android.graphics.Color.red(it) } / 255f / vivid.size,
            vivid.sumOf { android.graphics.Color.green(it) } / 255f / vivid.size,
            vivid.sumOf { android.graphics.Color.blue(it) } / 255f / vivid.size,
            0f,
        )
    }
    val headColors = big.associateWith { headColor(data.flowers[it]) }
    fun r(k: Int, j: Int) = hash(k * 13.7f + j * 3.1f)
    val petalRgb = FloatArray(4 * PetalCount)
    val petals = List(PetalCount) { k ->
        val i = big[k % big.size]
        headColors.getValue(i).copyInto(petalRgb, 4 * k)
        val head = data.flowers[i].head
        val x0 = head.gx + head.w * (0.3f + 0.4f * r(k, 1))
        val y0 = head.gy + head.h * (0.25f + 0.4f * r(k, 2))
        Petal(x0, y0, (x0 + 16f * r(k, 3) - 8f).coerceIn(1f, cols - 3f), rows - 2f - floor(12f * r(k, 4)), 6.28f * r(k, 5))
    }
    fun pair(a: Char, b: Char) = glyphString.indexOf(a) + 64 * glyphString.indexOf(b)
    val petalGlyphs = intArrayOf(pair('@', '%'), pair('(', ')'), pair('/', '\\'), pair('-', '-'), pair('\\', '/'))
    fun RuntimeShader.wiltStatic() = apply {
        setFloatUniform("tone", style.tone)
        setFloatUniform("petalRgb", petalRgb)
    }

    val bouquet = RuntimeShader(bouquetShader(n)).common().apply {
        setFloatUniform("stemSprite", stemSprite)
        setFloatUniform("stemAtlas", stemAtlas)
        setFloatUniform("stone", FloatArray(n) { if (data.flowers[it].decor && data.flowers[it].stages == 1) 1f else 0f })
        setFloatUniform("leaves", data.leaves.uniform())
        setFloatUniform("leavesAtlas", data.leaves.ax.toFloat(), data.leaves.ay.toFloat())
        setFloatUniform("sparkGlyph", data.glyphs.length.toFloat())
        color("sparkA", sparkA)
        color("sparkB", sparkB)
    }.wiltStatic()
    val grass = RuntimeShader(grassShader(n)).common().apply {
        setFloatUniform("grass", data.grass.uniform())
        setFloatUniform("grassAtlas", data.grass.ax.toFloat(), data.grass.ay.toFloat())
    }.wiltStatic()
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
        cellW = cellW,
        cellH = cellH,
        droops = droops,
        petals = petals,
        petalGlyphs = petalGlyphs,
    )
}

@Composable
fun Bouquet(style: BouquetStyle, kind: Flowers, progress: () -> Float, tick: () -> Int, vivid: Boolean, modifier: Modifier = Modifier, wilt: Float = 0f, hour: Float = Float.NaN) {
    val falls = remember(wilt) { PetalFalls(wilt) }
    Bouquet(style, kind, progress, tick, modifier, wilt = { wilt }, falls = falls, vivid = vivid, hour = { hour })
}

@Composable
private fun Bouquet(
    style: BouquetStyle,
    kind: Flowers,
    progress: () -> Float,
    tick: () -> Int,
    modifier: Modifier,
    wilt: () -> Float,
    falls: PetalFalls,
    vivid: Boolean,
    wind: () -> Float = { 0f },
    hour: () -> Float = { Float.NaN },
    veil: Boolean = true,
) {
    val toneMix = if (vivid) style.toneMix else floatArrayOf(0f, 1f, style.toneMix[2], style.toneMix[3])
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val layers by produceState<BouquetLayers?>(null, width, height, style, kind, veil) {
            value = withContext(Dispatchers.Default) { buildLayers(BouquetSource.load(context, kind), style, width, height, veil) }
        }
        val current = layers ?: return@BoxWithConstraints
        val layerWidth = if (current.width < width) Modifier.width(with(density) { current.width.toDp() }) else Modifier.fillMaxWidth()
        Box(layerWidth.height(with(density) { current.height.toDp() }).align(Alignment.BottomEnd)) {
            Canvas(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                val p = progress()
                val w = wilt()
                falls.frame
                current.updateHeads(p, hour())
                current.updateWilt(w, p, falls)
                current.applyWilt(current.bouquet, toneMix)
                current.bouquet.setFloatUniform("headAtlas", current.headAtlas)
                current.bouquet.setFloatUniform("headState", current.headState)
                current.bouquet.setFloatUniform("reveal", p)
                current.bouquet.setFloatUniform("tick", tick().toFloat())
                current.bouquet.setFloatUniform("sparkle", ((p - 0.85f) / 0.15f).coerceIn(0f, 1f) * (1f - w))
                drawIntoCanvas { it.nativeCanvas.drawRect(0f, 0f, size.width, size.height, current.bouquetPaint) }
            }
            Canvas(Modifier.fillMaxWidth().height(with(density) { (current.height - current.grassTop).toDp() }).align(Alignment.BottomCenter).graphicsLayer { }) {
                val p = progress()
                val w = wind()
                falls.frame
                current.updateHeads(p, hour())
                current.updateWilt(wilt(), p, falls)
                current.applyWilt(current.grass, toneMix)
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

private var shownWilt = 0f

private fun hourNow() = java.time.LocalTime.now().let { it.hour + it.minute / 60f }

@Composable
fun HomeBouquet(style: BouquetStyle, kind: Flowers, running: Boolean, wilt: Float, vivid: Boolean, demo: Int, clock: Boolean, dayDemo: Int) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    val growth = remember { Animatable(0f) }
    var tick by remember { mutableIntStateOf(0) }
    var windClock by remember { mutableFloatStateOf(0f) }
    val wake = remember { WakeState() }
    var shown by remember { mutableStateOf(style to kind) }
    val level = remember { Animatable(shownWilt) }
    val falls = remember { PetalFalls(shownWilt) }
    var demoPlayed by remember { mutableIntStateOf(demo) }
    var hour by remember { mutableFloatStateOf(hourNow()) }
    var dayPlayed by remember { mutableIntStateOf(dayDemo) }
    // Heures écoulées dans la journée accélérée ; négatif quand elle ne tourne pas.
    val day = remember { Animatable(-1f) }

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

    LaunchedEffect(style, kind) {
        if (style to kind != shown) {
            shown = style to kind
            growth.snapTo(0f)
            windClock = 0f
        }
    }

    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        launch {
            if (growth.value < 1f) growth.animateTo(1f, tween(((1f - growth.value) * GrowMillis).toInt().coerceAtLeast(1), easing = LinearEasing))
        }
        launch {
            var last = 0L
            while (true) {
                val moving = withFrameNanos { now ->
                    val dt = if (last == 0L) 0f else ((now - last) / 1e9f).coerceAtMost(0.1f)
                    last = now
                    falls.step(level.value, dt)
                }
                if (!moving && !level.isRunning) {
                    // Au repos, aucun réveil : on attend que le niveau de fanaison change.
                    val rest = level.value
                    snapshotFlow { level.value != rest || level.isRunning }.first { it }
                    last = 0L
                }
            }
        }
        launch {
            // Vent et scintillement sur les mêmes images, pour ne pas redessiner deux fois à des instants différents.
            // `running` repasse à vrai après chaque toucher ou retour sur l'accueil, ce qui relance ce délai.
            val restAt = SystemClock.uptimeMillis() + RestMillis
            var last = 0L
            var shimmer = 0L
            while (SystemClock.uptimeMillis() < restAt) {
                withFrameNanos { now ->
                    if (last != 0L) {
                        val dt = (now - last) / 1e9f
                        if (growth.value >= 1f) windClock += dt.coerceAtMost(0.25f)
                        shimmer += now - last
                    }
                    last = now
                    if (shimmer >= ShimmerMillis * 1_000_000) {
                        shimmer %= ShimmerMillis * 1_000_000
                        tick++
                    }
                }
                delay(FrameMillis)
            }
        }
    }

    LaunchedEffect(running, clock) {
        while (running && clock) {
            hour = hourNow()
            delay(60_000)
        }
    }

    LaunchedEffect(running, dayDemo) {
        if (!running || dayDemo == dayPlayed) return@LaunchedEffect
        dayPlayed = dayDemo
        try {
            snapshotFlow { growth.value >= 1f }.first { it }
            day.snapTo(0f)
            day.animateTo(24f, tween(DayDemoMillis, easing = LinearEasing))
        } finally {
            withContext(NonCancellable) { day.snapTo(-1f) }
        }
    }

    LaunchedEffect(running, wilt, demo) {
        if (!running) return@LaunchedEffect
        if (demo != demoPlayed) {
            demoPlayed = demo
            level.snapTo(0f)
            falls.settle(0f)
            level.animateTo(1f, tween(DemoWiltMillis, easing = LinearEasing))
            delay(DemoHoldMillis)
            level.animateTo(wilt, tween(DemoBackMillis))
        } else {
            level.animateTo(wilt, tween(WiltMillis))
        }
        shownWilt = wilt
    }

    // Opaque cells and the veil are painted in style.background; the system wallpaper can be dimmed (e.g. Honor dark mode), so paint it ourselves.
    Bouquet(
        style,
        kind,
        progress = { growth.value },
        tick = { tick },
        modifier = Modifier.fillMaxSize().background(style.background),
        wilt = { level.value },
        falls = falls,
        vivid = vivid,
        wind = { windClock },
        hour = { if (day.value >= 0f) hour + day.value else if (clock) hour else Float.NaN },
    )
    val demoHour by remember { derivedStateOf { if (day.value >= 0f) floor(hour + day.value).toInt() % 24 else -1 } }
    if (demoHour >= 0) {
        Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 24.dp), contentAlignment = Alignment.BottomCenter) {
            Text(
                "$demoHour h",
                color = style.background,
                fontSize = 18.sp,
                modifier = Modifier.background(if (style == BouquetStyle.NUIT) Color.White else Color.Black, CircleShape).padding(horizontal = 18.dp, vertical = 8.dp),
            )
        }
    }
}
