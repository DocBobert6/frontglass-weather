package com.example.ui.navigation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.geocoding.PlaceSearchResult
import com.example.domain.model.FullWeatherState
import com.example.domain.model.Place
import com.example.domain.model.RegionalPoint
import com.example.ui.WeatherViewModel
import com.example.ui.airpollen.AirPollenScreen
import com.example.ui.alerts.AlertsScreen
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgTokens
import com.example.ui.designsystem.LocalBackdrop
import com.example.ui.designsystem.BatteryFillKind
import com.example.ui.designsystem.TICKER_FADE_OUT_MS
import com.example.ui.designsystem.TICKER_GAP_MS
import com.example.ui.designsystem.TICKER_HOLD_MS
import com.example.ui.designsystem.TICKER_POP_IN_MS
import com.example.ui.designsystem.RETRO_TICKER_PERIOD_MS
import com.example.ui.designsystem.TickerForm
import com.example.ui.designsystem.TickerMode
import com.example.ui.designsystem.tickerForm
import com.example.ui.designsystem.batteryFillKind
import com.example.ui.designsystem.batteryLabel
import com.example.ui.designsystem.batteryState
import com.example.ui.designsystem.buildTickerItems
import com.example.ui.designsystem.contentTopPaddingDp
import com.example.ui.designsystem.headerTopOffsetDp
import com.example.ui.designsystem.tickerMode
import com.example.ui.designsystem.NavPillItem
import com.example.ui.designsystem.glassSurface
import com.example.ui.home.HomeScreen
import com.example.ui.radar.engine.RadarEngineTab
import com.example.ui.settings.SettingsScreen
import com.example.ui.sunmoon.SunMoonScreen
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class ScreenDestination(val label: String, val icon: ImageVector) {
    Home("Forecast", FgIcons.Sun),
    Radar("Radar", FgIcons.Map),
    Alerts("Alerts", FgIcons.Warning),
    AirSky("Air Quality", FgIcons.Air),
    Settings("Settings", FgIcons.Settings)
}

/**
 * The Frontglass shell (HIGdroid): opaque grouped content scrolling under
 * floating Liquid Glass chrome — a 52dp header pill (mark, tab title,
 * music toggle on every tab, battery, clock/date), the 56dp tab
 * capsule, and a glass side rail on wide screens. Same five tabs,
 * same order, same destinations and Alerts badge. Sun & Moon is
 * pushed from the Forecast summary (back affordance, header title
 * "Sun & Moon"); the Air Quality tab is air quality only. The ticker
 * is a small bottom-right corner pill above the tab capsule (1.0.4):
 * one fact pops in, holds, fades out, and the next pops in.
 */
