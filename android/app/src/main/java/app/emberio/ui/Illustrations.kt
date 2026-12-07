package app.emberio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

// Drawings in the app icon's style: bold black outlines, white fills, Rajah steam. The mug is the
// icon's own (the same shape store/make_art.py draws), so the app and its icon match.

/** What rises from the mug. */
enum class MugTop { Steam, Sleep, None }

/**
 * The icon's mug, filling the largest square that fits, with its body centred and the handle off
 * to the right, as on the icon. [top] is steam, or z's while it sleeps; [teaBag] hangs a tea bag's
 * tag over the rim.
 */
@Composable
fun MugArt(
    modifier: Modifier = Modifier,
    top: MugTop = MugTop.Steam,
    teaBag: Boolean = false,
    outline: Color = Color.Black,
    body: Color = Color.White,
    accent: Color = PebbleColors.Rajah,
    fill: Float = 0f,
) {
    Canvas(modifier) {
        val s = min(size.width, size.height)
        // The body's centre (0.40 across the mug's box) at the middle.
        val origin = Offset((size.width - s) / 2 + 0.10f * s, (size.height - s) / 2)
        drawMug(origin, s, outline, body, if (top == MugTop.Steam) accent else null, fill)
        if (top == MugTop.Sleep) drawSleep(origin, s, accent)
        if (teaBag) drawTeaBag(origin, s, outline, accent)
    }
}

