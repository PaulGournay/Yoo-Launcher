package com.perso.launcher

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Les gestes de l'accueil, chacun avec une petite démonstration animée. */
private enum class Gesture(val title: String, val detail: String) {
    LETTERS("Glisse sur les lettres", "Tes applis défilent sous le pouce, de A à Z"),
    UP("Glisse vers le haut", "Recherche : applis, contacts, calculs, minuteur"),
    DOWN("Glisse vers le bas", "Ouvre les notifications"),
    HOLD("Appui long sur le fond", "Ouvre les réglages du launcher"),
    HOLD_CLOCK("Appui long sur l'horloge", "Change son style et ce qui s'affiche autour"),
    TAP_CLOCK("Touche l'heure ou la date", "L'heure ouvre tes réveils, la date ton calendrier"),
    FAVORITE_RIGHT("Glisse un favori à droite", "Affiche ses raccourcis"),
    FAVORITE_HOLD("Appui long sur un favori", "Relâche pour ouvrir son menu, ou glisse pour le déplacer"),
    MEDIA("Glisse le lecteur sur le côté", "Le cache jusqu'à la prochaine lecture"),
}

private const val LoopMillis = 3200

@Composable
fun GesturesPage(vm: LauncherViewModel) {
    val loop = rememberInfiniteTransition(label = "gestures")
    val time = loop.animateFloat(0f, 1f, infiniteRepeatable(tween(LoopMillis, easing = LinearEasing)), label = "time")
    Gesture.entries.filter { it != Gesture.MEDIA || vm.player }.forEach { gesture ->
        val detail = when {
            gesture != Gesture.FAVORITE_RIGHT -> gesture.detail
            !vm.popupOnSwipe -> "Désactivé : à rallumer dans Favoris"
            vm.player -> "Affiche ses raccourcis et ses notifications"
            else -> gesture.detail
        }
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(horizontal = 24.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GestureDemo(gesture, time)
            Column(Modifier.weight(1f).padding(start = 20.dp)) {
                Text(gesture.title, fontSize = 17.sp)
                Text(detail, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun GestureDemo(gesture: Gesture, time: State<Float>) {
    val scheme = MaterialTheme.colorScheme
    val colors = DemoColors(scheme.onSurface, scheme.surfaceContainerHigh, scheme.surfaceContainerHighest, scheme.outlineVariant)
    Canvas(Modifier.size(72.dp, 116.dp)) { drawDemo(gesture, time.value, colors) }
}

private class DemoColors(val ink: Color, val phone: Color, val panel: Color, val outline: Color) {
    val soft = ink.copy(alpha = 0.3f)
}

/** Avancement de [from] à [to] dans la boucle, adouci. */
private fun step(t: Float, from: Float, to: Float): Float {
    val x = ((t - from) / (to - from)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun DrawScope.drawDemo(gesture: Gesture, t: Float, c: DemoColors) {
    val w = size.width
    val h = size.height
    val radius = CornerRadius(12.dp.toPx())
    // Le doigt se pose, agit, le résultat reste affiché, puis tout s'efface avant de recommencer.
    val move = step(t, 0.18f, 0.5f)
    val gone = step(t, 0.9f, 1f)
    val result = step(t, 0.42f, 0.6f) * (1f - gone)
    val finger = step(t, 0.06f, 0.16f) * (1f - step(t, 0.58f, 0.68f))

    fun bar(color: Color, x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) =
        drawRoundRect(color, Offset(w * x, h * y), Size(w * width, h * height), CornerRadius(h * height / 2f), alpha = alpha)
    fun panel(x: Float, y: Float, width: Float, height: Float, alpha: Float = 1f) {
        drawRoundRect(c.panel, Offset(w * x, h * y), Size(w * width, h * height), CornerRadius(8.dp.toPx()), alpha = alpha)
        drawRoundRect(c.outline, Offset(w * x, h * y), Size(w * width, h * height), CornerRadius(8.dp.toPx()), alpha = alpha, style = Stroke(1.dp.toPx()))
    }
    fun clock(alpha: Float = 1f) {
        bar(c.soft, 0.14f, 0.1f, 0.42f, 0.09f, alpha)
        bar(c.soft, 0.14f, 0.23f, 0.26f, 0.03f, alpha)
    }
    fun favorite(y: Float, x: Float = 0f, color: Color = c.soft, alpha: Float = 1f) {
        drawCircle(color, w * 0.05f, Offset(w * (0.19f + x), h * y), alpha = alpha)
        bar(color, 0.3f + x, y - 0.018f, 0.32f, 0.036f, alpha)
    }
    fun touch(x: Float, y: Float, hold: Boolean = false) {
        if (hold) drawCircle(c.ink, w * (0.1f + 0.12f * move), Offset(w * x, h * y), alpha = finger * (1f - 0.7f * move), style = Stroke(1.5.dp.toPx()))
        drawCircle(c.ink, w * 0.085f, Offset(w * x, h * y), alpha = finger * 0.85f)
    }

    val phone = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), radius)) }
    clipPath(phone) {
        drawRect(c.phone)
        when (gesture) {
            Gesture.LETTERS -> {
                clock(1f - result)
                val y = 0.3f + 0.42f * move
                for (i in 0 until 11) {
                    val at = 0.24f + i * 0.06f
                    val near = (1f - kotlin.math.abs(at - y) / 0.14f).coerceIn(0f, 1f) * finger
                    drawCircle(if (near > 0.4f) c.ink else c.soft, w * 0.022f, Offset(w * (0.9f - 0.14f * near), h * at))
                }
                for (i in 0 until 4) favorite(0.3f + i * 0.13f, color = c.ink, alpha = step(t, 0.22f, 0.36f) * (1f - gone))
                touch(0.9f, y)
            }
            Gesture.UP -> {
                clock(1f - result)
                for (i in 0 until 3) favorite(0.4f + i * 0.13f, alpha = 1f - result)
                val top = 0.35f * (1f - result)
                bar(c.ink, 0.1f, 0.1f + top, 0.8f, 0.1f, result)
                for (i in 0 until 3) favorite(0.3f + top + i * 0.13f, color = c.ink, alpha = result)
                touch(0.5f, 0.78f - 0.42f * move)
            }
            Gesture.DOWN -> {
                clock()
                for (i in 0 until 3) favorite(0.4f + i * 0.13f)
                val drop = 0.56f * (1f - result)
                panel(0.06f, 0.05f - drop, 0.88f, 0.22f, if (result > 0f) 1f else 0f)
                panel(0.06f, 0.3f - drop, 0.88f, 0.22f, if (result > 0f) 1f else 0f)
                for (y in listOf(0.13f, 0.38f)) bar(c.ink, 0.16f, y - drop, 0.5f, 0.04f, result)
                touch(0.5f, 0.3f + 0.42f * move)
            }
            Gesture.HOLD -> {
                clock()
                panel(0f, 0f, 1f, 1f, result)
                for (i in 0 until 5) favorite(0.2f + i * 0.15f, color = c.ink, alpha = result)
                touch(0.5f, 0.6f, hold = true)
            }
            Gesture.HOLD_CLOCK -> {
                clock()
                for (i in 0 until 3) favorite(0.4f + i * 0.13f)
                val rise = 0.6f * (1f - result)
                panel(0f, 0.42f + rise, 1f, 0.7f)
                for (i in 0 until 3) panel(0.1f + i * 0.28f, 0.52f + rise, 0.24f, 0.14f)
                bar(c.ink, 0.1f, 0.76f + rise, 0.5f, 0.04f)
                touch(0.35f, 0.15f, hold = true)
            }
            Gesture.TAP_CLOCK -> {
                clock()
                bar(c.ink, 0.14f, 0.1f, 0.42f, 0.09f, finger)
                panel(0f, 0f, 1f, 1f, result)
                drawCircle(c.ink, w * 0.2f, Offset(w * 0.5f, h * 0.45f), alpha = result, style = Stroke(2.dp.toPx()))
                drawLine(c.ink, Offset(w * 0.5f, h * 0.45f), Offset(w * 0.5f, h * 0.37f), 2.dp.toPx(), alpha = result)
                drawLine(c.ink, Offset(w * 0.5f, h * 0.45f), Offset(w * 0.6f, h * 0.48f), 2.dp.toPx(), alpha = result)
                touch(0.35f, 0.15f)
            }
            Gesture.FAVORITE_RIGHT -> {
                clock()
                for (i in 0 until 3) favorite(0.45f + i * 0.14f, color = if (i == 1) c.ink else c.soft)
                panel(0.3f, 0.2f, 0.62f, 0.32f, result)
                for (i in 0 until 3) bar(c.ink, 0.39f, 0.26f + i * 0.08f, if (i == 0) 0.3f else 0.42f, 0.035f, result)
                touch(0.25f + 0.45f * move, 0.59f)
            }
            Gesture.FAVORITE_HOLD -> {
                clock()
                val drag = step(t, 0.35f, 0.58f) * (1f - gone)
                favorite(0.45f)
                favorite(0.73f - 0.14f * drag)
                favorite(0.59f + 0.14f * drag, color = c.ink)
                touch(0.45f, 0.59f + 0.14f * step(t, 0.35f, 0.58f), hold = t < 0.35f)
            }
            Gesture.MEDIA -> {
                clock()
                val slide = move * (1f - gone)
                panel(0.12f + slide, 0.34f, 0.76f, 0.2f)
                drawRoundRect(c.ink, Offset(w * (0.18f + slide), h * 0.38f), Size(w * 0.19f, h * 0.12f), CornerRadius(4.dp.toPx()))
                bar(c.ink, 0.44f + slide, 0.4f, 0.34f, 0.035f)
                bar(c.soft, 0.44f + slide, 0.46f, 0.22f, 0.03f)
                for (i in 0 until 2) favorite(0.68f + i * 0.13f)
                touch(0.35f + 0.5f * move, 0.44f)
            }
        }
    }
    drawRoundRect(c.outline, Offset.Zero, size, radius, style = Stroke(1.5.dp.toPx()))
}
