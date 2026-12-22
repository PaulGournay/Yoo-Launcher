package com.perso.launcher

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

val LocalClockInk = staticCompositionLocalOf<Color?> { null }

private val DRIFT_X = floatArrayOf(10f, 15f, 12f, 20f, 8f)
private val DRIFT_Y = floatArrayOf(15f, 12f, 20f, 10f, 24f)
private val WANDER = floatArrayOf(30f, 40f, 24f, 60f, 30f)
private val BREATH = floatArrayOf(6f, 8f, 10f, 12f, 8f)
// Multiple de toutes les périodes ci-dessus : la boucle repart sans à-coup.
private const val CLOUD_LOOP_S = 120
private const val TWO_PI = (2 * PI).toFloat()

internal val CloudFallback = listOf(Color(0xFF2B3A55), Color(0xFF4F6D7A), Color(0xFF3A2B55))
private val VARIED_HUE = floatArrayOf(0f, 14f, -14f, 26f, -24f)
private val VARIED_VALUE = floatArrayOf(1f, 1.2f, 0.75f, 0.9f, 1.1f)

@Composable
fun rememberArtworkPalette(art: ImageBitmap?): State<Palette?> = produceState<Palette?>(null, art) {
    value = art?.let { withContext(Dispatchers.Default) { Palette.from(it.asAndroidBitmap()).maximumColorCount(24).generate() } }
}

// Pochette floutée une seule fois en tout petit : agrandie avec filtrage bilinéaire, elle donne le même
// fond doux que Modifier.blur(90.dp), sans refaire un flou plein écran à chaque image de la rotation.
private const val SOFT_ART_PX = 40
private const val SOFT_ART_RADIUS = 3

internal fun softArt(art: Bitmap, n: Int, radius: Int): ImageBitmap {
    var src = art
    if (src.config == Bitmap.Config.HARDWARE) src = src.copy(Bitmap.Config.ARGB_8888, false)
    // Carré central, comme ContentScale.Crop sur le fond carré : pas de pochette écrasée.
    val m = minOf(src.width, src.height)
    val square = Bitmap.createBitmap(src, (src.width - m) / 2, (src.height - m) / 2, m, m)
    val small = Bitmap.createScaledBitmap(square, n, n, true)
    val px = IntArray(n * n).also { small.getPixels(it, 0, n, 0, 0, n, n) }
    val tmp = IntArray(n * n)
    // Trois passes de flou boîte ≈ flou gaussien ; bords étendus (comme BlurredEdgeTreatment.Rectangle).
    repeat(3) {
        boxBlur(px, tmp, n, radius, horizontal = true)
        boxBlur(tmp, px, n, radius, horizontal = false)
    }
    return Bitmap.createBitmap(px, n, n, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private fun boxBlur(src: IntArray, dst: IntArray, n: Int, r: Int, horizontal: Boolean) {
    val count = 2 * r + 1
    for (line in 0 until n) for (i in 0 until n) {
        var a = 0; var red = 0; var g = 0; var b = 0
        for (k in -r..r) {
            val j = (i + k).coerceIn(0, n - 1)
            val c = if (horizontal) src[line * n + j] else src[j * n + line]
            a += c ushr 24; red += (c shr 16) and 0xFF; g += (c shr 8) and 0xFF; b += c and 0xFF
        }
        val out = ((a / count) shl 24) or ((red / count) shl 16) or ((g / count) shl 8) or (b / count)
        if (horizontal) dst[line * n + i] = out else dst[i * n + line] = out
    }
}

val CloudInkLight = Color(0xFF16161B)

fun clockColorOf(palette: Palette?, dark: Boolean): Color {
    val swatch = palette?.vibrantSwatch ?: palette?.lightVibrantSwatch ?: return if (dark) Color.White else CloudInkLight
    var c = Color(swatch.rgb)
    if (dark) while (c.luminance() < 0.35f) c = lerp(c, Color.White, 0.15f)
    else while (c.luminance() > 0.2f) c = lerp(c, Color.Black, 0.15f)
    return c
}

private fun cloudColors(palette: Palette?): List<Color> {
    val source = palette?.let { p ->
        listOfNotNull(p.vibrantSwatch, p.lightVibrantSwatch, p.darkVibrantSwatch, p.mutedSwatch, p.lightMutedSwatch, p.dominantSwatch)
            .map { Color(it.rgb) }
            .distinct()
    }.orEmpty().ifEmpty { CloudFallback }
    val tinted = source.filter { it.hsv()[1] >= 0.15f }.ifEmpty { source }
    return List(5) { tinted[it % tinted.size] }.tonalSpot().varied()
}

private fun List<Color>.tonalSpot(): List<Color> {
    val h0 = first().hsv()[0]
    return map { c ->
        val (h, s, v) = c.hsv()
        val d = ((h0 - h + 540f) % 360f) - 180f
        hsv(h + d * 0.4f, s * 0.8f, v)
    }
}

private val TonalSpotFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.85f) })

private fun Color.hsv(): FloatArray = FloatArray(3).also { android.graphics.Color.colorToHSV(toArgb(), it) }

private fun hsv(h: Float, s: Float, v: Float): Color =
    Color.hsv(((h % 360f) + 360f) % 360f, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))

private fun hueGap(a: Float, b: Float): Float = abs(((a - b + 540f) % 360f) - 180f)