@Composable
fun WeatherNavDisplay(
    viewModel: WeatherViewModel,
    weatherState: FullWeatherState?,
    isRefreshing: Boolean,
    selectedPlace: Place?,
    loadError: String?,
    savedPlaces: List<Place>,
    useMetric: Boolean,
    pirateWeatherApiKey: String,
    pirateWeatherWorking: Boolean,
    pirateWeatherAttempted: Boolean,
    regionalPoints: List<RegionalPoint> = emptyList(),
    musicEnabled: Boolean = false,
    onToggleMusic: () -> Unit = {},
    appearance: String = "system",
    onSetAppearance: (String) -> Unit = {},
    design: String = "higdroid",
    onSetDesign: (String) -> Unit = {},
    crtFilterEnabled: Boolean = true,
    onSetCrtFilterEnabled: (Boolean) -> Unit = {},
    musicSet: String = "smooth_jazz",
    onSetMusicSet: (String) -> Unit = {},
    hapticsEnabled: Boolean = true,
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    reduceMotion: Boolean = false,
    onSetReduceMotion: (Boolean) -> Unit = {},
    reduceTransparency: Boolean = false,
    onSetReduceTransparency: (Boolean) -> Unit = {},
    increaseContrast: Boolean = false,
    onSetIncreaseContrast: (Boolean) -> Unit = {},
    radarSmoothing: Boolean = true,
    onSetRadarSmoothing: (Boolean) -> Unit = {},
    groundTruthPollen: Boolean = true,
    onSetGroundTruthPollen: (Boolean) -> Unit = {},
    alertsEnabled: Boolean = false,
    onSetAlertsEnabled: (Boolean) -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onSetRainAlertsEnabled: (Boolean) -> Unit = {},
    pendingDestination: ScreenDestination? = null,
    highlightAlertId: String? = null,
    onPendingDestinationConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var currentDestination by rememberSaveable { mutableStateOf(ScreenDestination.Home) }
    val onNavigate = remember { { destination: ScreenDestination -> currentDestination = destination } }
    LaunchedEffect(pendingDestination) {
        if (pendingDestination != null) {
            currentDestination = pendingDestination
            onPendingDestinationConsumed()
        }
    }
    val activeAlertsCount = weatherState?.activeAlerts?.size ?: 0
    // Sun & Moon pushed over Forecast (1.0.1): not a tab, not half of a
    // segmented Air tab. Back returns to Forecast.
    var showSunMoon by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = showSunMoon) { showSunMoon = false }
    val backdrop = rememberLayerBackdrop()

    // Depthform: layered ground lit from the top (one light
    // source). Other skins: their flat background, unchanged.
    val groundModifier = if (FgTokens.depthform) {
        Modifier.background(
            Brush.verticalGradient(
                listOf(FgTokens.BackgroundTop, FgTokens.Background)
            )
        )
    } else {
        Modifier.background(FgTokens.Background)
    }
    BoxWithConstraints(modifier = modifier.fillMaxSize().then(groundModifier)) {
        val isWideScreen = maxWidth >= 600.dp
        // The header pill sits just under the camera cutout
        // (1.2.1: cutout inset + 2dp; 8dp from the edge with no
        // cutout); the content must clear the same offset or the
        // header covers the place chips (the 1.0.3 bug Robert
        // photographed). headerTopOffsetDp/contentTopPaddingDp
        // are the tested arithmetic.
        val density = LocalDensity.current
        val cutoutTopDp = with(density) {
            WindowInsets.displayCutout.getTop(density).toDp()
        }
        val contentTopPadding = contentTopPaddingDp(
            cutoutTopDp = cutoutTopDp.value,
            headerHeightDp = FgBars.headerHeight.value
        ).dp
        // Content layer: recorded as the glass backdrop. It pads for the
        // header pill at the top and the side rail on wide screens;
        // screens reserve their own bottom clearance (FgBars).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .then(groundModifier)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(
                    top = contentTopPadding,
                    start = if (isWideScreen) FgBars.railWidth + 12.dp else 0.dp
                )
        ) {
            ScreenContent(
                destination = currentDestination,
                viewModel = viewModel,
                weatherState = weatherState,
                isRefreshing = isRefreshing,
                selectedPlace = selectedPlace,
                loadError = loadError,
                savedPlaces = savedPlaces,
                useMetric = useMetric,
                pirateWeatherApiKey = pirateWeatherApiKey,
                pirateWeatherWorking = pirateWeatherWorking,
                pirateWeatherAttempted = pirateWeatherAttempted,
                onNavigate = onNavigate,
                showSunMoon = showSunMoon,
                onShowSunMoon = { showSunMoon = true },
                regionalPoints = regionalPoints,
                appearance = appearance,
                onSetAppearance = onSetAppearance,
                design = design,
                onSetDesign = onSetDesign,
                crtFilterEnabled = crtFilterEnabled,
                onSetCrtFilterEnabled = onSetCrtFilterEnabled,
                musicSet = musicSet,
                onSetMusicSet = onSetMusicSet,
                hapticsEnabled = hapticsEnabled,
                onSetHapticsEnabled = onSetHapticsEnabled,
                reduceMotion = reduceMotion,
                onSetReduceMotion = onSetReduceMotion,
                reduceTransparency = reduceTransparency,
                onSetReduceTransparency = onSetReduceTransparency,
                increaseContrast = increaseContrast,
                onSetIncreaseContrast = onSetIncreaseContrast,
                radarSmoothing = radarSmoothing,
                onSetRadarSmoothing = onSetRadarSmoothing,
                groundTruthPollen = groundTruthPollen,
                onSetGroundTruthPollen = onSetGroundTruthPollen,
                alertsEnabled = alertsEnabled,
                onSetAlertsEnabled = onSetAlertsEnabled,
                rainAlertsEnabled = rainAlertsEnabled,
                onSetRainAlertsEnabled = onSetRainAlertsEnabled,
                highlightAlertId = highlightAlertId
            )
        }

        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            GlassHeader(
                destination = currentDestination,
                showSunMoon = showSunMoon,
                onBackFromSunMoon = { showSunMoon = false },
                place = selectedPlace ?: weatherState?.place,
                musicEnabled = musicEnabled,
                onToggleMusic = onToggleMusic,
                reduceMotion = reduceMotion,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = headerTopOffsetDp(
                            cutoutTopDp.value,
                            FgBars.headerTopMargin.value,
                            FgBars.headerTopMarginNoCutout.value
                        ).dp
                    )
            )
            if (isWideScreen) {
                val wideTickerItems = remember(weatherState, useMetric) {
                    buildTickerItems(weatherState, viewModel.getUnitFormatter())
                }
                if (wideTickerItems.isNotEmpty()) {
                    if (tickerForm(FgTokens.skin) == TickerForm.RETRO_BAR) {
                        RetroTickerBar(
                            items = wideTickerItems,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = FgBars.railWidth + 28.dp,
                                    end = 16.dp,
                                    bottom = FgBars.capsuleBottomMargin
                                )
                        )
                    } else {
                        // Same small bottom-right corner pill as the
                        // phone layout; no capsule to clear on wide
                        // screens, and the rail is on the left, so it
                        // anchors to the bottom margin.
                        TickerPill(
                            items = wideTickerItems,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 16.dp,
                                    bottom = FgBars.capsuleBottomMargin
                                )
                        )
                    }
                }
                GlassRail(
                    currentDestination = currentDestination,
                    activeAlertsCount = activeAlertsCount,
                    onSelect = {
                        showSunMoon = false
                        currentDestination = it
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Start))
                        .padding(
                            start = 12.dp,
                            // Clear the header pill, same offset
                            // as the content layer; bottom margin
                            // matches the raised tab capsule.
                            top = contentTopPadding,
                            bottom = FgBars.capsuleBottomMargin
                        )
                )
            } else {
                // Corner ticker pill (1.0.4): small, bottom-right,
                // above the tab capsule with a clear gap;
                // FgBars.contentBottomPadding always reserves its
                // space so content scrolls clear. On Radar the radar
                // card's bottom padding (12dp + contentBottomPadding)
                // leaves this slot free below the card, so the pill
                // never covers the radar controls.
                val tickerItems = remember(weatherState, useMetric) {
                    buildTickerItems(weatherState, viewModel.getUnitFormatter())
                }
                if (tickerItems.isNotEmpty()) {
                    if (tickerForm(FgTokens.skin) == TickerForm.RETRO_BAR) {
                        // Retro fact bar in the same reserved slot
                        // the pill uses, so content still scrolls
                        // clear of it in every skin.
                        RetroTickerBar(
                            items = tickerItems,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = FgBars.capsuleBottomMargin + FgBars.barHeight + FgBars.tickerGap
                                )
                        )
                    } else {
                        TickerPill(
                            items = tickerItems,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = 16.dp,
                                    bottom = FgBars.capsuleBottomMargin + FgBars.barHeight + FgBars.tickerGap
                                )
                        )
                    }
                }
                GlassTabCapsule(
                    currentDestination = currentDestination,
                    activeAlertsCount = activeAlertsCount,
                    onSelect = {
                        showSunMoon = false
                        currentDestination = it
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = FgBars.capsuleBottomMargin
                        )
                )
            }
        }
    }
}

