package io.github.sergek76.looptimer

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin
import kotlin.random.Random

// Гости пасхалки. Всё рисуется линиями и фигурами, без картинок.
// Комета — регулярно; спутник и космонавт — изредка; красный кабриолет — один раз после 2 минут;
// сова выглядывает из-за края раз в 5 ± 1,5 минуты.

enum class VisitorKind { COMET, SATELLITE, ASTRONAUT, ROADSTER }

/** Пролёт по дуге: from → to через изгиб. Координаты в долях экрана (0..1), время в секундах. */
data class Flyby(
    val kind: VisitorKind,
    val start: Float,
    val duration: Float,
    val from: Offset,
    val to: Offset,
    val bend: Float,
    val upsideDown: Boolean = false // машина: колёсами вверх или вниз — случайно, как и путь
)

const val ROADSTER_AFTER_SECONDS = 120f
const val OWL_SHOW_SECONDS = 7f

fun randomFlyby(kind: VisitorKind, now: Float, random: Random = Random): Flyby {
    // старт за случайным краем экрана, финиш — за противоположным
    val horizontal = random.nextBoolean()
    val forward = random.nextBoolean()
    val a = 0.1f + random.nextFloat() * 0.8f
    val b = 0.1f + random.nextFloat() * 0.8f
    val (from, to) = if (horizontal) {
        Offset(if (forward) -0.12f else 1.12f, a) to Offset(if (forward) 1.12f else -0.12f, b)
    } else {
        Offset(a, if (forward) -0.12f else 1.12f) to Offset(b, if (forward) 1.12f else -0.12f)
    }
    val duration = when (kind) {
        // медленно: через весь экран за 18–30 секунд
        VisitorKind.COMET -> 18f + random.nextFloat() * 6f
        VisitorKind.SATELLITE -> 30f
        VisitorKind.ASTRONAUT -> 30f
        VisitorKind.ROADSTER -> 26f
    }
    // изгиб: от почти прямой до заметной дуги (вершина дуги отходит от прямой до ~30% длины пути),
    // чаще умеренный; сторона изгиба случайная
    val strength = random.nextFloat().let { it * it } * 0.6f
    val bend = if (random.nextBoolean()) strength else -strength
    return Flyby(kind, now, duration, from, to, bend = bend, upsideDown = random.nextBoolean())
}

private fun Flyby.point(progress: Float, size: Size): Offset {
    val p = progress.coerceIn(0f, 1f)
    val mid = (from + to) / 2f
    val dir = to - from
    val control = mid + Offset(-dir.y, dir.x) * bend // изгиб перпендикулярно пути
    val q = 1f - p
    val n = from * (q * q) + control * (2f * q * p) + to * (p * p)
    return Offset(n.x * size.width, n.y * size.height)
}

/** scale — размер гостя: 1 в пасхалке, меньше на карточке таймера (там они «далеко»). */
fun DrawScope.drawFlyby(flyby: Flyby, now: Float, scale: Float = 1f) {
    val p = (now - flyby.start) / flyby.duration
    if (p < 0f || p > 1f) return
    val pos = flyby.point(p, size)
    when (flyby.kind) {
        VisitorKind.COMET -> drawComet(flyby, p, pos)
        VisitorKind.SATELLITE -> rotate(p * 180f, pos) { drawSatellite(pos, 1.3.dp.toPx() * scale) }
        VisitorKind.ASTRONAUT -> rotate(p * 540f, pos) { drawAstronaut(pos, 1.5.dp.toPx() * scale) }
        VisitorKind.ROADSTER -> {
            // корпус — по направлению полёта, носом вперёд; колёсами вверх или вниз — случайно на каждый пролёт
            val ahead = flyby.point(p + 0.003f, size) - flyby.point(p - 0.003f, size)
            val heading = Math.toDegrees(atan2(ahead.y, ahead.x).toDouble()).toFloat()
            // сторона выбирается один раз на весь пролёт: на изгибе пути машина не переворачивается
            val movingLeft = flyby.to.x < flyby.from.x
            val tilt = (if (movingLeft) heading - 180f else heading) + sin(p * PI.toFloat() * 2f) * 6f
            rotate(tilt, pos) {
                scale(if (movingLeft) -1f else 1f, if (flyby.upsideDown) -1f else 1f, pivot = pos) {
                    drawRoadster(pos, 1.2.dp.toPx() * scale)
                }
            }
        }
    }
}

// Комета: хвост повторяет изгиб пути, сужается и тает
private fun DrawScope.drawComet(flyby: Flyby, p: Float, head: Offset) {
    val steps = 24
    var previous = head
    for (k in 1..steps) {
        val point = flyby.point(p - k * 0.008f, size)
        val fade = 1f - k / steps.toFloat()
        drawLine(
            color = Color(0xFFBAE6FD).copy(alpha = 0.45f * fade),
            start = previous,
            end = point,
            strokeWidth = 5.dp.toPx() * fade + 0.5f,
            cap = StrokeCap.Round
        )
        previous = point
    }
    drawCircle(
        brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE).copy(alpha = 0.6f), Color.Transparent), head, 11.dp.toPx()),
        radius = 11.dp.toPx(),
        center = head
    )
    drawCircle(Color.White, radius = 2.5.dp.toPx(), center = head)
}