private fun List<Color>.varied(): List<Color> {
    val hues = map { it.hsv() }
    val h0 = hues[0][0]
    val spread = hues.filter { it[1] >= 0.25f && it[2] >= 0.25f }.maxOfOrNull { hueGap(it[0], h0) } ?: 0f
    val away = hueGap(h0 + 80f, 75f) >= hueGap(h0 - 80f, 75f)
    val k = (1f - spread / 150f).coerceIn(0f, 1f) * (if (away) 1f else -1f)
    return hues.mapIndexed { i, (h, s, v) ->
        if (s < 0.08f) return@mapIndexed hsv(h, s, v * VARIED_VALUE[i])
        hsv(h + VARIED_HUE[i] * k, maxOf(s, 0.45f), maxOf(v, 0.7f) * VARIED_VALUE[i])
    }
}

private const val CLOUD_FRAME_MS = 25L

private class CloudBlob(color: Color, alpha: Float) {
    val shader = android.graphics.RadialGradient(
        0f, 0f, 1f,
        intArrayOf(color.copy(alpha = alpha).toArgb(), color.copy(alpha = alpha * 0.55f).toArgb(), color.copy(alpha = 0f).toArgb()),
        floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP,
    )
    val brush = ShaderBrush(shader)
    val matrix = android.graphics.Matrix()
}

@Composable
fun MusicCloud(art: ImageBitmap?, palette: Palette?, running: Boolean, dark: Boolean, modifier: Modifier = Modifier) {
    val target = remember(palette) { cloudColors(palette) }
    val colors = List(target.size) { i ->
        animateColorAsState(if (dark) target[i] else lerp(target[i], Color.White, 0.25f), tween(1600), label = "cloud$i").value
    }
    val blobs = remember(colors) { colors.map { CloudBlob(it, 0.8f) } }
    var s by remember { mutableFloatStateOf(0f) }
    // Calculée hors du Crossfade : l'ancienne pochette reste affichée tant que la nouvelle n'est pas prête.
    val soft by produceState<ImageBitmap?>(null, art) {
        value = art?.let { withContext(Dispatchers.Default) { softArt(it.asAndroidBitmap(), SOFT_ART_PX, SOFT_ART_RADIUS) } }
    }
    CloudClock(running) { dt -> s = (s + dt) % CLOUD_LOOP_S }
    BoxWithConstraints(modifier.fillMaxSize().background(cloudBase(dark)), contentAlignment = Alignment.Center) {
        // Carré plus grand que la diagonale de l'écran : en tournant, il couvre toujours tout.
        val side = sqrt(maxWidth.value * maxWidth.value + maxHeight.value * maxHeight.value).dp * 1.15f
        soft?.let { blurred ->
            Crossfade(
                blurred, animationSpec = tween(1200), label = "cloudArt",
                modifier = Modifier.wrapContentSize(unbounded = true).requiredSize(side),
            ) { image ->
                Image(
                    image, null, contentScale = ContentScale.Crop, colorFilter = TonalSpotFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            rotationZ = s * 6f
                            alpha = if (dark) 0.4f else 0.35f
                        },
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val r = maxOf(w, h) * 0.3f
            for (i in blobs.indices) {
                val ph = i * 1.3f
                val wander = TWO_PI * s / WANDER[i] + ph * 0.7f
                val cx = w * (0.5f + 0.42f * sin(TWO_PI * s / DRIFT_X[i] + ph) + 0.18f * cos(wander))
                val cy = h * (0.45f + 0.34f * cos(TWO_PI * s / DRIFT_Y[i] + ph * 1.7f) + 0.14f * sin(wander))
                val breath = sin(TWO_PI * s / BREATH[i] + ph * 2.3f)
                val radius = r * (1f + 0.25f * breath)
                val blob = blobs[i]
                blob.matrix.setScale(radius, radius)
                blob.matrix.postTranslate(cx, cy)
                blob.shader.setLocalMatrix(blob.matrix)
                drawCircle(blob.brush, radius = radius, center = Offset(cx, cy), alpha = minOf(1f, 0.75f + 0.25f * breath), blendMode = if (dark) BlendMode.Screen else BlendMode.SrcOver)
            }
        }
        Box(Modifier.fillMaxSize().cloudVeil(dark))
    }
}

/** Appelle [onFrame] avec le temps écoulé en secondes, tant que [running] est vrai. */
@Composable
internal fun CloudClock(running: Boolean, onFrame: (Float) -> Unit) {
    val frame by rememberUpdatedState(onFrame)
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { t ->
                val dt = ((t - last) / 1e9f).coerceAtMost(0.1f)
                last = t
                frame(dt)
            }
            // ~30 images/s : le nuage bouge lentement (6°/s), inutile de le redessiner à chaque vsync (60-120 Hz).
            delay(CLOUD_FRAME_MS)
        }
    }
}

internal fun cloudBase(dark: Boolean) = if (dark) Color(0xFF111116) else Color(0xFFF2F2F6)

/** Voile qui garde les textes de l'accueil lisibles. */
internal fun Modifier.cloudVeil(dark: Boolean): Modifier {
    val veil = if (dark) {
        Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.12f), 0.55f to Color.Black.copy(alpha = 0.32f), 1f to Color.Black.copy(alpha = 0.55f))
    } else {
        Brush.verticalGradient(0f to Color.White.copy(alpha = 0.18f), 0.55f to Color.White.copy(alpha = 0.28f), 1f to Color.White.copy(alpha = 0.45f))
    }
    return drawBehind { drawRect(veil) }
}
