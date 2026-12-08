package app.emberio.ui

import android.annotation.SuppressLint
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectTapGestures
import java.util.Date
import android.text.format.DateFormat
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.emberio.AppState
import app.emberio.BuildConfig
import app.emberio.LinkStatus
import app.emberio.MugReadings
import app.emberio.MugRepository
import app.emberio.Permissions
import app.emberio.TempFormat
import app.emberio.UnitPref
import app.emberio.ember.FoundMug
import app.emberio.ember.LiquidState
import app.emberio.ember.MugScanner
import app.emberio.ember.TempUnit
import app.emberio.ember.fahrenheitToCelsius
import app.emberio.pebble.WatchProtocol
import app.emberio.service.MugService
import io.rebble.pebblekit2.client.DefaultPebbleInfoRetriever
import io.rebble.pebblekit2.model.ConnectedWatch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

private data class Preset(val name: String, val fahrenheit: Double, val celsius: Double, val glyph: Glyph)

/** Same presets as the watch: a latte drinks cooler than coffee, tea hotter. */
private val PRESETS = listOf(
    Preset("Latte", 130.0, 54.5, Glyph.Latte),
    Preset("Coffee", 135.0, 57.0, Glyph.Coffee),
    Preset("Tea", 140.0, 60.0, Glyph.Tea),
)

private val BATTERY_THRESHOLDS = listOf(0, 10, 15, 20, 25, 30, 40, 50)

private const val WEBSITE = "https://github.com/aleminopuy/emberio"

data class WatchInfo(val name: String, val emberioOpen: Boolean)

data class ScanState(val scanning: Boolean = false, val found: List<FoundMug> = emptyList(), val error: String? = null)

/** Everything the screen shows. */
data class ScreenModel(
    val state: AppState,
    val writeFailed: Boolean = false,
    /** Bluetooth or notifications not allowed yet. */
    val needsPermissions: Boolean = false,
    val canScan: Boolean = true,
    /** Ask to be let off battery optimisation. */
    val askBackground: Boolean = false,
    /** Watches connected through Core's Pebble app (PebbleKit 2). */
    val watches: List<WatchInfo> = emptyList(),
    /** No PebbleKit 2 app: the original Pebble app or Gadgetbridge, over PebbleKit Classic. */
    val usingClassic: Boolean = false,
    val classicOpen: Boolean = false,
    val openingOnWatch: Boolean = false,
    val scan: ScanState = ScanState(),
    /** A target being set with + and −, not sent yet. */
    val pendingTargetC: Double? = null,
    val version: String = BuildConfig.VERSION_NAME,
)

/** Everything the screen can do. */
class ScreenActions(
    val allowPermissions: () -> Unit = {},
    val allowBackground: () -> Unit = {},
    val findMugs: () -> Unit = {},
    val pair: (FoundMug) -> Unit = {},
    val nudgeTarget: (up: Boolean) -> Unit = {},
    val setTarget: (Double) -> Unit = {},
    val heaterOn: () -> Unit = {},
    val heaterOff: () -> Unit = {},
    val setLowBatteryAlert: (Int) -> Unit = {},
    val setReadyAlert: (Boolean) -> Unit = {},
    val setUnitPref: (UnitPref) -> Unit = {},
    val openOnWatch: () -> Unit = {},
    val openWebsite: () -> Unit = {},
    val forget: () -> Unit = {},
)

