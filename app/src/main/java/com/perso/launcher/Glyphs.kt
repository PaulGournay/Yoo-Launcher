package com.perso.launcher

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

// Un dessin par notion : une icône ne sert qu'à une seule chose dans les réglages et les menus.

private const val LINE = 0.08f

private fun DrawScope.line(color: Color, x1: Float, y1: Float, x2: Float, y2: Float) {
    val w = size.width
    drawLine(color, Offset(w * x1, w * y1), Offset(w * x2, w * y2), w * LINE, StrokeCap.Round)
}

private fun DrawScope.box(color: Color, x: Float, y: Float, width: Float, height: Float, radius: Float) {
    val w = size.width
    drawRoundRect(color, Offset(w * x, w * y), Size(w * width, w * height), CornerRadius(w * radius), style = Stroke(w * LINE))
}

private fun DrawScope.shape(color: Color, build: Path.(Float) -> Unit) {
    val w = size.width
    drawPath(Path().apply { build(w) }, color, style = Stroke(w * LINE, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Taille : flèche en diagonale à deux pointes. */
fun DrawScope.drawResize(color: Color) {
    line(color, 0.18f, 0.82f, 0.82f, 0.18f)
    shape(color) { w -> moveTo(w * 0.52f, w * 0.18f); lineTo(w * 0.82f, w * 0.18f); lineTo(w * 0.82f, w * 0.48f) }
    shape(color) { w -> moveTo(w * 0.18f, w * 0.52f); lineTo(w * 0.18f, w * 0.82f); lineTo(w * 0.48f, w * 0.82f) }
}

/** Place du lecteur : une ligne d'heure et un bloc en dessous. */
fun DrawScope.drawLayout(color: Color) {
    line(color, 0.14f, 0.2f, 0.62f, 0.2f)
    box(color, 0.12f, 0.42f, 0.76f, 0.42f, 0.1f)
}

fun DrawScope.drawCalculator(color: Color) {
    box(color, 0.18f, 0.08f, 0.64f, 0.84f, 0.1f)
    line(color, 0.34f, 0.28f, 0.66f, 0.28f)
    for (y in listOf(0.52f, 0.72f)) for (x in listOf(0.35f, 0.5f, 0.65f)) drawCircle(color, size.width * 0.05f, Offset(size.width * x, size.width * y))
}

fun DrawScope.drawPerson(color: Color) {
    val w = size.width
    drawCircle(color, w * 0.17f, Offset(w * 0.5f, w * 0.3f), style = Stroke(w * LINE))
    shape(color) { moveTo(it * 0.16f, it * 0.88f); cubicTo(it * 0.18f, it * 0.5f, it * 0.82f, it * 0.5f, it * 0.84f, it * 0.88f) }
}

/** Rotation : téléphone couché et flèche. */
fun DrawScope.drawRotatePhone(color: Color) {
    box(color, 0.1f, 0.46f, 0.8f, 0.42f, 0.1f)
    shape(color) { w -> moveTo(w * 0.3f, w * 0.28f); cubicTo(w * 0.42f, w * 0.1f, w * 0.62f, w * 0.1f, w * 0.74f, w * 0.26f) }
    shape(color) { w -> moveTo(w * 0.76f, w * 0.08f); lineTo(w * 0.75f, w * 0.27f); lineTo(w * 0.57f, w * 0.25f) }
}

fun DrawScope.drawDownload(color: Color) {
    line(color, 0.5f, 0.12f, 0.5f, 0.62f)
    shape(color) { w -> moveTo(w * 0.28f, w * 0.42f); lineTo(w * 0.5f, w * 0.64f); lineTo(w * 0.72f, w * 0.42f) }
    line(color, 0.18f, 0.86f, 0.82f, 0.86f)
}

/** Restaurer : flèche qui remonte d'une boîte. */
fun DrawScope.drawUpload(color: Color) {
    line(color, 0.5f, 0.66f, 0.5f, 0.14f)
    shape(color) { w -> moveTo(w * 0.28f, w * 0.36f); lineTo(w * 0.5f, w * 0.14f); lineTo(w * 0.72f, w * 0.36f) }
    line(color, 0.18f, 0.86f, 0.82f, 0.86f)
}

/** Suggestion : ampoule. */
fun DrawScope.drawBulb(color: Color) {
    shape(color) { w ->
        moveTo(w * 0.38f, w * 0.7f)
        cubicTo(w * 0.38f, w * 0.56f, w * 0.2f, w * 0.54f, w * 0.2f, w * 0.36f)
        cubicTo(w * 0.2f, w * -0.02f, w * 0.8f, w * -0.02f, w * 0.8f, w * 0.36f)
        cubicTo(w * 0.8f, w * 0.54f, w * 0.62f, w * 0.56f, w * 0.62f, w * 0.7f)
        close()
    }
    line(color, 0.4f, 0.88f, 0.6f, 0.88f)
}

/** Fond animé : vagues de couleur. */
fun DrawScope.drawWaves(color: Color) {
    for (y in listOf(0.26f, 0.5f, 0.74f)) shape(color) { w ->
        moveTo(w * 0.1f, w * y)
        cubicTo(w * 0.3f, w * (y - 0.2f), w * 0.4f, w * (y - 0.2f), w * 0.5f, w * y)
        cubicTo(w * 0.6f, w * (y + 0.2f), w * 0.7f, w * (y + 0.2f), w * 0.9f, w * y)
    }
}

/** Catégorie : étiquette. */
fun DrawScope.drawTag(color: Color) {
    shape(color) { w ->
        moveTo(w * 0.12f, w * 0.12f); lineTo(w * 0.5f, w * 0.12f); lineTo(w * 0.88f, w * 0.5f)
        lineTo(w * 0.5f, w * 0.88f); lineTo(w * 0.12f, w * 0.5f); close()
    }
    drawCircle(color, size.width * 0.06f, Offset(size.width * 0.33f, size.width * 0.33f))
}

/** Gestes : doigt posé et onde autour. */
fun DrawScope.drawTouch(color: Color) {
    val w = size.width
    drawCircle(color, w * 0.14f, Offset(w * 0.5f, w * 0.5f))
    drawCircle(color, w * 0.38f, Offset(w * 0.5f, w * 0.5f), style = Stroke(w * LINE))
}