private fun DrawScope.drawSatellite(c: Offset, u: Float) {
    val panel = Color(0xFF1E40AF)
    val grid = Color(0xFF93C5FD).copy(alpha = 0.6f)
    for (side in listOf(-1f, 1f)) {
        val left = if (side < 0) c.x - 20 * u else c.x + 6 * u
        drawRect(panel, Offset(left, c.y - 3 * u), Size(14 * u, 6 * u))
        for (i in 1..3) {
            val x = left + i * 3.5f * u
            drawLine(grid, Offset(x, c.y - 3 * u), Offset(x, c.y + 3 * u), 0.6f * u)
        }
        drawLine(Color.LightGray, Offset(c.x + side * 4 * u, c.y), Offset(c.x + side * 6 * u, c.y), u)
    }
    drawRect(Color(0xFFD4A017), Offset(c.x - 4 * u, c.y - 4 * u), Size(8 * u, 8 * u))
    drawLine(Color.LightGray, Offset(c.x, c.y - 4 * u), Offset(c.x, c.y - 9 * u), 0.7f * u)
    drawCircle(Color(0xFFF87171), radius = 1.2f * u, center = Offset(c.x, c.y - 9.5f * u))
}

private fun DrawScope.drawAstronaut(c: Offset, u: Float) {
    val suit = Color(0xFFF1F5F9)
    drawRoundRect(Color(0xFF94A3B8), Offset(c.x - 6 * u, c.y - 5 * u), Size(12 * u, 12 * u), CornerRadius(2 * u))
    // руки и ноги
    drawLine(suit, Offset(c.x - 5 * u, c.y - 2 * u), Offset(c.x - 10 * u, c.y + 3 * u), 3 * u, StrokeCap.Round)
    drawLine(suit, Offset(c.x + 5 * u, c.y - 2 * u), Offset(c.x + 10 * u, c.y - 6 * u), 3 * u, StrokeCap.Round)
    drawLine(suit, Offset(c.x - 2.5f * u, c.y + 8 * u), Offset(c.x - 4 * u, c.y + 14 * u), 3.2f * u, StrokeCap.Round)
    drawLine(suit, Offset(c.x + 2.5f * u, c.y + 8 * u), Offset(c.x + 5 * u, c.y + 13 * u), 3.2f * u, StrokeCap.Round)
    drawRoundRect(suit, Offset(c.x - 5 * u, c.y - 4 * u), Size(10 * u, 13 * u), CornerRadius(3 * u))
    drawCircle(suit, radius = 5.5f * u, center = Offset(c.x, c.y - 8 * u))
    drawCircle(Color(0xFFF59E0B), radius = 3.6f * u, center = Offset(c.x, c.y - 8 * u))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = 1f * u, center = Offset(c.x - 1.3f * u, c.y - 9.3f * u))
}

// Красный кабриолет с космонавтом за рулём (смотрит вправо; влево — зеркалим снаружи)
private fun DrawScope.drawRoadster(c: Offset, u: Float) {
    translate(c.x - 32 * u, c.y) {
        val red = Color(0xFFDC2626)
        val body = Path().apply {
            moveTo(0f, 5 * u)
            lineTo(1 * u, -1 * u)
            lineTo(18 * u, -3 * u)
            lineTo(30 * u, -3.5f * u)
            lineTo(46 * u, -3 * u)
            lineTo(62 * u, 0f)
            lineTo(64 * u, 4 * u)
            lineTo(62 * u, 6 * u)
            lineTo(2 * u, 6 * u)
            close()
        }
        // космонавт ближе к центру машины, смотрит вперёд, рука тянется к рулю
        drawRoundRect(Color(0xFFF1F5F9), Offset(28 * u, -9 * u), Size(6 * u, 7 * u), CornerRadius(2 * u))
        drawCircle(Color(0xFFF1F5F9), radius = 4 * u, center = Offset(31 * u, -12 * u))
        drawCircle(Color(0xFF0F172A), radius = 2.6f * u, center = Offset(32.2f * u, -12 * u))
        drawLine(Color(0xFFF1F5F9), Offset(32 * u, -6 * u), Offset(39 * u, -4.5f * u), 2 * u, StrokeCap.Round)
        // лобовое стекло наклонено назад, к водителю
        drawLine(Color(0xFF94A3B8), Offset(46 * u, -3 * u), Offset(39 * u, -10 * u), 1.2f * u, StrokeCap.Round)
        drawPath(body, red)
        drawLine(Color(0xFFF87171), Offset(4 * u, -0.5f * u), Offset(58 * u, 0.5f * u), 0.8f * u)
        drawCircle(Color(0xFFFDE68A), radius = 1.1f * u, center = Offset(62 * u, 2 * u))
        for (x in listOf(14f, 52f)) {
            drawCircle(Color(0xFF1F2937), radius = 4.2f * u, center = Offset(x * u, 6 * u))
            drawCircle(Color(0xFF9CA3AF), radius = 1.5f * u, center = Offset(x * u, 6 * u))
        }
    }
}