@Composable
private fun GlassTabCapsule(
    currentDestination: ScreenDestination,
    activeAlertsCount: Int,
    onSelect: (ScreenDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(FgBars.barHeight)
            .glassSurface(shape = FgShapes.pill)
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ScreenDestination.entries.forEach { destination ->
            NavPillItem(
                icon = destination.icon,
                label = destination.label,
                selected = destination == currentDestination,
                badgeCount = if (destination == ScreenDestination.Alerts) {
                    activeAlertsCount.takeIf { it > 0 }
                } else {
                    null
                },
                onClick = { onSelect(destination) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .testTag("nav_bar_${destination.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun GlassRail(
    currentDestination: ScreenDestination,
    activeAlertsCount: Int,
    onSelect: (ScreenDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(FgBars.railWidth)
            .fillMaxHeight()
            .glassSurface(shape = FgShapes.large)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ScreenDestination.entries.forEach { destination ->
            NavPillItem(
                icon = destination.icon,
                label = destination.label,
                selected = destination == currentDestination,
                badgeCount = if (destination == ScreenDestination.Alerts) {
                    activeAlertsCount.takeIf { it > 0 }
                } else {
                    null
                },
                onClick = { onSelect(destination) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("nav_rail_${destination.name.lowercase()}")
            )
        }
    }
}

/**
 * The music toggle is present in the header on every tab and on the
 * pushed Sun & Moon screen (Robert, 1.0.4: "Music icon should still
 * be there" — it was Forecast-only in 1.0.3, so it vanished on
 * Radar). Pure and unit-tested so no tab can lose it again; the
 * title ellipsizes first if width gets tight, never the toggle.
 */
internal fun headerShowsMusic(
    destination: ScreenDestination,
    showSunMoon: Boolean
): Boolean = true

/** Header pill: mark, tab title, music toggle, battery, live clock/date. */
@Composable
private fun GlassHeader(
    destination: ScreenDestination,
    showSunMoon: Boolean = false,
    onBackFromSunMoon: () -> Unit = {},
    place: Place?,
    musicEnabled: Boolean = false,
    onToggleMusic: () -> Unit = {},
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val zoneId = remember(place?.zoneId) {
        runCatching { ZoneId.of(place?.zoneId ?: "") }.getOrDefault(ZoneId.systemDefault())
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(FgBars.headerHeight)
            .glassSurface(shape = FgShapes.pill)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSunMoon) {
            IconButton(onClick = onBackFromSunMoon, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = FgIcons.ChevronLeft,
                    contentDescription = "Back to Forecast",
                    tint = FgTokens.Accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        } else {
            Image(
                painter = painterResource(R.drawable.ic_frontglass_mark),
                contentDescription = "Frontglass Weather",
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = (if (showSunMoon) "Sun & Moon" else destination.label)
                .let { if (FgTokens.retro) it.uppercase() else it },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (FgTokens.retro) FgTokens.Accent else FgTokens.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 8.dp, end = 4.dp)
        )
        if (headerShowsMusic(destination, showSunMoon)) {
            IconButton(onClick = onToggleMusic, modifier = Modifier.size(44.dp)) {
                Icon(
                    // One glyph; blue only while playing, secondary when off.
                    imageVector = FgIcons.MusicNote,
                    contentDescription = if (musicEnabled) "Turn music off" else "Turn music on",
                    tint = if (musicEnabled) FgTokens.Accent else FgTokens.SecondaryLabel,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        BatteryIndicator(reduceMotion = reduceMotion)
        GlassClock(zoneId = zoneId)
    }
}

/**
 * Header battery indicator: replaces the hidden system battery
 * readout while immersive chrome hides the status bar. Shape and
 * colors follow Robert's iOS reference (1.0.4): a solid rounded
 * body on a light gray track with a small nub, fill proportional
 * to the percent — label color normally, red at 20 percent or
 * below, yellow in Low Power Mode. While charging the fill is
 * Otto Launcher's cyan with its soft band of light sweeping left
 * to right through the fill (1500ms per sweep, linear restart,
 * 16ms steps, only while charging; Reduce Motion keeps the cyan
 * fill static). No bolt glyph: cyan plus pulse is the charging
 * signal, and the accessibility label carries it in words.
 * Updates from ACTION_BATTERY_CHANGED and
 * ACTION_POWER_SAVE_MODE_CHANGED — no polling.
 */
@Composable
private fun BatteryIndicator(reduceMotion: Boolean) {
    val context = LocalContext.current
    val powerManager = remember(context) {
        context.getSystemService(android.content.Context.POWER_SERVICE)
            as? android.os.PowerManager
    }
    var battery by remember {
        mutableStateOf<com.example.ui.designsystem.BatteryState?>(null)
    }
    var powerSave by remember {
        mutableStateOf(powerManager?.isPowerSaveMode ?: false)
    }
    DisposableEffect(context) {
        fun readBattery(intent: android.content.Intent?) {
            if (intent == null) return
            battery = batteryState(
                level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1),
                scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1),
                status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1),
                powerSave = powerManager?.isPowerSaveMode ?: false
            )
        }
        val batteryReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, intent: android.content.Intent?) {
                readBattery(intent)
            }
        }
        val powerSaveReceiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, intent: android.content.Intent?) {
                powerSave = powerManager?.isPowerSaveMode ?: false
            }
        }
        val sticky = context.registerReceiver(
            batteryReceiver,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
        )
        context.registerReceiver(
            powerSaveReceiver,
            android.content.IntentFilter(
                android.os.PowerManager.ACTION_POWER_SAVE_MODE_CHANGED
            )
        )
        powerSave = powerManager?.isPowerSaveMode ?: false
        readBattery(sticky)
        onDispose {
            runCatching { context.unregisterReceiver(batteryReceiver) }
            runCatching { context.unregisterReceiver(powerSaveReceiver) }
        }
    }
    // Otto's shimmer driver: a 16ms accumulator sweeping 0 to 1
    // over 1500ms, one-way restart, running only while charging.
    // Declared before the null-battery return so hook order never
    // depends on whether the first broadcast has arrived.
    val chargingPulse = battery?.charging == true && !reduceMotion
    var shimmer by remember { mutableStateOf(0f) }
    LaunchedEffect(chargingPulse) {
        if (chargingPulse) {
            var phase = 0f
            while (true) {
                delay(16L)
                phase = (phase + 16f / 1500f) % 1f
                shimmer = phase
            }
        } else {
            shimmer = 0f
        }
    }

    val state = battery ?: return
    // The live Low Power state always wins over the value captured
    // when the last battery broadcast arrived.
    val displayState = state.copy(powerSave = powerSave)
    val kind = batteryFillKind(displayState)

    val fillColor = when (kind) {
        BatteryFillKind.NORMAL -> FgTokens.Label
        BatteryFillKind.LOW -> FgTokens.SystemRed
        BatteryFillKind.LOW_POWER -> FgTokens.SystemYellow
        // Otto Launcher's charging cyan, winning over every other
        // fill color while plugged in.
        BatteryFillKind.CHARGING -> Color(0xFF00BCD4)
    }
    val trackColor = FgTokens.PanelLight
    val nubColor = FgTokens.SecondaryLabel

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(end = 8.dp)
            .semantics { contentDescription = batteryLabel(displayState) }
    ) {
        Text(
            text = "${displayState.percent}%",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            fontWeight = FontWeight.SemiBold,
            // Red percent only for the low state; yellow percent
            // text would be unreadable, so Low Power keeps the
            // label color and lets the yellow fill speak.
            color = if (kind == BatteryFillKind.LOW) {
                FgTokens.SystemRed
            } else {
                FgTokens.Label
            }
        )
        Spacer(modifier = Modifier.width(4.dp))
        Canvas(modifier = Modifier.size(width = 33.dp, height = 15.dp)) {
            val bodyWidth = 30.dp.toPx()
            val bodyHeight = size.height
            val corner = 4.5.dp.toPx()
            // Light gray track filling the whole body, then the nub.
            drawRoundRect(
                color = trackColor,
                topLeft = Offset.Zero,
                size = Size(bodyWidth, bodyHeight),
                cornerRadius = CornerRadius(corner, corner)
            )
            val nubWidth = 2.5.dp.toPx()
            val nubHeight = 5.5.dp.toPx()
            drawRoundRect(
                color = nubColor,
                topLeft = Offset(
                    bodyWidth + 0.5.dp.toPx(),
                    (bodyHeight - nubHeight) / 2f
                ),
                size = Size(nubWidth, nubHeight),
                cornerRadius = CornerRadius(nubWidth / 2f, nubWidth / 2f)
            )
            // Solid fill clipped to the body's rounded rect, so the
            // left corners stay round, the leading edge is square
            // mid-charge, and the right corners round at 100%.
            val fillWidth = bodyWidth * displayState.percent / 100f
            if (fillWidth > 0f) {
                val bodyPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = bodyWidth,
                            bottom = bodyHeight,
                            cornerRadius = CornerRadius(corner, corner)
                        )
                    )
                }
                clipPath(bodyPath) {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset.Zero,
                        size = Size(fillWidth, bodyHeight)
                    )
                    if (chargingPulse) {
                        // Otto's band: about 4dp wide, white at 0.55
                        // alpha in the middle fading to transparent
                        // at both edges, sweeping left to right
                        // through the fill only.
                        val bandWidth = 4.dp.toPx()
                        val bandCenter =
                            -bandWidth + shimmer * (fillWidth + 2f * bandWidth)
                        val bandLeft = bandCenter - bandWidth / 2f
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                startX = bandLeft,
                                endX = bandLeft + bandWidth
                            ),
                            topLeft = Offset(bandLeft, 0f),
                            size = Size(bandWidth, bodyHeight)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Corner ticker pill (1.0.4, Robert's direction): a small glass
 * pill in the bottom-right corner showing one fact at a time. It
 * pops in (scale from 0.8 with a fade), holds, fades out, and the
 * next fact pops in. Reduce Motion crossfades only, no scale. A
 * single fact pops in once and stays; empty facts mean no pill
 * (the caller checks, and this returns early as a guard).
 */
@Composable
private fun TickerPill(
    items: List<String>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val mode = tickerMode(reduceMotion)
    var index by remember(items) { mutableStateOf(0) }
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.8f) }

    LaunchedEffect(items, mode) {
        index = 0
        while (true) {
            alpha.snapTo(0f)
            scale.snapTo(if (mode == TickerMode.POP_CYCLE) 0.8f else 1f)
            val fadeIn = launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = TICKER_POP_IN_MS.toInt(),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            if (mode == TickerMode.POP_CYCLE) {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = TICKER_POP_IN_MS.toInt(),
                        easing = FastOutSlowInEasing
                    )
                )
            }
            fadeIn.join()
            if (items.size <= 1) break
            delay(TICKER_HOLD_MS)
            alpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = TICKER_FADE_OUT_MS.toInt(),
                    easing = FastOutSlowInEasing
                )
            )
            delay(TICKER_GAP_MS)
            index = (index + 1) % items.size
        }
    }

    if (items.isEmpty()) return

    Box(
        modifier = modifier
            .widthIn(max = 248.dp)
            .height(FgBars.tickerHeight)
            .graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
                // Pop out of the bottom-right corner it lives in.
                transformOrigin = TransformOrigin(1f, 0.5f)
            }
            .glassSurface(shape = FgShapes.pill)
            .padding(horizontal = 14.dp)
            .testTag("ticker_pill"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = items.getOrNull(index) ?: items.first(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            color = FgTokens.Label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Retro ticker bar (1.2.0): Aura's rotating fact bar — full width,
 * ticker blue, 1dp border, one fact every 6 seconds in uppercase.
 * It occupies the same reserved slot as the corner pill (same
 * height, same bottom offset), so the no-cover-content rule holds:
 * scroll padding always reserves this space. Reduce Motion swaps
 * facts instantly instead of fading.
 */
@Composable
private fun RetroTickerBar(
    items: List<String>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    var index by remember(items) { mutableStateOf(0) }
    val alpha = remember { Animatable(1f) }
    LaunchedEffect(items, reduceMotion) {
        index = 0
        if (items.size <= 1) return@LaunchedEffect
        while (true) {
            delay(RETRO_TICKER_PERIOD_MS)
            if (!reduceMotion) {
                alpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 200)
                )
            }
            index = (index + 1) % items.size
            if (!reduceMotion) {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 200)
                )
            }
        }
    }
    if (items.isEmpty()) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FgBars.tickerHeight)
            .background(FgTokens.TickerBlue, FgShapes.medium)
            .border(1.dp, FgTokens.Border, FgShapes.medium)
            .padding(horizontal = 14.dp)
            .testTag("ticker_bar"),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = (items.getOrNull(index) ?: items.first()).uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer { this.alpha = alpha.value }
        )
    }
}