/** The app's one screen, wired to the repository. */
@SuppressLint("BatteryLife")
@Composable
fun MainScreen(repository: MugRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by repository.state.collectAsStateWithLifecycle()

    // Permissions and battery optimisation can change in Settings while we're away.
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumes++ }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        repository.refreshPermissions()
        MugService.startIfReady(context)
        resumes++
    }
    val needsPermissions = remember(resumes) {
        !Permissions.canConnect(context) || !Permissions.canScan(context) || !Permissions.canNotify(context)
    }
    val canScan = remember(resumes) { Permissions.canScan(context) }
    val exempt = remember(resumes) {
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }

    val watches by remember {
        runCatching { DefaultPebbleInfoRetriever(context.applicationContext).getConnectedWatches() }
            .getOrElse { flowOf(emptyList()) }
            .catch { emit(emptyList()) }
            .flowOn(Dispatchers.IO)
    }.collectAsStateWithLifecycle(initialValue = emptyList<ConnectedWatch>())
    val openOn by repository.bridge.openOn.collectAsState()
    val usingClassic by repository.bridge.usingClassic.collectAsState()
    var opening by remember { mutableStateOf(false) }

    var scan by remember { mutableStateOf(ScanState()) }

    // + and − set a new target a moment after the last press, as on the watch.
    var pending by remember { mutableStateOf<Double?>(null) }
    LaunchedEffect(pending) {
        val value = pending ?: return@LaunchedEffect
        delay(700)
        repository.setTarget(value)
        delay(3000)
        pending = null
    }

    val model = ScreenModel(
        state = state,
        writeFailed = repository.writeFailed,
        needsPermissions = needsPermissions,
        canScan = canScan,
        askBackground = !exempt && state.link != LinkStatus.NO_MUG,
        watches = watches.map { w -> WatchInfo(w.name, openOn.any { it == w.id }) },
        usingClassic = usingClassic,
        classicOpen = usingClassic && openOn.isNotEmpty(),
        openingOnWatch = opening,
        scan = scan,
        pendingTargetC = pending,
    )
    val actions = ScreenActions(
        allowPermissions = { permissionLauncher.launch(Permissions.all()) },
        allowBackground = {
            context.startActivity(
                Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, "package:${context.packageName}".toUri()),
            )
        },
        findMugs = {
            scan = ScanState(scanning = true)
            scope.launch {
                val found = mutableMapOf<String, FoundMug>()
                withTimeoutOrNull(30_000) {
                    MugScanner(context).scan()
                        .catch { scan = scan.copy(error = it.message) }
                        .collect { mug ->
                            found[mug.address] = mug
                            scan = scan.copy(found = found.values.sortedByDescending { it.rssi })
                        }
                }
                scan = scan.copy(scanning = false)
            }
        },
        pair = { mug ->
            repository.pair(mug)
            MugService.startIfReady(context)
        },
        nudgeTarget = { up ->
            val unit = state.displayUnit()
            val stepC = if (unit == TempUnit.FAHRENHEIT) 5.0 / 9.0 else 0.5
            val range = WatchProtocol.rangeTenths(unit).let { WatchProtocol.fromTenths(it.first, unit)..WatchProtocol.fromTenths(it.last, unit) }
            val base = pending ?: state.readings.targetTempC?.takeIf { it > 0 } ?: state.settings.lastTargetC
            pending = (base + if (up) stepC else -stepC).coerceIn(range)
        },
        setTarget = { pending = null; repository.setTarget(it) },
        heaterOn = { pending = null; repository.heaterOn() },
        heaterOff = { pending = null; repository.heaterOff() },
        setLowBatteryAlert = { pct -> repository.updateSettings { it.copy(lowBatteryAlert = pct) } },
        setReadyAlert = { on -> repository.updateSettings { it.copy(readyAlert = on) } },
        setUnitPref = { pref -> repository.updateSettings { it.copy(unitPref = pref) } },
        openOnWatch = {
            opening = true
            scope.launch {
                repository.bridge.openOnWatch()
                opening = false
            }
        },
        openWebsite = { context.startActivity(Intent(Intent.ACTION_VIEW, WEBSITE.toUri())) },
        forget = {
            repository.forget()
            MugService.stop(context)
        },
    )
    EmberioScreen(model, actions)
}

private enum class OpenDialog { Presets, LowBattery, Units, Forget }

/**
 * The screen: the mug on top as the watch shows it (state colour, big temperature, black action
 * bar), then the watch's menu as a list.
 */
