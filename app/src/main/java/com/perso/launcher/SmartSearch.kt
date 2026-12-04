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
import java.math.BigDecimal
import java.math.MathContext
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.pow

class Computed(val label: String, val copy: String)

fun formatNumber(x: Double, digits: Int, grouping: Boolean): String {
    if (x == 0.0) return "0"
    val rounded = BigDecimal(x).round(MathContext(digits)).stripTrailingZeros()
    val format = DecimalFormat("#,##0.#", DecimalFormatSymbols(Locale.FRANCE))
    format.isGroupingUsed = grouping
    format.maximumFractionDigits = 340
    return format.format(rounded)
}

fun calculate(input: String): Computed? {
    val text = input.trim()
    if (text.isEmpty()) return null
    val parser = Calc(text)
    val value = parser.parse() ?: return null
    if (parser.operators == 0 || value.isNaN() || value.isInfinite()) return null
    return Computed("= " + formatNumber(value, 12, grouping = true), formatNumber(value, 12, grouping = false))
}

private class Calc(source: String) {
    private val s = source.replace('×', '*').replace('÷', '/').replace('−', '-').replace('x', '*').replace('X', '*')
    private var i = 0
    var operators = 0
        private set

    fun parse(): Double? {
        val v = expr() ?: return null
        skip()
        return if (i == s.length) v.first else null
    }

    private fun skip() {
        while (i < s.length && s[i] == ' ') i++
    }

    private fun peek(): Char? {
        skip()
        return s.getOrNull(i)
    }

    private fun expr(): Pair<Double, Boolean>? {
        var left = term() ?: return null
        while (true) {
            val op = peek()
            if (op != '+' && op != '-') return left
            i++
            operators++
            val (r, percent) = term() ?: return null
            val right = if (percent) left.first * r else r
            left = (if (op == '+') left.first + right else left.first - right) to false
        }
    }

    private fun term(): Pair<Double, Boolean>? {
        var left = unary() ?: return null
        while (true) {
            val op = peek()
            if (op != '*' && op != '/') return left
            i++
            operators++
            val (r, _) = unary() ?: return null
            left = (if (op == '*') left.first * r else left.first / r) to false
        }
    }

    private fun unary(): Pair<Double, Boolean>? = when (peek()) {
        '-' -> { i++; unary()?.let { -it.first to it.second } }
        '+' -> { i++; unary() }
        else -> power()
    }

    private fun power(): Pair<Double, Boolean>? {
        val base = postfix() ?: return null
        if (peek() != '^') return base
        i++
        operators++
        val (e, _) = unary() ?: return null
        return base.first.pow(e) to false
    }

    private fun postfix(): Pair<Double, Boolean>? {
        var v = primary() ?: return null
        var percent = false
        while (peek() == '%') {
            i++
            operators++
            v /= 100
            percent = true
        }
        return v to percent
    }

    private fun primary(): Double? {
        if (peek() == '(') {
            i++
            val v = expr() ?: return null
            if (peek() != ')') return null
            i++
            return v.first
        }
        skip()
        val start = i
        var dot = false
        while (i < s.length && (s[i].isDigit() || ((s[i] == ',' || s[i] == '.') && !dot))) {
            if (s[i] == ',' || s[i] == '.') dot = true
            i++
        }
        val number = s.substring(start, i).replace(',', '.')
        return if (number.any { it.isDigit() }) number.toDouble() else null
    }
}

private class Measure(val dimension: String, val symbol: String, val factor: Double, vararg val names: String)

