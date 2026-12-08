package app.emberio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** A menu section's title, as Pebble's menus head their sections, with room above to set it apart. */
@Composable
fun SectionHeader(text: String) {
    val c = LocalEmberioColors.current
    Text(
        text,
        style = PebbleType.Section,
        color = c.ink,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 26.dp, bottom = 2.dp),
    )
}

/** Working on it: the action bar's three dots, lighting up in turn, instead of a spinner. */
@Composable
fun PebbleDots(color: Color) {
    val t by rememberInfiniteTransition(label = "dots").animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "dot",
    )
    Canvas(Modifier.padding(start = 12.dp).size(width = 30.dp, height = 24.dp)) {
        val d = 6.dp.toPx()
        for (i in 0..2) {
            val lit = t.toInt() == i
            val cx = d / 2 + i * (size.width - d) / 2
            drawRect(
                color.copy(alpha = if (lit) 1f else 0.35f),
                Offset(cx - d / 2, size.height / 2 - d / 2),
                Size(d, d),
            )
        }
    }
}

/** What a row shows on its right. */
sealed interface Trailing {
    data object None : Trailing

    /** A choice among several: filled when chosen. */
    data class Radio(val selected: Boolean) : Trailing

    /** A setting that's on or off. */
    data class Check(val checked: Boolean) : Trailing

    /** Working on it. */
    data object Busy : Trailing

    data class Value(val text: String) : Trailing
}

/**
 * A Pebble menu row: bold title, plain subtitle, an outline glyph. It turns coral while pressed,
 * as the watch highlights the row under its cursor; [highlighted] keeps it coral, for the one
 * thing to do next.
 */
@Composable
fun MenuRow(
    title: String,
    subtitle: String? = null,
    glyph: Glyph? = null,
    glyphLevel: Float = 0.6f,
    trailing: Trailing = Trailing.None,
    tile: Color = TileColors.Temperature,
    highlighted: Boolean = false,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = LocalEmberioColors.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val lit = enabled && onClick != null && (pressed || highlighted)
    val fg = when {
        lit -> c.onHighlight
        !enabled -> c.muted
        else -> c.ink
    }
    var modifier = Modifier
        .fillMaxWidth()
        .background(if (lit) c.highlight else c.paper)
    if (onClick != null) {
        modifier = modifier.clickable(
            interactionSource = interaction,
            indication = null,
            enabled = enabled,
            role = when (trailing) {
                is Trailing.Check -> Role.Checkbox
                is Trailing.Radio -> Role.RadioButton
                else -> Role.Button
            },
            onClick = onClick,
        )
    }
    when (trailing) {
        is Trailing.Check -> modifier = modifier.semantics { toggleableState = ToggleableState(trailing.checked) }
        is Trailing.Radio -> modifier = modifier.semantics { selected = trailing.selected }
        else -> Unit
    }
    Row(
        modifier.heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) {
            // On a coral row the tile turns Rajah, so it still stands out.
            GlyphTile(glyph, tile = if (lit) PebbleColors.Rajah else if (!enabled) PebbleColors.LightGray else tile, level = glyphLevel)
            Spacer(Modifier.width(16.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = PebbleType.RowTitle, color = fg)
            if (subtitle != null) {
                // White on coral needs bold to read well; only rows that stay coral get it, so a
                // press doesn't reflow the row.
                val steady = highlighted && enabled && onClick != null
                Text(subtitle, style = if (steady) PebbleType.RowSubtitle.copy(fontWeight = FontWeight.Bold) else PebbleType.RowSubtitle, color = fg)
            }
        }
        when (trailing) {
            Trailing.None -> Unit
            is Trailing.Radio -> RadioMark(trailing.selected, fg)
            is Trailing.Check -> CheckMark(trailing.checked, fg)
            Trailing.Busy -> PebbleDots(fg)
            is Trailing.Value -> Text(trailing.text, style = PebbleType.RowTitle, color = fg)
        }
    }
}

@Composable
private fun RadioMark(selected: Boolean, color: Color) {
    Canvas(Modifier.padding(start = 12.dp).size(24.dp)) {
        val w = 2.2.dp.toPx()
        drawCircle(color, size.minDimension / 2 - w / 2, style = Stroke(w))
        if (selected) drawCircle(color, size.minDimension / 2 - w * 2.2f)
    }
}

@Composable
private fun CheckMark(checked: Boolean, color: Color) {
    Canvas(Modifier.padding(start = 12.dp).size(24.dp)) {
        val w = 2.2.dp.toPx()
        drawRoundRect(color, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(3.dp.toPx()), style = Stroke(w))
        if (checked) {
            val u = size.width / 24f
            val tick = Path().apply {
                moveTo(6f * u, 12.5f * u)
                lineTo(10.5f * u, 17f * u)
                lineTo(18f * u, 7.5f * u)
            }
            drawPath(tick, color, style = Stroke(w * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** Plain text between rows. */
@Composable
fun TextBlock(text: String, color: Color? = null) {
    val c = LocalEmberioColors.current
    Text(
        text,
        style = PebbleType.Body,
        color = color ?: c.ink,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/**
 * A Pebble-style dialog: a coral title bar like the watch's state screen, then menu rows.
 * [content] lays out the rows.
 */
@Composable
fun PebbleDialog(title: String, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val c = LocalEmberioColors.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .border(2.dp, if (c.dark) c.muted else Color.Black, RoundedCornerShape(8.dp))
                .background(c.paper)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                title,
                style = PebbleType.Line,
                color = Color.White,
                modifier = Modifier.fillMaxWidth().background(PebbleColors.Coral).padding(horizontal = 16.dp, vertical = 14.dp),
            )
            Column(verticalArrangement = Arrangement.Top) { content() }
        }
    }
}

/** One choice from [options]; picking one closes the dialog. */
@Composable
fun <T> ChoiceDialog(title: String, options: List<Pair<T, String>>, selected: T, onPick: (T) -> Unit, onDismiss: () -> Unit) {
    PebbleDialog(title, onDismiss) {
        options.forEach { (value, label) ->
            MenuRow(label, trailing = Trailing.Radio(value == selected), onClick = { onPick(value); onDismiss() })
        }
    }
}
