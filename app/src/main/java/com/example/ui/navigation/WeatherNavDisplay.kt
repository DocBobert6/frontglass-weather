package com.example.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.designsystem.TICKER_ROTATE_MS
import com.example.ui.designsystem.TickerMode
import com.example.ui.designsystem.batteryLabel
import com.example.ui.designsystem.batteryState
import com.example.ui.designsystem.buildTickerItems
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
 * clock/date, music toggle), the 56dp tab capsule, and a glass side
 * rail on wide screens. Same five tabs, same order, same destinations
 * and Alerts badge. Sun & Moon is pushed from the Forecast summary
 * (back affordance, header title "Sun & Moon"); the Air Quality tab is
 * air quality only. Ticker pill floats above the tab capsule (1.0.3).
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

    BoxWithConstraints(modifier = modifier.fillMaxSize().background(FgTokens.Background)) {
        val isWideScreen = maxWidth >= 600.dp
        // Content layer: recorded as the glass backdrop. It pads for the
        // header pill at the top and the side rail on wide screens;
        // screens reserve their own bottom clearance (FgBars).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
                .background(FgTokens.Background)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .padding(
                    top = FgBars.headerHeight + 12.dp,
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
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (isWideScreen) {
                val wideTickerItems = remember(weatherState, useMetric) {
                    buildTickerItems(weatherState, viewModel.getUnitFormatter())
                }
                if (wideTickerItems.isNotEmpty()) {
                    TickerPill(
                        items = wideTickerItems,
                        reduceMotion = reduceMotion,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = FgBars.railWidth + 24.dp,
                                end = 16.dp,
                                bottom = FgBars.capsuleBottomMargin
                            )
                    )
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
                        .padding(start = 12.dp, top = FgBars.headerHeight + 18.dp, bottom = 12.dp)
                )
            } else {
                // Ticker pill (1.0.3) floats above the tab capsule
                // with a clear gap; FgBars.contentBottomPadding
                // always reserves its space so content scrolls clear.
                val tickerItems = remember(weatherState, useMetric) {
                    buildTickerItems(weatherState, viewModel.getUnitFormatter())
                }
                if (tickerItems.isNotEmpty()) {
                    TickerPill(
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

/** Header pill: mark, tab title, music toggle (Forecast), live clock/date. */
@Composable
private fun GlassHeader(
    destination: ScreenDestination,
    showSunMoon: Boolean = false,
    onBackFromSunMoon: () -> Unit = {},
    place: Place?,
    musicEnabled: Boolean = false,
    onToggleMusic: () -> Unit = {},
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
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSunMoon) {
            IconButton(onClick = onBackFromSunMoon) {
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
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = if (showSunMoon) "Sun & Moon" else destination.label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 8.dp)
        )
        if (destination == ScreenDestination.Home && !showSunMoon) {
            IconButton(onClick = onToggleMusic) {
                Icon(
                    // One glyph; blue only while playing, secondary when off.
                    imageVector = FgIcons.MusicNote,
                    contentDescription = if (musicEnabled) "Turn music off" else "Turn music on",
                    tint = if (musicEnabled) FgTokens.Accent else FgTokens.SecondaryLabel,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        BatteryIndicator()
        GlassClock(zoneId = zoneId)
    }
}

/**
 * Header battery indicator (1.0.3): replaces the hidden system
 * battery readout while immersive chrome hides the status bar.
 * Reads ACTION_BATTERY_CHANGED (sticky) and updates on change —
 * no polling. Quiet HIG style: small outline, fill by level,
 * tabular percent, bolt while charging.
 */
@Composable
private fun BatteryIndicator() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var battery by remember { mutableStateOf<com.example.ui.designsystem.BatteryState?>(null) }
    androidx.compose.runtime.DisposableEffect(context) {
        fun read(intent: android.content.Intent?) {
            if (intent == null) return
            battery = batteryState(
                level = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1),
                scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, -1),
                status = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
            )
        }
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(c: android.content.Context?, intent: android.content.Intent?) {
                read(intent)
            }
        }
        val sticky = context.registerReceiver(
            receiver,
            android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
        )
        read(sticky)
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }
    val state = battery ?: return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(end = 10.dp)
            .semantics { contentDescription = batteryLabel(state) }
    ) {
        if (state.charging) {
            Icon(
                imageVector = FgIcons.Bolt,
                contentDescription = null,
                tint = FgTokens.SystemGreen,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = "${state.percent}%",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
            fontWeight = FontWeight.SemiBold,
            color = if (state.percent <= 20 && !state.charging) {
                FgTokens.SystemRed
            } else {
                FgTokens.Label
            }
        )
        Spacer(modifier = Modifier.width(4.dp))
        // Battery outline with level fill and nub.
        Box(
            modifier = Modifier
                .width(25.dp)
                .height(12.dp)
                .background(FgTokens.PanelLight, FgShapes.pill)
                .padding(1.5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(state.percent / 100f)
                    .background(
                        when {
                            state.charging -> FgTokens.SystemGreen
                            state.percent <= 20 -> FgTokens.SystemRed
                            else -> FgTokens.Label
                        },
                        FgShapes.pill
                    )
            )
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .height(6.dp)
                .background(FgTokens.SecondaryLabel, FgShapes.pill)
        )
    }
}

/**
 * Ticker pill (1.0.3): floating Liquid Glass pill above the tab
 * capsule, facts from loaded weather only, text scrolling as a
 * marquee with faded edges. Reduce Motion: static fact rotating on
 * the old 6-second cadence. Empty facts = no pill (caller checks).
 */
@Composable
private fun TickerPill(
    items: List<String>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val mode = tickerMode(reduceMotion)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FgBars.tickerHeight)
            .glassSurface(shape = FgShapes.pill)
            .padding(horizontal = 16.dp)
            .testTag("ticker_pill"),
        contentAlignment = Alignment.CenterStart
    ) {
        when (mode) {
            TickerMode.ROTATE_STATIC -> {
                var index by remember(items) { mutableStateOf(0) }
                LaunchedEffect(items) {
                    while (items.size > 1) {
                        delay(TICKER_ROTATE_MS)
                        index = (index + 1) % items.size
                    }
                }
                Text(
                    text = items.getOrNull(index) ?: items.first(),
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    color = FgTokens.Label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TickerMode.MARQUEE -> {
                val joined = remember(items) { items.joinToString("   •   ") }
                MarqueeText(joined)
            }
        }
    }
}

@Composable
private fun MarqueeText(text: String) {
    // Two copies side by side, translated by one copy width in a
    // linear loop; edges fade via a gradient mask drawn over the
    // pill's glass (alpha gradient in the background colour is
    // wrong over glass, so the text itself fades with a brush).
    var textWidthPx by remember(text) { mutableStateOf(0f) }
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "ticker")
    val offset by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (textWidthPx > 0f) -textWidthPx else 0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = if (textWidthPx > 0f) {
                    (textWidthPx / 60f * 1000f).toInt().coerceAtLeast(4000)
                } else {
                    4000
                },
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "tickerOffset"
    )
    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.graphicsLayer { translationX = offset }
        ) {
            Text(
                text = "$text   •   ",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = FgTokens.Label,
                maxLines = 1,
                softWrap = false,
                onTextLayout = { textWidthPx = it.size.width.toFloat() }
            )
            Text(
                text = "$text   •   ",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = FgTokens.Label,
                maxLines = 1,
                softWrap = false
            )
        }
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