@Composable
fun EmberioScreen(model: ScreenModel, actions: ScreenActions) {
    val c = LocalEmberioColors.current
    val state = model.state
    val listState = rememberLazyListState()
    var dialog by remember { mutableStateOf<OpenDialog?>(null) }

    BoxWithConstraints(Modifier.fillMaxSize().background(c.paper)) {
        // On a short screen (a phone on its side) the top scrolls away with the list.
        val heroFixed = maxHeight >= 560.dp
        val notices = model.needsPermissions || model.askBackground
        // "…" opens the presets, as Select does on the watch.
        val onMore: () -> Unit = { dialog = OpenDialog.Presets }

        Column(Modifier.fillMaxSize()) {
            if (heroFixed) Hero(model, actions, onMore)
            LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (!heroFixed) item { Hero(model, actions, onMore) }
                if (notices) item { Notices(model, actions) }
                if (state.link == LinkStatus.NO_MUG) {
                    item { PairSection(model, actions) }
                } else {
                    if (state.connected) item { TemperatureSection(model, actions) }
                    item { AlertsSection(state, actions) { dialog = OpenDialog.LowBattery } }
                    item { DisplaySection(state) { dialog = OpenDialog.Units } }
                    item { PebbleSection(model, actions) }
                    item { WatchfaceSection() }
                    item { MugSection(state) { dialog = OpenDialog.Forget } }
                }
                item { AboutSection(model, actions) }
                item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
            }
        }
    }

    when (dialog) {
        OpenDialog.Presets -> PebbleDialog("Temperature", onDismiss = { dialog = null }) {
            TemperatureRows(model, actions, onDone = { dialog = null })
        }
        OpenDialog.LowBattery -> ChoiceDialog(
            title = "Low battery alert",
            options = BATTERY_THRESHOLDS.map { it to if (it == 0) "Off" else "At $it%" },
            selected = state.settings.lowBatteryAlert,
            onPick = actions.setLowBatteryAlert,
            onDismiss = { dialog = null },
        )
        OpenDialog.Units -> ChoiceDialog(
            title = "Units",
            options = listOf(UnitPref.MUG to "Same as mug", UnitPref.FAHRENHEIT to "Fahrenheit", UnitPref.CELSIUS to "Celsius"),
            selected = state.settings.unitPref,
            onPick = actions.setUnitPref,
            onDismiss = { dialog = null },
        )
        OpenDialog.Forget -> PebbleDialog("Forget ${state.displayName}?", onDismiss = { dialog = null }) {
            TextBlock("Emberio will disconnect from it and stop sending its readings to your watch.")
            MenuRow("Forget", glyph = Glyph.Trash, tile = TileColors.Settings, onClick = { dialog = null; actions.forget() })
            MenuRow("Cancel", onClick = { dialog = null })
        }
        null -> Unit
    }
}

// ---------------------------------------------------------------------------------------------
// The top: the mug as the watch shows it

/** White on the darker state colours, black on the lighter (cooling's blue), for contrast. */
private fun textOn(background: Color): Color = if (background.luminance() > 0.3f) Color.Black else Color.White

@Composable
private fun Hero(model: ScreenModel, actions: ScreenActions, onMore: () -> Unit) {
    val state = model.state
    val bg = stateColor(state)
    val fg = textOn(bg)
    Row(Modifier.fillMaxWidth().background(bg).height(IntrinsicSize.Min)) {
        Column(
            Modifier.weight(1f).statusBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when {
                state.link == LinkStatus.NO_MUG -> Welcome(fg)
                state.connected -> Readings(model, fg)
                else -> Offline(state, fg)
            }
        }
        if (state.connected) {
            Column(
                Modifier.fillMaxHeight().width(72.dp).background(Color.Black).statusBarsPadding().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ActionButton(ActionIcon.Plus, "Warmer", repeat = true) { actions.nudgeTarget(true) }
                ActionButton(ActionIcon.More, "Presets", repeat = false, onStep = onMore)
                ActionButton(ActionIcon.Minus, "Cooler", repeat = true) { actions.nudgeTarget(false) }
            }
        }
    }
}

/**
 * An action bar button. It lights up grey while held; with [repeat] it steps at once and keeps
 * stepping while held (hold to go faster, as on the watch), with a light tick each step.
 */
@Composable
private fun ActionButton(icon: ActionIcon, description: String, repeat: Boolean, onStep: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var pressed by remember { mutableStateOf(false) }
    val step by rememberUpdatedState(onStep)
    Box(
        Modifier
            .size(64.dp)
            .background(if (pressed) PebbleColors.Offline else Color.Transparent, RoundedCornerShape(14.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = description
                role = Role.Button
                onClick { step(); true }
            }
            .pointerInput(repeat) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        val repeater = if (repeat) {
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            step()
                            scope.launch {
                                delay(450)
                                while (true) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                                    step()
                                    delay(110)
                                }
                            }
                        } else {
                            null
                        }
                        val released = tryAwaitRelease()
                        repeater?.cancel()
                        pressed = false
                        if (!repeat && released) step()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) { ActionBarIcon(icon, Color.White, 26.dp) }
}

@Composable
private fun Welcome(fg: Color) {
    MugArt(Modifier.size(128.dp))
    Spacer(Modifier.height(12.dp))
    Text("Emberio", style = PebbleType.Big.copy(fontSize = 44.sp, lineHeight = 48.sp), color = fg)
    Text("Your Ember mug on your Pebble", style = PebbleType.Small, color = fg, textAlign = TextAlign.Center)
}