@Composable
private fun GlassClock(zoneId: ZoneId, modifier: Modifier = Modifier) {
    var now by remember(zoneId) { mutableStateOf(ZonedDateTime.now(zoneId)) }
    val timeFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(zoneId)
    }
    val dateFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("EEE MMM d", Locale.US).withZone(zoneId)
    }
    LaunchedEffect(zoneId) {
        while (true) {
            // No seconds shown: wake on the minute boundary only.
            val current = ZonedDateTime.now(zoneId)
            delay(60_000L - current.second * 1000L - current.nano / 1_000_000L + 50L)
            now = ZonedDateTime.now(zoneId)
        }
    }
    Column(modifier = modifier, horizontalAlignment = Alignment.End) {
        Text(
            text = timeFormatter.format(now),
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label
        )
        Text(
            text = dateFormatter.format(now),
            style = MaterialTheme.typography.labelSmall,
            color = FgTokens.SecondaryLabel
        )
    }
}

@Composable
private fun ScreenContent(
    destination: ScreenDestination,
    viewModel: WeatherViewModel,
    weatherState: FullWeatherState?,
    isRefreshing: Boolean,
    selectedPlace: Place?,
    loadError: String?,
    savedPlaces: List<Place>,
    useMetric: Boolean,
    pirateWeatherApiKey: String,
    pirateWeatherWorking: Boolean,
    pirateWeatherAttempted: Boolean,

    onNavigate: (ScreenDestination) -> Unit,
    showSunMoon: Boolean,
    onShowSunMoon: () -> Unit,
    regionalPoints: List<RegionalPoint> = emptyList(),
    appearance: String = "system",
    onSetAppearance: (String) -> Unit = {},
    design: String = "higdroid",
    onSetDesign: (String) -> Unit = {},
    crtFilterEnabled: Boolean = true,
    onSetCrtFilterEnabled: (Boolean) -> Unit = {},
    musicSet: String = "smooth_jazz",
    onSetMusicSet: (String) -> Unit = {},
    hapticsEnabled: Boolean = true,
    onSetHapticsEnabled: (Boolean) -> Unit = {},
    reduceMotion: Boolean = false,
    onSetReduceMotion: (Boolean) -> Unit = {},
    reduceTransparency: Boolean = false,
    onSetReduceTransparency: (Boolean) -> Unit = {},
    increaseContrast: Boolean = false,
    onSetIncreaseContrast: (Boolean) -> Unit = {},
    radarSmoothing: Boolean = true,
    onSetRadarSmoothing: (Boolean) -> Unit = {},
    groundTruthPollen: Boolean = true,
    onSetGroundTruthPollen: (Boolean) -> Unit = {},
    alertsEnabled: Boolean = false,
    onSetAlertsEnabled: (Boolean) -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onSetRainAlertsEnabled: (Boolean) -> Unit = {},
    highlightAlertId: String? = null
) {
    // Callbacks are remembered, not recreated per recomposition: fresh
    // lambdas would make every screen unskippable and recompose the
    // whole Home list on any shell recomposition. The ViewModel
    // instance never changes, so these stay valid.
    val onRefresh = remember(viewModel) { { viewModel.refresh() } }
    val onSelectPlace = remember(viewModel) { { id: String -> viewModel.selectPlace(id) } }
    val onRemovePlace = remember(viewModel) { { id: String -> viewModel.removePlace(id) } }
    val onSearchPlaces = remember(viewModel) { { query: String -> viewModel.searchPlaces(query) } }
    val onClearPlaceSearch = remember(viewModel) { { viewModel.clearPlaceSearch() } }
    val onAddSearchedPlace = remember(viewModel) { { result: PlaceSearchResult -> viewModel.addSearchedPlace(result) } }
    val placeSearchState by viewModel.placeSearchState.collectAsState()
    val groundTruth by viewModel.groundTruth.collectAsState()
    val onUseCurrentLocation = remember(viewModel) { { highAccuracy: Boolean -> viewModel.useCurrentLocation(highAccuracy) } }
    val onSetUseMetric = remember(viewModel) { { metric: Boolean -> viewModel.setUseMetric(metric) } }
    val onSavePirateWeatherApiKey = remember(viewModel) { { key: String -> viewModel.setPirateWeatherApiKey(key) } }
    val onAddPlace = remember(viewModel) { { name: String, state: String, lat: Double, lon: Double -> viewModel.addPlace(name, state, lat, lon) } }
    val onNavigateToAlerts = remember(onNavigate) { { onNavigate(ScreenDestination.Alerts) } }
    // Air Quality tab is air quality only; Sun & Moon is pushed over
    // Forecast from its summary card (1.0.1, no segmented Air/Sun tab).
    val onNavigateToAirPollen = remember(onNavigate) { { onNavigate(ScreenDestination.AirSky) } }
    val onNavigateToSunMoon = remember(onShowSunMoon) { { onShowSunMoon() } }
    val onNavigateToSettings = remember(onNavigate) { { onNavigate(ScreenDestination.Settings) } }
    val onViewOnRadar = remember(onNavigate) { { onNavigate(ScreenDestination.Radar) } }

    if (showSunMoon) {
        SunMoonScreen(
            solar = weatherState?.solar,
            tomorrowSolar = weatherState?.tomorrowSolar,
            lunar = weatherState?.lunar,
            zoneId = weatherState?.place?.zoneId,
            placeName = selectedPlace?.name
        )
        return
    }
    when (destination) {
        ScreenDestination.Home -> HomeScreen(
            state = weatherState,
            isRefreshing = isRefreshing,
            selectedPlace = selectedPlace,
            loadError = loadError,
            savedPlaces = savedPlaces,
            unitFormatter = viewModel.getUnitFormatter(),
            onRefresh = onRefresh,
            onSelectPlace = onSelectPlace,
            onUseCurrentLocation = onUseCurrentLocation,
            onNavigateToAlerts = onNavigateToAlerts,
            onNavigateToAirPollen = onNavigateToAirPollen,
            onNavigateToSunMoon = onNavigateToSunMoon,
            onNavigateToSettings = onNavigateToSettings,
            regionalPoints = regionalPoints
        )

        // Phase 5 cutover: the engine IS the Radar tab. The old
        // RadarScreen is no longer called from anywhere; the file
        // stays in place for the deletion pass.
        ScreenDestination.Radar -> RadarEngineTab(
            place = selectedPlace ?: weatherState?.place,
        )

        ScreenDestination.Alerts -> AlertsScreen(
            alerts = weatherState?.activeAlerts ?: emptyList(),
            fetchedAt = weatherState?.fetchedAt,
            isStale = weatherState?.isStale ?: false,
            placeName = selectedPlace?.name,
            zoneId = runCatching { java.time.ZoneId.of(weatherState?.place?.zoneId ?: "") }
                .getOrDefault(java.time.ZoneId.systemDefault()),
            onViewOnRadar = onViewOnRadar,
            highlightAlertId = highlightAlertId
        )

        ScreenDestination.AirSky -> AirPollenScreen(
            airQuality = weatherState?.airQuality,
            pollen = weatherState?.pollen,
            groundTruth = groundTruth
        )

        ScreenDestination.Settings -> SettingsScreen(
            useMetric = useMetric,
            pirateWeatherApiKey = pirateWeatherApiKey,
            pirateWeatherWorking = pirateWeatherWorking,
            pirateWeatherAttempted = pirateWeatherAttempted,
            savedPlaces = savedPlaces,
            selectedPlaceId = selectedPlace?.id,
            onSetUseMetric = onSetUseMetric,
            onSavePirateWeatherApiKey = onSavePirateWeatherApiKey,

            onSelectPlace = onSelectPlace,
            onAddPlace = onAddPlace,
            onRemovePlace = onRemovePlace,
            placeSearchState = placeSearchState,
            onSearchPlaces = onSearchPlaces,
            onClearPlaceSearch = onClearPlaceSearch,
            onAddSearchedPlace = onAddSearchedPlace,
            appearance = appearance,
            onSetAppearance = onSetAppearance,
            design = design,
            onSetDesign = onSetDesign,
            crtFilterEnabled = crtFilterEnabled,
            onSetCrtFilterEnabled = onSetCrtFilterEnabled,
            musicSet = musicSet,
            onSetMusicSet = onSetMusicSet,
            hapticsEnabled = hapticsEnabled,
            onSetHapticsEnabled = onSetHapticsEnabled,
            reduceMotion = reduceMotion,
            onSetReduceMotion = onSetReduceMotion,
            reduceTransparency = reduceTransparency,
            onSetReduceTransparency = onSetReduceTransparency,
            increaseContrast = increaseContrast,
            onSetIncreaseContrast = onSetIncreaseContrast,
            radarSmoothing = radarSmoothing,
            onSetRadarSmoothing = onSetRadarSmoothing,
            groundTruthPollen = groundTruthPollen,
            onSetGroundTruthPollen = onSetGroundTruthPollen,
            alertsEnabled = alertsEnabled,
            onSetAlertsEnabled = onSetAlertsEnabled,
            rainAlertsEnabled = rainAlertsEnabled,
            onSetRainAlertsEnabled = onSetRainAlertsEnabled
        )
    }
}
