package app.emberio.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.emberio.AppState
import app.emberio.LinkStatus
import app.emberio.MugReadings
import app.emberio.Settings
import app.emberio.ember.FoundMug
import app.emberio.ember.LiquidState
import app.emberio.ember.MugModel
import app.emberio.ember.TempUnit

/** Sample screens, for Android Studio's previews. */
object SampleScreens {
    private val paired = Settings(mugAddress = "AA:BB:CC:DD:EE:FF", mugName = "Ember Mug 2", mugModel = MugModel.MUG_2_10OZ)
    private val watch = listOf(WatchInfo("Pebble Time 2", emberioOpen = true))

    private fun live(liquid: LiquidState, tempC: Double, targetC: Double, battery: Int, minutes: Int?, level: Int, charging: Boolean = false) = ScreenModel(
        state = AppState(
            link = LinkStatus.CONNECTED,
            readings = MugReadings(
                name = "Ember Mug 2",
                currentTempC = tempC,
                targetTempC = targetC,
                mugUnit = TempUnit.FAHRENHEIT,
                liquidState = liquid,
                liquidLevel = level,
                batteryPercent = battery,
                charging = charging,
                firmware = "1.2.81",
            ),
            minutesLeft = minutes,
            settings = paired,
        ),
        watches = watch,
    )

    val heating = live(LiquidState.HEATING, 53.6, 60.0, 72, 58, level = 93)
    val perfect = live(LiquidState.PERFECT, 57.2, 57.2, 46, 37, level = 50)
    val cooling = live(LiquidState.COOLING, 63.0, 57.2, 88, 71, level = 76)
    val charging = live(LiquidState.EMPTY, 21.0, 0.0, 64, 34, level = 0, charging = true)
    val searching = ScreenModel(
        state = heating.state.copy(link = LinkStatus.SEARCHING, updatedAtMs = 1_796_558_520_000),
        watches = watch,
    )
    val newUser = ScreenModel(
        state = AppState(link = LinkStatus.NO_MUG),
        needsPermissions = true,
    )
    val pairing = ScreenModel(
        state = AppState(link = LinkStatus.NO_MUG),
        scan = ScanState(scanning = false, found = listOf(FoundMug("AA:BB:CC:DD:EE:FF", "Ember Mug 2", MugModel.MUG_2_10OZ, -58))),
    )

    val all = listOf(
        "heating" to heating,
        "perfect" to perfect,
        "cooling" to cooling,
        "charging" to charging,
        "searching" to searching,
        "new" to newUser,
        "pairing" to pairing,
    )
}

@Preview(name = "Heating", widthDp = 400, heightDp = 860)
@Composable
private fun HeatingPreview() = EmberioTheme(dark = false) { EmberioScreen(SampleScreens.heating, ScreenActions()) }

@Preview(name = "Perfect, dark", widthDp = 400, heightDp = 860)
@Composable
private fun PerfectDarkPreview() = EmberioTheme(dark = true) { EmberioScreen(SampleScreens.perfect, ScreenActions()) }

@Preview(name = "Searching", widthDp = 400, heightDp = 860)
@Composable
private fun SearchingPreview() = EmberioTheme(dark = false) { EmberioScreen(SampleScreens.searching, ScreenActions()) }

@Preview(name = "Presets from …", widthDp = 400, heightDp = 860)
@Composable
private fun PresetsPreview() = EmberioTheme(dark = false) {
    EmberioScreen(SampleScreens.heating, ScreenActions())
    PebbleDialog("Temperature", onDismiss = {}) { TemperatureRows(SampleScreens.heating, ScreenActions()) }
}

@Preview(name = "New user", widthDp = 400, heightDp = 860)
@Composable
private fun NewUserPreview() = EmberioTheme(dark = false) { EmberioScreen(SampleScreens.newUser, ScreenActions()) }
