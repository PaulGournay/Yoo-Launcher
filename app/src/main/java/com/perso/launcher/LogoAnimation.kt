package com.perso.launcher

import android.content.Context
import android.graphics.Paint
import android.graphics.PathMeasure
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat

class LogoIntro(val replay: Boolean) {
    val stroke = Animatable(if (replay) 0f else 1f)
    val fill = Animatable(if (replay) 0f else 1f)
    val title = Animatable(if (replay) 0f else 1f)
    val flower = Animatable(if (replay) 0f else 1f)

    suspend fun play() = coroutineScope {
        launch { flower.animateTo(1f, tween(GardenMillis, easing = LinearEasing)) }
        stroke.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
        fill.animateTo(1f, tween(250, easing = FastOutSlowInEasing))
        title.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
    }
}

@Composable
fun rememberLogoIntro(played: Boolean, onStart: () -> Unit): LogoIntro {
    val intro = remember { LogoIntro(replay = !played) }
    LaunchedEffect(intro) {
        if (intro.replay) {
            onStart()
            intro.play()
        }
    }
    return intro
}

@Composable
fun WritingLogo(text: String, intro: LogoIntro, fontFamily: FontFamily, fontSize: TextUnit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val ink = LocalContentColor.current
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val contours = remember(layout) {
        layout?.let { TextContours(context, text, with(density) { fontSize.toPx() }, it.getLineLeft(0), it.firstBaseline) }
    }
    val stroke = remember(density) { Stroke(with(density) { 1.dp.toPx() }, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    Box(modifier) {
        Text(
            text,
            fontFamily = fontFamily,
            fontSize = fontSize,
            onTextLayout = { layout = it },
            modifier = Modifier.graphicsLayer { alpha = intro.fill.value },
        )
        Canvas(Modifier.matchParentSize()) {
            val c = contours ?: return@Canvas
            val alpha = 1f - intro.fill.value
            if (alpha <= 0f) return@Canvas
            drawPath(c.upTo(intro.stroke.value).asComposePath(), ink, alpha = alpha, style = stroke)
        }
    }
}

private class TextContours(context: Context, text: String, textSize: Float, x: Float, baseline: Float) {
    private val measures: List<PathMeasure>
    private val total: Float

    init {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = ResourcesCompat.getFont(context, R.font.pinyon_script)
            this.textSize = textSize
        }
        val outline = android.graphics.Path()
        paint.getTextPath(text, 0, text.length, x, baseline, outline)
        val pm = PathMeasure(outline, false)
        measures = buildList {
            do {
                if (pm.length > 0f) {
                    val contour = android.graphics.Path()
                    pm.getSegment(0f, pm.length, contour, true)
                    add(PathMeasure(contour, false))
                }
            } while (pm.nextContour())
        }
        total = measures.sumOf { it.length.toDouble() }.toFloat()
    }

    fun upTo(fraction: Float): android.graphics.Path {
        val out = android.graphics.Path()
        var left = total * fraction
        for (m in measures) {
            if (left <= 0f) break
            m.getSegment(0f, minOf(left, m.length), out, true)
            left -= m.length
        }
        return out
    }
}