/** Two z's rising from the mug, where the steam would be. */
private fun DrawScope.drawSleep(origin: Offset, s: Float, color: Color) {
    val w = 0.075f * s
    fun z(cx: Float, cy: Float, size: Float) {
        val h = size / 2
        val path = Path().apply {
            moveTo(origin.x + (cx - h) * s, origin.y + (cy - h) * s)
            lineTo(origin.x + (cx + h) * s, origin.y + (cy - h) * s)
            lineTo(origin.x + (cx - h) * s, origin.y + (cy + h) * s)
            lineTo(origin.x + (cx + h) * s, origin.y + (cy + h) * s)
        }
        drawPath(path, color, style = Stroke(w * 0.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    z(0.27f, 0.26f, 0.10f)
    z(0.50f, 0.10f, 0.14f)
}

/** A tea bag's string over the mug's left rim, its tag hanging outside. */
private fun DrawScope.drawTeaBag(origin: Offset, s: Float, outline: Color, accent: Color) {
    val w = 0.075f * s
    fun o(fx: Float, fy: Float) = Offset(origin.x + fx * s, origin.y + fy * s)
    val string = Path().apply {
        moveTo(o(0.30f, 0.62f).x, o(0.30f, 0.62f).y)
        lineTo(o(0.30f, 0.40f).x, o(0.30f, 0.40f).y)
        cubicTo(o(0.30f, 0.26f).x, o(0.30f, 0.26f).y, o(0.12f, 0.24f).x, o(0.12f, 0.24f).y, o(0.08f, 0.44f).x, o(0.08f, 0.44f).y)
    }
    drawPath(string, outline, style = Stroke(w * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val tl = o(-0.03f, 0.44f)
    val tag = Size(0.22f * s, 0.24f * s)
    drawRoundRect(accent, tl, tag, CornerRadius(0.02f * s))
    drawRoundRect(outline, Offset(tl.x + w * 0.35f, tl.y + w * 0.35f), Size(tag.width - w * 0.7f, tag.height - w * 0.7f), CornerRadius(0.02f * s), style = Stroke(w * 0.7f))
}

/**
 * The mug in an s-by-s box at [origin]; geometry as MUG_* in store/make_art.py. [fill] (0 to 1)
 * fills it with a drink up to that height inside.
 */
private fun DrawScope.drawMug(origin: Offset, s: Float, outline: Color, body: Color, steam: Color?, fill: Float = 0f) {
    fun x(f: Float) = origin.x + f * s
    fun y(f: Float) = origin.y + f * s
    val w = 0.075f * s
    // Handle, without the part the body would cover (the body may be hollow).
    clipRect(left = x(0.66f) - w, top = 0f, right = size.width, bottom = size.height) {
        drawRoundRect(
            outline,
            topLeft = Offset(x(0.56f) + w / 2, y(0.47f) + w / 2),
            size = Size(0.30f * s - w, 0.33f * s - w),
            cornerRadius = CornerRadius(0.12f * s - w / 2),
            style = Stroke(w),
        )
    }
    // Body: square rim, rounded base.
    val r = 0.10f * s
    if (body.alpha > 0f) {
        drawPath(roundRectPath(x(0.14f), y(0.36f), x(0.66f), y(0.94f), 0f, r), body)
    }
    if (fill > 0f) {
        // The drink, with a line for its surface.
        val inside = roundRectPath(x(0.14f) + w, y(0.36f) + w, x(0.66f) - w, y(0.94f) - w, 0f, r - w)
        val top = y(0.94f) - w - (0.58f * s - 2 * w) * fill.coerceIn(0f, 1f)
        clipPath(inside) {
            drawRect(PebbleColors.Drink, Offset(x(0.14f), top), Size(0.52f * s, y(0.94f) - top))
        }
        if (fill < 0.97f) drawLine(outline, Offset(x(0.14f) + w, top), Offset(x(0.66f) - w, top), w * 0.55f)
    }
    drawPath(roundRectPath(x(0.14f) + w / 2, y(0.36f) + w / 2, x(0.66f) - w / 2, y(0.94f) - w / 2, 0f, r - w / 2), outline, style = Stroke(w))
    if (steam != null) {
        for (sx in floatArrayOf(0.32f, 0.48f)) {
            val path = Path()
            for (t in 0..12) {
                val px = x(sx + 0.04f * sin(t / 12f * 2 * PI.toFloat()))
                val py = y(0.06f + 0.019f * t)
                if (t == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            drawPath(path, steam, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun roundRectPath(l: Float, t: Float, r: Float, b: Float, topRadius: Float, bottomRadius: Float) = Path().apply {
    addRoundRect(
        RoundRect(
            left = l, top = t, right = r, bottom = b,
            topLeftCornerRadius = CornerRadius(topRadius), topRightCornerRadius = CornerRadius(topRadius),
            bottomRightCornerRadius = CornerRadius(bottomRadius), bottomLeftCornerRadius = CornerRadius(bottomRadius),
        ),
    )
}

/** A Pebble Time showing Emberio's icon: outlined case and straps, coral screen. */
@Composable
fun WatchArt(modifier: Modifier = Modifier, outline: Color = Color.Black, body: Color = Color.White) {
    Canvas(modifier) {
        val s = min(size.width, size.height)
        val o = Offset((size.width - s) / 2, (size.height - s) / 2)
        fun x(f: Float) = o.x + f * s
        fun y(f: Float) = o.y + f * s
        val w = 0.055f * s
        fun box(l: Float, t: Float, r: Float, b: Float, radius: Float, fill: Color) {
            val tl = Offset(x(l) + w / 2, y(t) + w / 2)
            val sz = Size((r - l) * s - w, (b - t) * s - w)
            drawRoundRect(fill, tl, sz, CornerRadius(radius * s))
            drawRoundRect(outline, tl, sz, CornerRadius(radius * s), style = Stroke(w))
        }
        // Straps, then buttons, then the case over their ends.
        box(0.31f, 0.0f, 0.69f, 0.24f, 0.04f, body)
        box(0.31f, 0.76f, 0.69f, 1.0f, 0.04f, body)
        for (by in floatArrayOf(0.33f, 0.47f, 0.61f)) box(0.80f, by, 0.88f, by + 0.07f, 0.015f, body)
        box(0.12f, 0.47f, 0.20f, 0.54f, 0.015f, body)
        box(0.16f, 0.17f, 0.84f, 0.83f, 0.12f, body)
        // The screen, with the icon on it.
        val sl = 0.27f
        val st = 0.30f
        val sw = 0.46f
        drawRect(PebbleColors.Coral, Offset(x(sl), y(st)), Size(sw * s, 0.40f * s))
        drawRect(outline, Offset(x(sl), y(st)), Size(sw * s, 0.40f * s), style = Stroke(w * 0.6f))
        val ms = 0.30f * s
        drawMug(Offset(x(sl) + (sw * s - ms) / 2 + 0.01f * s, y(st) + 0.05f * s), ms, outline, Color.White, PebbleColors.Rajah)
    }
}

/** Small drawings for menu rows, like the watch's launcher icons. */
enum class Glyph { Latte, Coffee, Tea, Mug, Power, Battery, Bell, Thermometer, Watch, Face, Trash, Bluetooth, Search, Info, Launch }

/**
 * A [Glyph] on a coral tile, like a small copy of the app icon: black outlines, white fills,
 * Rajah accents. [tile] is the tile's colour.
 */
@Composable
fun GlyphTile(glyph: Glyph, tile: Color = PebbleColors.Coral, level: Float = 0.6f, size: Dp = 44.dp) {
    Box(
        Modifier.size(size).background(tile, RoundedCornerShape(size * 0.24f)),
        contentAlignment = Alignment.Center,
    ) {
        when (glyph) {
            // The mugs are the icon's own: the Coffee tile is the app icon in small.
            Glyph.Coffee, Glyph.Mug -> MugArt(Modifier.size(size * 0.86f))
            Glyph.Tea -> MugArt(Modifier.size(size * 0.86f), top = MugTop.None, teaBag = true)
            else -> GlyphIcon(glyph, Color.Black, size * 0.68f, level, fill = Color.White, accent = PebbleColors.Rajah)
        }
    }
}

/**
 * A [Glyph] outlined in [color] with Pebble's 2px-at-25px stroke, scaled to [size]. With [fill],
 * closed shapes are filled with it first, and [accent] colours steam, tea tags and the like.
 */
@Composable
fun GlyphIcon(glyph: Glyph, color: Color, size: Dp = 28.dp, level: Float = 0.6f, fill: Color? = null, accent: Color? = null) {
    Canvas(Modifier.size(size)) {
        val u = this.size.minDimension / 24f // drawn on a 24-unit grid
        val w = 2.2f * u
        val stroke = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val accentColor = accent ?: color
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun path(block: Path.() -> Unit) = Path().apply(block)
        fun Path.m(x: Float, y: Float) = moveTo(x * u, y * u)
        fun Path.l(x: Float, y: Float) = lineTo(x * u, y * u)
        fun Path.c(x1: Float, y1: Float, x2: Float, y2: Float, x: Float, y: Float) = cubicTo(x1 * u, y1 * u, x2 * u, y2 * u, x * u, y * u)
        /** Fill (when filling) then outline. */
        fun shape(path: Path) {
            if (fill != null) drawPath(path, fill)
            drawPath(path, color, style = stroke)
        }
        fun rr(l: Float, t: Float, r: Float, b: Float, radius: Float) =
            path { addRoundRect(RoundRect(l * u, t * u, r * u, b * u, CornerRadius(radius * u))) }
        fun solid(l: Float, t: Float, r: Float, b: Float, radius: Float, c: Color = color) =
            drawRoundRect(c, p(l, t), Size((r - l) * u, (b - t) * u), CornerRadius(radius * u))
        fun wisp(x: Float, top: Float, bottom: Float) {
            val mid = (top + bottom) / 2
            drawPath(
                path { m(x, top); c(x + 1.4f, top + 1.2f, x + 1.4f, mid - 0.4f, x, mid); c(x - 1.4f, mid + 0.4f, x - 1.4f, bottom - 1.2f, x, bottom) },
                accentColor,
                style = Stroke(w * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
        /** A mug: body from x0 to x1 (square rim at [top], rounded base at 21.5), handle on the right. */
        fun mug(x0: Float, x1: Float, top: Float) {
            clipRect(left = (x1 - 0.2f) * u) { drawPath(rr(x1 - 2f, top + 2.5f, x1 + 4.5f, top + 9f, 2.8f), color, style = stroke) }
            shape(roundRectPath(x0 * u, top * u, x1 * u, 21.5f * u, 0f, 2.5f * u))
        }
        when (glyph) {
            Glyph.Coffee, Glyph.Mug -> {
                mug(3.5f, 15.5f, 10f)
                wisp(6.8f, 1.8f, 7.6f)
                wisp(12.2f, 1.8f, 7.6f)
            }
            Glyph.Latte -> {
                // A tall glass, with foam on top.
                val glass = path { m(5f, 6f); l(17f, 6f); l(15.8f, 21.5f); l(6.2f, 21.5f); close() }
                if (fill != null) drawPath(glass, fill)
                drawPath(path { m(5.2f, 6f); l(16.8f, 6f); l(16.35f, 11.5f); l(5.65f, 11.5f); close() }, accentColor)
                drawPath(glass, color, style = stroke)
                drawLine(color, p(5.6f, 11.5f), p(16.4f, 11.5f), w * 0.8f)
                wisp(11f, 0.8f, 4.2f)
            }
            Glyph.Tea -> {
                mug(6f, 18f, 10f)
                // The tea bag's string over the rim, its tag hanging outside.
                drawPath(path { m(11f, 15f); l(11f, 10f); c(11f, 7f, 7f, 7f, 4f, 11f); l(4f, 13f) }, color, style = Stroke(w * 0.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                solid(1.5f, 13f, 6.5f, 18.5f, 0.8f, accentColor)
                drawRoundRect(color, p(1.5f, 13f), Size(5f * u, 5.5f * u), CornerRadius(0.8f * u), style = Stroke(w * 0.8f))
            }
            Glyph.Power -> {
                if (fill != null) drawCircle(fill, 7.5f * u, p(12f, 13f))
                drawArc(color, -60f, 300f, false, p(4.5f, 5.5f), Size(15f * u, 15f * u), style = stroke)
                drawLine(color, p(12f, 2.5f), p(12f, 11f), w, StrokeCap.Round)
            }
            Glyph.Battery -> {
                shape(rr(2.5f, 7.5f, 19f, 16.5f, 1.5f))
                solid(19.5f, 10f, 21.8f, 14f, 0.8f)
                val inner = 12.5f * level.coerceIn(0f, 1f)
                if (inner > 0.5f) solid(4.5f, 9.5f, 4.5f + inner, 14.5f, 0.5f, if (fill != null) accentColor else color)
            }
            Glyph.Bell -> {
                shape(path { m(6f, 16f); l(6f, 11f); c(6f, 3.5f, 18f, 3.5f, 18f, 11f); l(18f, 16f); l(20f, 18f); l(4f, 18f); close() })
                drawCircle(color, 1.8f * u, p(12f, 21f))
                if (fill != null) drawArc(accentColor, 200f, 70f, false, p(8f, 6.5f), Size(8f * u, 8f * u), style = Stroke(w * 0.8f, cap = StrokeCap.Round))
            }
            Glyph.Thermometer -> {
                val tube = path { m(10f, 14.5f); l(10f, 5f); c(10f, 2f, 14f, 2f, 14f, 5f); l(14f, 14.5f) }
                if (fill != null) {
                    drawPath(path { m(10f, 15f); l(10f, 5f); c(10f, 2f, 14f, 2f, 14f, 5f); l(14f, 15f); close() }, fill)
                    drawCircle(fill, 4f * u, p(12f, 17.5f))
                }
                drawPath(tube, color, style = stroke)
                drawCircle(color, 4f * u, p(12f, 17.5f), style = stroke)
                drawCircle(accentColor, 1.9f * u, p(12f, 17.5f))
                drawLine(accentColor, p(12f, 9f), p(12f, 16f), w, StrokeCap.Round)
            }
            Glyph.Watch -> {
                shape(rr(8.5f, 1.5f, 15.5f, 6.5f, 1f))
                shape(rr(8.5f, 17.5f, 15.5f, 22.5f, 1f))
                solid(18.6f, 9.5f, 20.5f, 13.5f, 0.6f)
                shape(rr(5f, 5.5f, 19f, 18.5f, 3f))
                solid(8.5f, 9f, 15.5f, 15f, 0.5f, if (fill != null) PebbleColors.Coral else color)
                if (fill != null) drawRect(color, p(8.5f, 9f), Size(7f * u, 6f * u), style = Stroke(w * 0.6f))
            }
            Glyph.Face -> {
                // An octagon, like the watch's Watchfaces icon.
                val pts = listOf(8.5f to 3f, 15.5f to 3f, 21f to 8.5f, 21f to 15.5f, 15.5f to 21f, 8.5f to 21f, 3f to 15.5f, 3f to 8.5f)
                shape(path { pts.forEachIndexed { i, (px, py) -> if (i == 0) m(px, py) else l(px, py) }; close() })
                drawLine(color, p(12f, 12f), p(12f, 7.5f), w, StrokeCap.Round)
                drawLine(color, p(12f, 12f), p(15f, 14f), w, StrokeCap.Round)
            }
            Glyph.Trash -> {
                shape(path { m(5.5f, 6f); l(7f, 21f); l(17f, 21f); l(18.5f, 6f); close() })
                drawLine(color, p(3.5f, 6f), p(20.5f, 6f), w, StrokeCap.Round)
                drawPath(path { m(9f, 6f); l(9f, 3f); l(15f, 3f); l(15f, 6f) }, color, style = stroke)
                drawLine(color, p(10.5f, 10f), p(10.5f, 17f), w, StrokeCap.Round)
                drawLine(color, p(13.5f, 10f), p(13.5f, 17f), w, StrokeCap.Round)
            }
            Glyph.Bluetooth -> {
                if (fill != null) drawCircle(fill, 9.5f * u, p(12f, 12f))
                drawCircle(color, 9.5f * u, p(12f, 12f), style = stroke)
                drawPath(path { m(8.5f, 9f); l(15f, 14.5f); l(12f, 17f); l(12f, 7f); l(15f, 9.5f); l(8.5f, 15f) }, color, style = Stroke(w * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Glyph.Search -> {
                drawLine(color, p(15f, 15f), p(20.5f, 20.5f), w * 1.3f, StrokeCap.Round)
                if (fill != null) drawCircle(fill, 6.5f * u, p(10f, 10f))
                drawCircle(color, 6.5f * u, p(10f, 10f), style = stroke)
                if (fill != null) drawArc(accentColor, 200f, 70f, false, p(6.5f, 6.5f), Size(7f * u, 7f * u), style = Stroke(w * 0.8f, cap = StrokeCap.Round))
            }
            Glyph.Info -> {
                if (fill != null) drawCircle(fill, 9.5f * u, p(12f, 12f))
                drawCircle(color, 9.5f * u, p(12f, 12f), style = stroke)
                drawLine(color, p(12f, 11f), p(12f, 17f), w, StrokeCap.Round)
                drawCircle(color, 1.4f * u, p(12f, 7.3f))
            }
            Glyph.Launch -> {
                shape(path { m(11f, 4.5f); l(4.5f, 4.5f); l(4.5f, 19.5f); l(19.5f, 19.5f); l(19.5f, 13f) })
                drawLine(color, p(11f, 13f), p(20f, 4f), w, StrokeCap.Round)
                drawPath(path { m(14f, 4f); l(20f, 4f); l(20f, 10f) }, color, style = stroke)
            }
        }
    }
}

/** The watch's action bar icons: +, … and −, in [color]. */
enum class ActionIcon { Plus, More, Minus }

@Composable
fun ActionBarIcon(icon: ActionIcon, color: Color, size: Dp = 28.dp) {
    Canvas(Modifier.size(size)) {
        val u = this.size.minDimension / 24f
        val t = 3.6f * u // bar thickness, as the watch's 17px icons
        fun bar(l: Float, top: Float, r: Float, b: Float) = drawRect(color, Offset(l * u, top * u), Size((r - l) * u, (b - top) * u))
        when (icon) {
            ActionIcon.Plus -> {
                bar(3f, 12f - t / u / 2, 21f, 12f + t / u / 2)
                bar(12f - t / u / 2, 3f, 12f + t / u / 2, 21f)
            }
            ActionIcon.Minus -> bar(3f, 12f - t / u / 2, 21f, 12f + t / u / 2)
            ActionIcon.More -> for (cx in floatArrayOf(4f, 12f, 20f)) bar(cx - t / u / 2, 12f - t / u / 2, cx + t / u / 2, 12f + t / u / 2)
        }
    }
}

/** The watch's battery: an outline filled to [percent], with a bolt while [charging]. */
@Composable
fun BatteryArt(percent: Int, charging: Boolean, color: Color, background: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.height * 0.14f
        val body = Size(size.width * 0.88f, size.height)
        drawRoundRect(color, Offset(w / 2, w / 2), Size(body.width - w, body.height - w), CornerRadius(w), style = Stroke(w))
        drawRect(color, Offset(body.width, size.height * 0.3f), Size(size.width - body.width, size.height * 0.4f))
        val inset = w * 2f
        val full = body.width - inset * 2
        val level = (percent.coerceIn(0, 100) / 100f) * full
        if (level > 0f) drawRect(color, Offset(inset, inset), Size(level, size.height - inset * 2))
        if (charging) {
            val cx = body.width / 2
            val h = size.height
            val bolt = Path().apply {
                moveTo(cx + h * 0.10f, h * 0.12f)
                lineTo(cx - h * 0.22f, h * 0.56f)
                lineTo(cx - h * 0.01f, h * 0.56f)
                lineTo(cx - h * 0.10f, h * 0.88f)
                lineTo(cx + h * 0.22f, h * 0.44f)
                lineTo(cx + h * 0.01f, h * 0.44f)
                close()
            }
            drawPath(bolt, background)
            drawPath(bolt, color, style = Stroke(w * 0.6f, join = StrokeJoin.Round))
        }
    }
}