// Сова выглядывает из-за случайной грани (0 — справа, 1 — слева, 2 — снизу, 3 — сверху, вверх ногами).
// along — где на этой грани, в долях (0..1). Выезжает, моргает, наклоняет голову, уезжает.
fun DrawScope.drawOwl(secondsSinceShow: Float, edge: Int, along: Float) {
    val t = secondsSinceShow
    if (t < 0f || t > OWL_SHOW_SECONDS) return
    // голова 100 единиц ≈ 3/4 короткой стороны экрана: видимая часть — не меньше четверти экрана
    val u = minOf(size.width, size.height) * 0.0075f
    val slide = when {
        t < 1f -> easeOut(t)
        t > OWL_SHOW_SECONDS - 1f -> easeOut(OWL_SHOW_SECONDS - t)
        else -> 1f
    }
    val depth = -60f * u + (82f * u) * slide // за гранью → на 22 единицы внутрь экрана
    val center = when (edge % 4) {
        0 -> Offset(size.width - depth, size.height * along)
        1 -> Offset(depth, size.height * along)
        2 -> Offset(size.width * along, size.height - depth)
        else -> Offset(size.width * along, depth)
    }
    val base = if (edge % 4 == 3) 180f else 0f
    val side = if (edge % 4 == 1) 1f else -1f // слева наклон в другую сторону
    val tilt = base + side * (14f - 22f * bump(t, 3.2f, 4.6f))
    val blink = listOf(2.2f, 4.9f, 5.25f).maxOf { bump(t, it, it + 0.22f) }
    // зрачки смотрят к центру экрана (переводим направление в систему повёрнутой головы)
    val toCenter = Offset(size.width / 2f, size.height / 2f) - center
    val len = toCenter.getDistance().coerceAtLeast(1f)
    val r = Math.toRadians(-tilt.toDouble())
    val dx = (toCenter.x / len).toDouble(); val dy = (toCenter.y / len).toDouble()
    val look = Offset(
        (dx * kotlin.math.cos(r) - dy * kotlin.math.sin(r)).toFloat(),
        (dx * kotlin.math.sin(r) + dy * kotlin.math.cos(r)).toFloat()
    ) * 3.5f
    rotate(tilt, center) {
        drawOwlHead(center, u, blink, look)
    }
}

private fun DrawScope.drawOwlHead(c: Offset, u: Float, blink: Float, look: Offset) {
    val brown = Color(0xFF7A5230)
    val face = Color(0xFFC9A27A)
    fun p(x: Float, y: Float) = Offset(c.x + x * u, c.y + y * u)
    for (side in listOf(-1f, 1f)) {
        val tuft = Path().apply {
            val a = p(side * 40f, -26f); val b = p(side * 34f, -62f); val d = p(side * 14f, -38f)
            moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); close()
        }
        drawPath(tuft, brown)
    }
    drawOval(brown, topLeft = p(-50f, -45f), size = Size(100 * u, 90 * u))
    drawCircle(face, radius = 27 * u, center = p(-21f, 2f))
    drawCircle(face, radius = 27 * u, center = p(21f, 2f))
    for (side in listOf(-1f, 1f)) {
        val eye = p(side * 21f, 0f)
        val radius = 16 * u
        drawCircle(Color(0xFFF5C542), radius = radius, center = eye)
        drawCircle(Color(0xFF111827), radius = 8.5f * u, center = eye + look * u)
        drawCircle(Color.White, radius = 2.6f * u, center = eye + look * u + Offset(-3f * u, -3f * u))
        if (blink > 0f) {
            // веко опускается сверху
            val lid = Path().apply { addOval(androidx.compose.ui.geometry.Rect(eye, radius)) }
            clipPath(lid) {
                drawRect(Color(0xFF8B6238), topLeft = Offset(eye.x - radius, eye.y - radius), size = Size(2 * radius, 2 * radius * blink))
            }
        }
    }
    // брови-«галочка» — по ним сову не спутать с котом
    val brow = Color(0xFF5C3A1E)
    drawLine(brow, p(-40f, -20f), p(0f, -9f), 3.5f * u, StrokeCap.Round)
    drawLine(brow, p(40f, -20f), p(0f, -9f), 3.5f * u, StrokeCap.Round)
    val beak = Path().apply {
        val a = p(-7f, 10f); val b = p(7f, 10f); val d = p(0f, 27f)
        moveTo(a.x, a.y); lineTo(b.x, b.y); lineTo(d.x, d.y); close()
    }
    drawPath(beak, Color(0xFFE8A13A))
}

private fun easeOut(x: Float): Float {
    val v = x.coerceIn(0f, 1f)
    return 1f - (1f - v) * (1f - v)
}

/** 0 → 1 → 0 внутри [from, to], плавно */
private fun bump(t: Float, from: Float, to: Float): Float {
    if (t <= from || t >= to) return 0f
    return sin(PI.toFloat() * (t - from) / (to - from))
}