private val Measures = listOf(
    Measure("longueur", "mm", 0.001, "mm", "millimetre", "millimetres", "millimeter", "millimeters"),
    Measure("longueur", "cm", 0.01, "cm", "centimetre", "centimetres", "centimeter", "centimeters"),
    Measure("longueur", "m", 1.0, "m", "metre", "metres", "meter", "meters"),
    Measure("longueur", "km", 1000.0, "km", "kilometre", "kilometres", "kilometer", "kilometers"),
    Measure("longueur", "in", 0.0254, "in", "inch", "inches", "pouce", "pouces", "\""),
    Measure("longueur", "ft", 0.3048, "ft", "foot", "feet", "pied", "pieds", "'"),
    Measure("longueur", "yd", 0.9144, "yd", "yard", "yards"),
    Measure("longueur", "mi", 1609.344, "mi", "mile", "miles"),
    Measure("longueur", "NM", 1852.0, "nmi", "millemarin", "millesmarins", "nauticalmile", "nauticalmiles"),
    Measure("masse", "mg", 1e-6, "mg", "milligramme", "milligrammes", "milligram", "milligrams"),
    Measure("masse", "g", 0.001, "g", "gramme", "grammes", "gram", "grams"),
    Measure("masse", "kg", 1.0, "kg", "kilo", "kilos", "kilogramme", "kilogrammes", "kilogram", "kilograms"),
    Measure("masse", "t", 1000.0, "t", "tonne", "tonnes"),
    Measure("masse", "lb", 0.45359237, "lb", "lbs", "livre", "livres", "pound", "pounds"),
    Measure("masse", "oz", 0.028349523125, "oz", "once", "onces", "ounce", "ounces"),
    Measure("masse", "st", 6.35029318, "st", "stone", "stones"),
    Measure("volume", "ml", 0.001, "ml", "millilitre", "millilitres", "milliliter", "milliliters"),
    Measure("volume", "cl", 0.01, "cl", "centilitre", "centilitres"),
    Measure("volume", "dl", 0.1, "dl", "decilitre", "decilitres"),
    Measure("volume", "L", 1.0, "l", "litre", "litres", "liter", "liters"),
    Measure("volume", "m³", 1000.0, "m3", "m³"),
    Measure("volume", "tsp", 0.00492892159375, "tsp", "teaspoon", "teaspoons"),
    Measure("volume", "tbsp", 0.01478676478125, "tbsp", "tablespoon", "tablespoons"),
    Measure("volume", "cup", 0.2365882365, "cup", "cups", "tasse", "tasses"),
    Measure("volume", "fl oz", 0.0295735295625, "floz", "fl.oz"),
    Measure("volume", "pt", 0.473176473, "pt", "pint", "pints", "pinte", "pintes"),
    Measure("volume", "qt", 0.946352946, "qt", "quart", "quarts"),
    Measure("volume", "gal", 3.785411784, "gal", "gallon", "gallons"),
    Measure("vitesse", "m/s", 1.0, "m/s", "mps"),
    Measure("vitesse", "km/h", 1 / 3.6, "km/h", "kmh", "kph", "kmph"),
    Measure("vitesse", "mph", 0.44704, "mph", "mi/h"),
    Measure("vitesse", "nœuds", 1852.0 / 3600, "kn", "kt", "kts", "noeud", "noeuds", "nœud", "nœuds", "knot", "knots"),
    Measure("vitesse", "ft/s", 0.3048, "ft/s", "fps"),
    Measure("temperature", "°C", 0.0, "c", "celsius", "degc"),
    Measure("temperature", "°F", 0.0, "f", "fahrenheit", "degf"),
    Measure("temperature", "K", 0.0, "k", "kelvin", "kelvins"),
)

private val ConversionPattern = Regex("""^(-?\d+(?:[.,]\d+)?)\s*(.+?)\s+(?:en|to|in|vers|->|→|=)\s+(.+)$""")

private fun measureOf(text: String): Measure? {
    val key = normalize(text).replace("°", "").replace(" ", "")
    return Measures.firstOrNull { m -> m.names.any { it == key } }
}

private fun toKelvin(v: Double, unit: String) = when (unit) {
    "°C" -> v + 273.15
    "°F" -> (v - 32) * 5 / 9 + 273.15
    else -> v
}

private fun fromKelvin(v: Double, unit: String) = when (unit) {
    "°C" -> v - 273.15
    "°F" -> (v - 273.15) * 9 / 5 + 32
    else -> v
}

fun convert(input: String): Computed? {
    val match = ConversionPattern.matchEntire(input.trim().lowercase()) ?: return null
    val (number, fromText, toText) = match.destructured
    val from = measureOf(fromText) ?: return null
    val to = measureOf(toText) ?: return null
    if (from.dimension != to.dimension || from === to) return null
    val value = number.replace(',', '.').toDouble()
    val result = if (from.dimension == "temperature") fromKelvin(toKelvin(value, from.symbol), to.symbol) else value * from.factor / to.factor
    val sep = if (from.symbol.startsWith("°")) "" else " "
    val sepTo = if (to.symbol.startsWith("°")) "" else " "
    return Computed(
        "${formatNumber(value, 12, grouping = true)}$sep${from.symbol} = ${formatNumber(result, 6, grouping = true)}$sepTo${to.symbol}",
        formatNumber(result, 6, grouping = false),
    )
}

