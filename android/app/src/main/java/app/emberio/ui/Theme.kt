package app.emberio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.DeviceFontFamilyName
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.emberio.AppState
import app.emberio.LinkStatus
import app.emberio.ember.LiquidState

/**
 * Pebble's colours as a Pebble screen shows them: the values `pebble screenshot` colour-corrects
 * the palette to, which the store screenshots, the appstore icon and the launcher icon use too.
 */
object PebbleColors {
    /** Orange: the heating screen, and the icon's background. */
    val Coral = Color(0xFFE66E6B)

    /** Rajah: the icon's steam. */
    val Rajah = Color(0xFFF1AD93)

    /** Vivid Cerulean: cooling. */
    val Cooling = Color(0xFF4CB4DB)

    /** Islamic Green: perfect. */
    val Perfect = Color(0xFF5E9860)

    /** Cobalt Blue: filling. */
    val Filling = Color(0xFF16638D)

    /** Oxford Blue: heater off, empty. */
    val Off = Color(0xFF001E41)

    /** Dark Gray: no live readings. */
    val Offline = Color(0xFF545454)

    /** Light Gray. */
    val LightGray = Color(0xFFABABAB)

    /** Windsor Tan: the drink in the mug drawings. */
    val Drink = Color(0xFF9D5B4D)
}

/**
 * Menu tiles take a colour by what their section is about, one colour per section. None is a
 * mug-state colour (blue, green, navy), so a tile never looks like the mug cooling or full.
 */
object TileColors {
    /** Temperature: the icon's coral. */
    val Temperature = PebbleColors.Coral

    /** Alerts: a golden yellow. */
    val Alerts = Color(0xFFF2C14E)

    /** The watch and watchface: Lavender Indigo, as a Pebble screen shows it. */
    val Watch = Color(0xFF9587D5)

    /** Settings and the mug's details: Light Gray. */
    val Settings = PebbleColors.LightGray
}

/** The screen's colour for what the mug is doing, as on the watch. */
fun stateColor(state: AppState): Color {
    if (state.link == LinkStatus.NO_MUG) return PebbleColors.Coral
    if (!state.connected) return PebbleColors.Offline
    if (state.readings.heaterOff) return PebbleColors.Off
    return when (state.readings.liquidState) {
        LiquidState.HEATING -> PebbleColors.Coral
        LiquidState.COOLING -> PebbleColors.Cooling
        LiquidState.PERFECT -> PebbleColors.Perfect
        LiquidState.FILLING -> PebbleColors.Filling
        else -> PebbleColors.Off
    }
}

/** Paper and ink: white and black like Pebble's menus, swapped in dark mode. */
@Immutable
data class EmberioColors(
    val paper: Color,
    val ink: Color,
    /** Secondary text. */
    val muted: Color,
    /** A pressed or chosen row, as Pebble highlights the menu row under its cursor. */
    val highlight: Color,
    val onHighlight: Color,
    val dark: Boolean,
)

private val LightColors = EmberioColors(
    paper = Color.White,
    ink = Color.Black,
    muted = PebbleColors.Offline,
    highlight = PebbleColors.Coral,
    onHighlight = Color.White,
    dark = false,
)

private val DarkColors = EmberioColors(
    paper = Color.Black,
    ink = Color.White,
    muted = PebbleColors.LightGray,
    highlight = PebbleColors.Coral,
    onHighlight = Color.White,
    dark = true,
)

val LocalEmberioColors = staticCompositionLocalOf { LightColors }

/**
 * Roboto Condensed, which every Android phone has: tall and narrow like Pebble's Gothic, without
 * bundling a font.
 */
val Condensed = FontFamily(
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Normal),
    Font(DeviceFontFamilyName("sans-serif-condensed"), FontWeight.Bold),
)

/** Text styles, named after where Pebble uses the like. */
object PebbleType {
    /** The state over the temperature: "HEATING". */
    val Label = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 18.sp, letterSpacing = 1.5.sp)

    /** The drink's temperature. */
    val Big = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 96.sp, lineHeight = 96.sp)

    /** "Heating to 140°F". */
    val Line = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp)

    /** "58 min left". Bold: white on the state colours needs it to read well. */
    val Small = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp)

    /** Menu section header: "Temperature". */
    val Section = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)

    /** Menu row title: "Latte". */
    val RowTitle = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp)

    /** Menu row subtitle: "130°F". */
    val RowSubtitle = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 22.sp)

    /** Explanations. */
    val Body = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 24.sp)
}

@Composable
fun EmberioTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    // Material components (dialogs) take the same paper, ink and coral. No dynamic colour: the app
    // keeps the watch's look whatever the wallpaper.
    val scheme = if (dark) {
        darkColorScheme(
            primary = PebbleColors.Coral, onPrimary = Color.White,
            background = colors.paper, onBackground = colors.ink,
            surface = colors.paper, onSurface = colors.ink,
            surfaceContainerHigh = colors.paper,
        )
    } else {
        lightColorScheme(
            primary = PebbleColors.Coral, onPrimary = Color.White,
            background = colors.paper, onBackground = colors.ink,
            surface = colors.paper, onSurface = colors.ink,
            surfaceContainerHigh = colors.paper,
        )
    }
    val base = Typography()
    val typography = Typography(
        bodyLarge = base.bodyLarge.copy(fontFamily = Condensed),
        bodyMedium = base.bodyMedium.copy(fontFamily = Condensed),
        bodySmall = base.bodySmall.copy(fontFamily = Condensed),
        titleLarge = base.titleLarge.copy(fontFamily = Condensed, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = Condensed, fontWeight = FontWeight.Bold),
        labelLarge = base.labelLarge.copy(fontFamily = Condensed, fontWeight = FontWeight.Bold),
    )
    CompositionLocalProvider(LocalEmberioColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