@Composable
private fun Offline(state: AppState, fg: Color) {
    val context = LocalContext.current
    val (title, hint) = when (state.link) {
        LinkStatus.SEARCHING -> "ASLEEP" to "Pick up your mug to wake it."
        LinkStatus.BLUETOOTH_OFF -> "BLUETOOTH OFF" to "Turn on Bluetooth to reach your mug."
        LinkStatus.NEEDS_SETUP -> "SETUP NEEDED" to "Allow Bluetooth so Emberio can reach your mug."
        else -> "CONNECTING" to "Talking to your mug…"
    }
    // Asleep, the mug shows z's where the steam would be.
    MugArt(Modifier.size(112.dp), top = if (state.link == LinkStatus.SEARCHING) MugTop.Sleep else MugTop.None)
    Spacer(Modifier.height(10.dp))
    Text(title, style = PebbleType.Label, color = fg)
    Text(state.displayName, style = PebbleType.Line, color = fg)
    val last = state.readings.currentTempC
    if (last != null && state.updatedAtMs > 0) {
        val at = DateFormat.getTimeFormat(context).format(Date(state.updatedAtMs))
        Text("Last reading ${TempFormat.format(last, state.displayUnit())} at $at", style = PebbleType.Small, color = fg, textAlign = TextAlign.Center)
    }
    Spacer(Modifier.height(4.dp))
    Text(hint, style = PebbleType.Small, color = fg, textAlign = TextAlign.Center)
}

