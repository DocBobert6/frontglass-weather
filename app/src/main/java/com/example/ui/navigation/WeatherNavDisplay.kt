package com.example.ui.navigation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.UnitFormatter
import com.example.data.geocoding.PlaceSearchResult
import com.example.data.mapper.pressureDescriptor
import com.example.data.mapper.visibilityDescriptor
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
import com.example.ui.designsystem.NavPillItem
import com.example.ui.designsystem.PillSegmentedControl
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
 * clock/date, music toggle), a 40dp ticker pill 12dp above the 56dp tab
 * capsule, and a glass side rail on wide screens. Same five tabs, same
 * order, same destinations and Alerts badge.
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
    val unitFormatter = viewModel.getUnitFormatter()
    val tickerItems = remember(weatherState, useMetric) {
        buildTickerItems(weatherState, unitFormatter)
    }
    val tickerVisible = tickerItems.isNotEmpty()
    var tickerIndex by remember(tickerItems) { mutableStateOf(0) }
    LaunchedEffect(tickerItems) {
        while (tickerItems.size > 1) {
            delay(6000)
            tickerIndex = (tickerIndex + 1) % tickerItems.size
        }
    }
    val tickerText = tickerItems.getOrNull(tickerIndex) ?: tickerItems.firstOrNull()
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
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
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
                tickerVisible = tickerVisible,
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
                place = selectedPlace ?: weatherState?.place,
                musicEnabled = musicEnabled,
                onToggleMusic = onToggleMusic,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
            if (isWideScreen) {
                GlassRail(
                    currentDestination = currentDestination,
                    activeAlertsCount = activeAlertsCount,
                    onSelect = { currentDestination = it },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Bottom))
                        .padding(start = 12.dp, top = FgBars.headerHeight + 18.dp, bottom = 12.dp)
                )
                if (tickerVisible && tickerText != null) {
                    GlassTicker(
                        text = tickerText,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = FgBars.railWidth + 28.dp, end = 16.dp, bottom = 12.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (tickerVisible && tickerText != null) {
                        GlassTicker(text = tickerText)
                    }
                    GlassTabCapsule(
                        currentDestination = currentDestination,
                        activeAlertsCount = activeAlertsCount,
                        onSelect = { currentDestination = it }
                    )
                }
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
        Image(
            painter = painterResource(R.drawable.ic_frontglass_mark),
            contentDescription = "Frontglass Weather",
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = destination.label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 10.dp, end = 8.dp)
        )
        if (destination == ScreenDestination.Home) {
            IconButton(onClick = onToggleMusic) {
                Icon(
                    imageVector = if (musicEnabled) FgIcons.MusicNote else FgIcons.MusicOff,
                    contentDescription = if (musicEnabled) "Turn music off" else "Turn music on",
                    tint = if (musicEnabled) FgTokens.Accent else FgTokens.SecondaryLabel,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        GlassClock(zoneId = zoneId)
    }
}

@Composable
private fun GlassClock(zoneId: ZoneId, modifier: Modifier = Modifier) {
    var now by remember(zoneId) { mutableStateOf(ZonedDateTime.now(zoneId)) }
    val timeFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US).withZone(zoneId)
    }
    val dateFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("EEE MMM d", Locale.US).withZone(zoneId)
    }
    LaunchedEffect(zoneId) {
        while (true) {
            delay(1000)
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

/** Ticker pill: one loaded-data fact at a time, 6-second rotation in the shell. */
@Composable
private fun GlassTicker(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(FgBars.tickerHeight)
            .glassSurface(shape = FgShapes.pill),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = FgTokens.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

/**
 * Ticker facts from the loaded weather only. A missing fact is skipped —
 * never "--", never an invented value. No humidity item: it already
 * lives in the detail grid.
 */
private fun buildTickerItems(
    state: FullWeatherState?,
    unitFormatter: UnitFormatter
): List<String> {
    val current = state?.current ?: return emptyList()
    val items = mutableListOf<String>()
    current.visibilityM?.let {
        val desc = visibilityDescriptor(it)?.let { d -> " ($d)" } ?: ""
        items.add("Visibility: ${unitFormatter.formatVisibility(it)}$desc")
    }
    current.pressurePa?.let {
        val desc = pressureDescriptor(it)?.let { d -> " ($d)" } ?: ""
        items.add("Barometric pressure: ${unitFormatter.formatPressure(it)}$desc")
    }
    current.windMs?.let {
        items.add("Wind: ${unitFormatter.formatWindSpeed(it)}")
    }
    current.dewPointC?.let {
        items.add("Dew point: ${unitFormatter.formatTemperature(it)}")
    }
    return items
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
    tickerVisible: Boolean,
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
    alertsEnabled: Boolean = false,
    onSetAlertsEnabled: (Boolean) -> Unit = {},
    rainAlertsEnabled: Boolean = false,
    onSetRainAlertsEnabled: (Boolean) -> Unit = {},
    highlightAlertId: String? = null
) {
    // Callbacks are remembered, not recreated per recomposition: the
    // 6-second ticker rotation recomposes the shell above this, and
    // fresh lambdas would make every screen unskippable - the whole Home
    // list (hero, 48-hour strip, 14-day outlook, regional map) would
    // recompose every 6 seconds and stutter any scroll in flight. The
    // ViewModel instance never changes, so these stay valid.
    val onRefresh = remember(viewModel) { { viewModel.refresh() } }
    val onSelectPlace = remember(viewModel) { { id: String -> viewModel.selectPlace(id) } }
    val onRemovePlace = remember(viewModel) { { id: String -> viewModel.removePlace(id) } }
    val onSearchPlaces = remember(viewModel) { { query: String -> viewModel.searchPlaces(query) } }
    val onClearPlaceSearch = remember(viewModel) { { viewModel.clearPlaceSearch() } }
    val onAddSearchedPlace = remember(viewModel) { { result: PlaceSearchResult -> viewModel.addSearchedPlace(result) } }
    val placeSearchState by viewModel.placeSearchState.collectAsState()
    val onUseCurrentLocation = remember(viewModel) { { highAccuracy: Boolean -> viewModel.useCurrentLocation(highAccuracy) } }
    val onSetUseMetric = remember(viewModel) { { metric: Boolean -> viewModel.setUseMetric(metric) } }
    val onSavePirateWeatherApiKey = remember(viewModel) { { key: String -> viewModel.setPirateWeatherApiKey(key) } }
    val onAddPlace = remember(viewModel) { { name: String, state: String, lat: Double, lon: Double -> viewModel.addPlace(name, state, lat, lon) } }
    val onNavigateToAlerts = remember(onNavigate) { { onNavigate(ScreenDestination.Alerts) } }
    // The AirSky destination carries two tabs; each Home summary card
    // retargets the tab before navigating, so the Sun & Moon card lands
    // on the Sun & Moon tab instead of the Air tab (B-1).
    var airSkyInitialTab by rememberSaveable { mutableStateOf(0) } // 0: Air Quality, 1: Sun & Moon
    val onNavigateToAirPollen = remember(onNavigate) { { airSkyInitialTab = 0; onNavigate(ScreenDestination.AirSky) } }
    val onNavigateToSunMoon = remember(onNavigate) { { airSkyInitialTab = 1; onNavigate(ScreenDestination.AirSky) } }
    val onNavigateToSettings = remember(onNavigate) { { onNavigate(ScreenDestination.Settings) } }
    val onViewOnRadar = remember(onNavigate) { { onNavigate(ScreenDestination.Radar) } }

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
            tickerVisible = tickerVisible,
            regionalPoints = regionalPoints
        )

        // Phase 5 cutover: the engine IS the Radar tab. The old
        // RadarScreen is no longer called from anywhere; the file
        // stays in place for the deletion pass.
        ScreenDestination.Radar -> RadarEngineTab(
            place = selectedPlace ?: weatherState?.place,
            tickerVisible = tickerVisible
        )

        ScreenDestination.Alerts -> AlertsScreen(
            alerts = weatherState?.activeAlerts ?: emptyList(),
            fetchedAt = weatherState?.fetchedAt,
            isStale = weatherState?.isStale ?: false,
            placeName = selectedPlace?.name,
            zoneId = runCatching { java.time.ZoneId.of(weatherState?.place?.zoneId ?: "") }
                .getOrDefault(java.time.ZoneId.systemDefault()),
            onViewOnRadar = onViewOnRadar,
            tickerVisible = tickerVisible,
            highlightAlertId = highlightAlertId
        )

        ScreenDestination.AirSky -> {
            // Tab switcher or composite view for Air Quality and Sun & Moon
            AirSkyCompositeView(
                weatherState = weatherState,
                selectedPlace = selectedPlace,
                tickerVisible = tickerVisible,
                initialTab = airSkyInitialTab
            )
        }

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
            tickerVisible = tickerVisible,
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
            alertsEnabled = alertsEnabled,
            onSetAlertsEnabled = onSetAlertsEnabled,
            rainAlertsEnabled = rainAlertsEnabled,
            onSetRainAlertsEnabled = onSetRainAlertsEnabled
        )
    }
}

@Composable
private fun AirSkyCompositeView(
    weatherState: FullWeatherState?,
    selectedPlace: Place?,
    tickerVisible: Boolean,
    initialTab: Int = 0
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) } // 0: Air Quality, 1: Sun & Moon
    // A Home summary card can retarget the tab while this view is still
    // composed — apply it, so the card's tab always wins (B-1).
    LaunchedEffect(initialTab) {
        selectedTab = initialTab
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PillSegmentedControl(
            options = listOf("Air Quality", "Sun & Moon"),
            selectedIndex = selectedTab,
            onSelect = { selectedTab = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (selectedTab == 0) {
            AirPollenScreen(
                airQuality = weatherState?.airQuality,
                pollen = weatherState?.pollen,
                tickerVisible = tickerVisible
            )
        } else {
            SunMoonScreen(
                solar = weatherState?.solar,
                tomorrowSolar = weatherState?.tomorrowSolar,
                lunar = weatherState?.lunar,
                tickerVisible = tickerVisible,
                zoneId = weatherState?.place?.zoneId,
                placeName = selectedPlace?.name
            )
        }
    }
}