sealed interface QuickAction {
    class Call(val number: String) : QuickAction
    class Sms(val number: String) : QuickAction
    class Timer(val seconds: Int, val label: String) : QuickAction
    class Alarm(val hour: Int, val minute: Int) : QuickAction
}

private val PhonePattern = Regex("""^\+?[0-9 .\-()]+$""")
private val TimerNamed = Regex("""^(?:minuteur|timer)\s+(\d+)\s*(h|heure|heures|min|mins|minute|minutes|mn|m|s|sec|seconde|secondes)?$""")
private val TimerPlain = Regex("""^(\d+)\s*(min|mins|minute|minutes|mn|s|sec|seconde|secondes)$""")
private val AlarmH = Regex("""^(?:reveil|alarme|alarm)?\s*(\d{1,2})\s*h\s*(\d{2})?$""")
private val AlarmNamed = Regex("""^(?:reveil|alarme|alarm)\s+(\d{1,2})(?:[:h](\d{2}))?$""")
private val AlarmColon = Regex("""^(\d{1,2}):(\d{2})$""")

fun quickActions(input: String): List<QuickAction> {
    val text = input.trim()
    if (text.isEmpty()) return emptyList()
    val digits = text.count { it.isDigit() }
    if (PhonePattern.matches(text) && digits in 3..15 && (digits >= 8 || text.none { it == '-' || it == '.' })) {
        return listOf(QuickAction.Call(text), QuickAction.Sms(text))
    }
    val q = normalize(text).replace(Regex("\\s+"), " ")
    (TimerNamed.matchEntire(q) ?: TimerPlain.matchEntire(q))?.let { m ->
        val n = m.groupValues[1].toIntOrNull() ?: return emptyList()
        val (unit, label) = when (m.groupValues[2]) {
            "h", "heure", "heures" -> 3600 to "h"
            "s", "sec", "seconde", "secondes" -> 1 to "s"
            else -> 60 to "min"
        }
        val seconds = n * unit
        return if (seconds in 1..86_400) listOf(QuickAction.Timer(seconds, "$n $label")) else emptyList()
    }
    (AlarmH.matchEntire(q) ?: AlarmNamed.matchEntire(q) ?: AlarmColon.matchEntire(q))?.let { m ->
        val hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
        return if (hour in 0..23 && minute in 0..59) listOf(QuickAction.Alarm(hour, minute)) else emptyList()
    }
    return emptyList()
}

fun DrawScope.drawEquals(color: Color) {
    val w = size.width
    drawLine(color, Offset(w * 0.2f, w * 0.38f), Offset(w * 0.8f, w * 0.38f), w * 0.09f, StrokeCap.Round)
    drawLine(color, Offset(w * 0.2f, w * 0.62f), Offset(w * 0.8f, w * 0.62f), w * 0.09f, StrokeCap.Round)
}

fun DrawScope.drawPhone(color: Color) {
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.22f, w * 0.12f)
        lineTo(w * 0.38f, w * 0.12f)
        lineTo(w * 0.44f, w * 0.32f)
        lineTo(w * 0.34f, w * 0.42f)
        cubicTo(w * 0.42f, w * 0.56f, w * 0.48f, w * 0.62f, w * 0.6f, w * 0.68f)
        lineTo(w * 0.7f, w * 0.58f)
        lineTo(w * 0.88f, w * 0.64f)
        lineTo(w * 0.88f, w * 0.8f)
        cubicTo(w * 0.88f, w * 0.86f, w * 0.84f, w * 0.9f, w * 0.78f, w * 0.9f)
        cubicTo(w * 0.42f, w * 0.88f, w * 0.12f, w * 0.58f, w * 0.1f, w * 0.24f)
        cubicTo(w * 0.1f, w * 0.17f, w * 0.15f, w * 0.12f, w * 0.22f, w * 0.12f)
        close()
    }
    drawPath(path, color, style = Stroke(width = w * 0.08f, join = StrokeJoin.Round))
}

fun DrawScope.drawMessage(color: Color) {
    val w = size.width
    val stroke = Stroke(width = w * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawRoundRect(color, Offset(w * 0.1f, w * 0.16f), Size(w * 0.8f, w * 0.54f), CornerRadius(w * 0.12f), style = stroke)
    drawPath(Path().apply { moveTo(w * 0.3f, w * 0.7f); lineTo(w * 0.24f, w * 0.88f); lineTo(w * 0.46f, w * 0.7f) }, color, style = stroke)
}