@Composable
private fun Readings(model: ScreenModel, fg: Color) {
    val state = model.state
    val r = state.readings
    val unit = state.displayUnit()
    val label = if (r.heaterOff) "HEATER OFF" else r.liquidState?.label?.uppercase() ?: ""
    Text(label, style = PebbleType.Label, color = fg)
    val big = with(LocalDensity.current) { 96.dp.toSp() }
    Text(
        r.currentTempC?.let { TempFormat.format(it, unit, withUnit = false) } ?: "--",
        style = PebbleType.Big.copy(fontSize = big, lineHeight = big),
        color = fg,
        maxLines = 1,
        softWrap = false,
    )
    targetLine(state, model.pendingTargetC)?.let { Text(it, style = PebbleType.Line, color = fg, textAlign = TextAlign.Center) }
    val step = drinkStep(r)
    if (step != null || r.batteryPercent != null) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (step != null) {
                val hot = !r.heaterOff && (r.liquidState == LiquidState.HEATING || r.liquidState == LiquidState.PERFECT)
                // The icon's black outline and white body, except on the darkest screens (heater
                // off, offline), where a white outline shows up better.
                val darkScreen = stateColor(state).luminance() < 0.1f
                MugArt(
                    Modifier.size(46.dp),
                    top = if (hot && step > 0) MugTop.Steam else MugTop.None,
                    outline = if (darkScreen) Color.White else Color.Black,
                    body = if (darkScreen) Color.Transparent else Color.White,
                    fill = DRINK_FILL[step],
                )
                Spacer(Modifier.width(6.dp))
                Text(DRINK_LABELS[step], style = PebbleType.Line, color = fg)
            }
            r.batteryPercent?.let { pct ->
                if (step != null) Spacer(Modifier.width(20.dp))
                BatteryArt(pct, r.charging == true, fg, stateColor(state), Modifier.width(36.dp).height(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("$pct%", style = PebbleType.Line, color = fg)
            }
        }
    }
    r.batteryPercent?.let { pct ->
        val detail = state.minutesLeft?.let { m ->
            when {
                r.charging == true && pct >= 100 -> "Fully charged"
                r.charging == true -> "Full in ${TempFormat.duration(m)}"
                else -> "${TempFormat.duration(m)} left"
            }
        } ?: if (r.charging == true) "Charging" else "Working out time left…"
        Text(detail, style = PebbleType.Small, color = fg)
    }
    if (model.writeFailed) {
        Text(
            "The mug didn't take the change. Set it up once in the Ember app, close that app, and try again.",
            style = PebbleType.Small.copy(fontSize = 16.sp, lineHeight = 20.sp),
            color = fg,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/**
 * How full the mug is, in the steps its rough level sensor can tell apart: 0 empty to 4 full.
 * Null while unknown.
 */
private fun drinkStep(r: MugReadings): Int? {
    if (r.liquidState == LiquidState.EMPTY) return 0
    val level = r.liquidLevel ?: return null
    return when {
        level < 10 -> 0
        level < 35 -> 1
        level < 65 -> 2
        level < 90 -> 3
        else -> 4
    }
}

private val DRINK_LABELS = listOf("Empty", "A little left", "Half full", "Mostly full", "Full")
private val DRINK_FILL = listOf(0f, 0.25f, 0.5f, 0.75f, 1f)

/** The watch's line under the temperature: "Heating to 140°F", "Holding 135°F", "Set to 136°F". */
private fun targetLine(state: AppState, pendingC: Double?): String? {
    val unit = state.displayUnit()
    if (pendingC != null) return "Set to ${TempFormat.format(pendingC, unit)}"
    val target = state.readings.targetTempC ?: return null
    if (target <= 0) return "Heater off"
    val t = TempFormat.format(target, unit)
    return when (state.readings.liquidState) {
        LiquidState.HEATING -> "Heating to $t"
        LiquidState.COOLING -> "Cooling to $t"
        LiquidState.PERFECT -> "Holding $t"
        else -> "Target $t"
    }
}

// ---------------------------------------------------------------------------------------------
// The menu

@Composable
private fun Notices(model: ScreenModel, actions: ScreenActions) {
    Column {
        SectionHeader("Needs your OK")
        if (model.needsPermissions) {
            MenuRow(
                "Allow Bluetooth and notifications",
                "Bluetooth reaches your mug. Notifications carry alerts to your Pebble.",
                glyph = Glyph.Bluetooth,
                tile = TileColors.Settings,
                highlighted = true,
                onClick = actions.allowPermissions,
            )
        }
        if (model.askBackground) {
            MenuRow(
                "Stay connected",
                "Let Emberio run in the background, so alerts don't stop. It uses very little battery.",
                glyph = Glyph.Battery,
                glyphLevel = 1f,
                tile = TileColors.Settings,
                highlighted = !model.needsPermissions,
                onClick = actions.allowBackground,
            )
        }
    }
}

@Composable
private fun PairSection(model: ScreenModel, actions: ScreenActions) {
    val scan = model.scan
    Column {
        SectionHeader("Pair your mug")
        TextBlock(
            "Hold the button on the bottom of your mug until its light flashes blue, then tap Find my mug. " +
                "Close the Ember app first: the mug talks to one app at a time.",
        )
        MenuRow(
            if (scan.scanning) "Looking for mugs…" else "Find my mug",
            subtitle = if (scan.scanning) "Hold the button until the light flashes blue" else null,
            glyph = Glyph.Search,
            trailing = if (scan.scanning) Trailing.Busy else Trailing.None,
            highlighted = !scan.scanning && scan.found.isEmpty() && !model.needsPermissions,
            enabled = model.canScan && !scan.scanning,
            onClick = actions.findMugs,
        )
        scan.error?.let { TextBlock(it, color = PebbleColors.Coral) }
        scan.found.forEach { mug ->
            MenuRow(
                mug.name,
                "${mug.model.displayName} · signal ${mug.rssi} dBm",
                glyph = Glyph.Mug,
                trailing = Trailing.Value("Pair"),
                onClick = { actions.pair(mug) },
            )
        }
    }
}

@Composable
private fun TemperatureSection(model: ScreenModel, actions: ScreenActions) {
    Column {
        SectionHeader("Temperature")
        TemperatureRows(model, actions)
    }
}

/** Latte, Coffee, Tea and the heater, as the watch's Temperature menu. */
@Composable
internal fun TemperatureRows(model: ScreenModel, actions: ScreenActions, onDone: () -> Unit = {}) {
    val state = model.state
    val r = state.readings
    val unit = state.displayUnit()
    Column {
        PRESETS.forEach { preset ->
            val celsius = if (unit == TempUnit.FAHRENHEIT) fahrenheitToCelsius(preset.fahrenheit) else preset.celsius
            val chosen = !r.heaterOff && abs((r.targetTempC ?: 0.0) - celsius) < 0.3
            MenuRow(
                preset.name,
                TempFormat.format(celsius, unit),
                glyph = preset.glyph,
                trailing = Trailing.Radio(chosen),
                onClick = { actions.setTarget(celsius); onDone() },
            )
        }
        if (r.heaterOff) {
            MenuRow(
                "Heater on",
                "Back to ${TempFormat.format(state.settings.lastTargetC, unit)}",
                glyph = Glyph.Power,
                onClick = { actions.heaterOn(); onDone() },
            )
        } else {
            MenuRow("Heater off", "Let it cool, save battery", glyph = Glyph.Power, onClick = { actions.heaterOff(); onDone() })
        }
    }
}

@Composable
private fun AlertsSection(state: AppState, actions: ScreenActions, pickLowBattery: () -> Unit) {
    val s = state.settings
    Column {
        SectionHeader("Alerts on your watch")
        MenuRow(
            "Low battery",
            if (s.lowBatteryAlert == 0) "Off" else "At ${s.lowBatteryAlert}%",
            glyph = Glyph.Battery,
            glyphLevel = 0.25f,
            tile = TileColors.Alerts,
            onClick = pickLowBattery,
        )
        MenuRow(
            "Drink ready",
            if (s.readyAlert) "When it reaches your temperature" else "Off",
            glyph = Glyph.Bell,
            tile = TileColors.Alerts,
            trailing = Trailing.Check(s.readyAlert),
            onClick = { actions.setReadyAlert(!s.readyAlert) },
        )
    }
}

@Composable
private fun DisplaySection(state: AppState, pickUnits: () -> Unit) {
    val subtitle = when (state.settings.unitPref) {
        UnitPref.CELSIUS -> "Celsius"
        UnitPref.FAHRENHEIT -> "Fahrenheit"
        UnitPref.MUG -> "Same as mug" + (state.readings.mugUnit?.let { " (${TempFormat.symbol(it)})" } ?: "")
    }
    Column {
        SectionHeader("Display")
        MenuRow("Units", subtitle, glyph = Glyph.Thermometer, tile = TileColors.Settings, onClick = pickUnits)
    }
}

@Composable
private fun PebbleSection(model: ScreenModel, actions: ScreenActions) {
    Column {
        SectionHeader("Pebble")
        when {
            model.usingClassic -> MenuRow(
                "Original Pebble app",
                if (model.classicOpen) "Emberio is open on your watch" else "Install emberio.pbw from it, then open Emberio on your watch",
                glyph = Glyph.Watch,
                tile = TileColors.Watch,
            )
            model.watches.isEmpty() -> MenuRow(
                "No watch connected",
                "Open the Pebble app, and install Emberio from its appstore",
                glyph = Glyph.Watch,
                tile = TileColors.Watch,
            )
            else -> model.watches.forEach { watch ->
                MenuRow(watch.name, if (watch.emberioOpen) "Emberio is open" else "Connected", glyph = Glyph.Watch, tile = TileColors.Watch)
            }
        }
        if (model.usingClassic || model.watches.isNotEmpty()) {
            MenuRow(
                "Open Emberio on watch",
                glyph = Glyph.Launch,
                tile = TileColors.Watch,
                trailing = if (model.openingOnWatch) Trailing.Busy else Trailing.None,
                enabled = !model.openingOnWatch,
                onClick = actions.openOnWatch,
            )
        }
    }
}

@Composable
private fun WatchfaceSection() {
    Column {
        SectionHeader("On your watchface")
        MenuRow(
            "Emberio plugin",
            "Plugin-aware watchfaces can show your drink's temperature, battery and time left. " +
                "In the Pebble app: Settings → Plugins → Complications.",
            glyph = Glyph.Face,
            tile = TileColors.Watch,
        )
    }
}

@Composable
private fun MugSection(state: AppState, confirmForget: () -> Unit) {
    val model = state.settings.mugModel.displayName
    val details = listOfNotNull(model.takeIf { it != state.displayName }, state.readings.firmware?.let { "firmware $it" })
    Column {
        SectionHeader("Mug")
        MenuRow(state.displayName, details.joinToString(" · ").ifEmpty { null }, glyph = Glyph.Mug, tile = TileColors.Settings)
        MenuRow("Forget this mug", "Disconnect, and stop sending readings to your watch", glyph = Glyph.Trash, tile = TileColors.Settings, onClick = confirmForget)
    }
}

@Composable
private fun AboutSection(model: ScreenModel, actions: ScreenActions) {
    Column {
        SectionHeader("About")
        MenuRow("Emberio ${model.version}", "Unofficial and open source. Help on GitHub.", glyph = Glyph.Info, tile = TileColors.Settings, onClick = actions.openWebsite)
    }
}
