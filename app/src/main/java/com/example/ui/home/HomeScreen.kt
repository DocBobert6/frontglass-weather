package com.example.ui.home

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.UnitFormatter
import com.example.data.mapper.WeatherMappers
import com.example.data.mapper.pressureDescriptor
import com.example.data.mapper.UvCardState
import com.example.data.mapper.dailyConditionLabel
import com.example.data.mapper.popPercentText
import com.example.data.mapper.uvCardState
import com.example.data.mapper.visibilityDescriptor
import com.example.domain.model.AlertSeverity
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgCard
import com.example.ui.designsystem.FgSectionTitle
import com.example.ui.designsystem.FgTokens
import com.example.ui.designsystem.GlassIconButton
import com.example.domain.model.DailyPoint
import com.example.domain.model.FullWeatherState
import com.example.domain.model.HourlyPoint
import com.example.domain.model.MinutePrecip
import com.example.domain.model.Place
import com.example.domain.model.RegionalPoint
import com.example.domain.model.WeatherCondition
import com.example.ui.theme.InterFamily
import com.example.ui.widget.sentenceCase
import com.example.ui.widget.glyphSafe
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    state: FullWeatherState?,
    isRefreshing: Boolean,
    selectedPlace: Place?,
    loadError: String?,
    savedPlaces: List<Place>,
    unitFormatter: UnitFormatter,
    onRefresh: () -> Unit,
    onSelectPlace: (String) -> Unit,
    onUseCurrentLocation: (Boolean) -> Unit,
    onNavigateToAlerts: () -> Unit,
    onNavigateToAirPollen: () -> Unit,
    onNavigateToSunMoon: () -> Unit,
    onNavigateToSettings: () -> Unit,
    regionalPoints: List<RegionalPoint> = emptyList(),
    modifier: Modifier = Modifier
) {
    // Precise first, coarse fallback: requesting both together shows
    // Android's single precise/approximate chooser. Precise grants a
    // high-accuracy (GPS) fix; approximate grants only coarse, and the
    // fix falls back to balanced accuracy — Current Location keeps
    // working for users who only grant coarse.
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val outcome = WeatherMappers.resolveLocationPermission(
            fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true,
            coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        )
        if (outcome.granted) {
            onUseCurrentLocation(outcome.highAccuracy)
        }
    }

    val listState = rememberLazyListState()

    // Freshness: no fetch yet means no freshness text at all — never the
    // "Updated just now" the empty state used to show for nothing fetched.
    val fetchedAt = state?.fetchedAt
    val freshnessText: String? = when {
        fetchedAt == null -> null
        isRefreshing -> "Refreshing..."
        else -> {
            freshnessLabel((Instant.now().epochSecond - fetchedAt.epochSecond) / 60)
        }
    }
    val freshnessDetail: String? = when {
        freshnessText == null -> null
        state?.isStale == true -> "Cached • $freshnessText"
        else -> freshnessText
    }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_scroll"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            // The classic header lives in the shell now, in normal flow
            // above this list — nothing overlays it — so the list just
            // needs its usual 16dp of breathing room at the top.
            top = 16.dp,
            bottom = FgBars.contentBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Place row: the place pill (with its menu) + location /
        // refresh buttons. This is what the old floating top bar carried;
        // it lives in the list now, under the shell's classic header,
        // so no function is lost and nothing overlays the content.
        item {
            PlaceRow(
                place = state?.place ?: selectedPlace,
                savedPlaces = savedPlaces,
                isRefreshing = isRefreshing,
                onSelectPlace = onSelectPlace,
                onLocationClick = {
                    locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                },
                onAddPlace = onNavigateToSettings,
                onRefresh = onRefresh
            )
        }

        // 2. Offline / Error Banner if any
        if (state?.errorMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = FgIcons.Warning,
                            contentDescription = "Warning",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = sentenceCase(glyphSafe(state.errorMessage)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // No place selected yet, or the load failed with nothing cached:
        // show that state plainly instead of empty cards or invented weather.
        if (selectedPlace == null && state == null) {
            item {
                if (loadError != null) {
                    LoadErrorCard(message = loadError, onRetry = onRefresh)
                } else {
                    NoPlaceCard(
                        onUseCurrentLocation = {
                            locationPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        onAddPlace = onNavigateToSettings
                    )
                }
            }
        }

        // 3. Active Alert Banner (if severe alert is active)
        if (state != null && !state.activeAlerts.isNullOrEmpty()) {
            item {
                val topAlert = state!!.activeAlerts.maxByOrNull { FgColors.severityRank(it.severity) }
                    ?: state.activeAlerts.first()
                // Event + end time, not the raw headline: the headline
                // truncates to "issued Novemb…" and hides the useful part.
                val bannerZone = remember(state?.place?.zoneId) {
                    runCatching { ZoneId.of(state?.place?.zoneId ?: "") }.getOrDefault(ZoneId.systemDefault())
                }
                val bannerTimeFormatter = remember(bannerZone) {
                    DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(bannerZone)
                }
                val bannerEnd = topAlert.ends ?: topAlert.expires
                ActiveAlertBanner(
                    alertTitle = "${topAlert.event} - Ends ${bannerTimeFormatter.format(bannerEnd)}",
                    severity = topAlert.severity,
                    count = state.activeAlerts.size,
                    onClick = onNavigateToAlerts
                )
            }
        }

        // 4-10. Weather sections — only when there is a state to show.
        // With no place and no state, the no-place / error card above is the
        // whole screen; empty cards with dashes would look broken.
        if (state != null) {
        // 4. Hero Section: Current temperature, Condition icon, Feels-like, Hi/Lo
        item {
            HeroWeatherCard(
                state = state,
                unitFormatter = unitFormatter,
                // The freshness detail lives here, under the hi/lo chips.
                // It used to ride in a second top-bar pill, but place +
                // freshness + two buttons cannot fit a 360dp row — the
                // place name truncated to "Current..." — so the top bar is
                // the place pill + buttons only.
                freshnessText = freshnessDetail
            )
        }

        // 5. Minute-Cast Card (60-Minute Precipitation curve)
        item {
            MinuteCastCard(
                minutePoints = state?.minutely60m ?: emptyList(),
                summarySentence = state?.minuteSummary ?: "No precipitation expected for the next 60 minutes."
            )
            // A little extra breathing room before the 48-hour strip:
            // the uniform 16dp list spacing leaves the two cards
            // sitting tight against each other.
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 6. 48-Hour Hourly Forecast Strip
        item {
            HourlyForecastCard(
                hourlyPoints = state?.hourly48h ?: emptyList(),
                unitFormatter = unitFormatter,
                zoneId = runCatching { ZoneId.of(state?.place?.zoneId ?: "") }.getOrDefault(ZoneId.systemDefault()),
                currentTempC = state?.current?.tempC
            )
        }

        // 7. 7-Day Forecast Card
        item {
            DailyForecastCard(
                dailyPoints = state?.daily14d ?: emptyList(),
                unitFormatter = unitFormatter,
                isDaytimeNow = state?.solar?.isDaytime ?: true
            )
        }

        // 8. Regional map forecast (R5): the current place + neighbours
        // on a static map. Hidden entirely when the neighbour fetch
        // produced nothing — never an empty panel.
        if (regionalPoints.isNotEmpty()) {
            item {
                RegionalMapForecast(
                    state = state,
                    regionalPoints = regionalPoints,
                    unitFormatter = unitFormatter
                )
            }
        }

        // 9. 2x2 Details Grid (Wind, Humidity/Dewpoint, Pressure, Visibility)
        item {
            WeatherDetailsGrid(
                state = state,
                unitFormatter = unitFormatter
            )
        }

        // 10. Air Quality Summary Card
        item {
            AirAndPollenSummaryCard(
                state = state,
                onClick = onNavigateToAirPollen
            )
        }

        // 11. Sun & Moon Summary Card
        item {
            SunAndMoonSummaryCard(
                state = state,
                onClick = onNavigateToSunMoon
            )
        }
        }
    }

    }
}

/** "Updated 16 min ago" — words, not "16m" (1.0.1). */
internal fun freshnessLabel(diffMins: Long): String = when {
    diffMins <= 1 -> "Updated just now"
    diffMins < 60 -> "Updated $diffMins min ago"
    diffMins < 120 -> "Updated 1 hr ago"
    else -> "Updated ${diffMins / 60} hr ago"
}

@Composable
private fun NoPlaceCard(
    onUseCurrentLocation: () -> Unit,
    onAddPlace: () -> Unit
) {
    FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(24.dp)) {
            Icon(
                imageVector = FgIcons.Location,
                contentDescription = null,
                tint = FgTokens.Label,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Choose a place to see its weather",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Frontglass Weather works anywhere. Use your current location, or add a place in Settings — no place is chosen for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = FgTokens.SecondaryLabel
            )
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.Button(
                onClick = onUseCurrentLocation,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Use current location")
            }
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.TextButton(
                onClick = onAddPlace,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add a place in settings", color = FgTokens.Label)
            }
        }
    }
}

@Composable
private fun LoadErrorCard(message: String, onRetry: () -> Unit) {
    FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(24.dp)) {
            Icon(
                imageVector = FgIcons.Warning,
                contentDescription = null,
                tint = FgColors.Warning,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Couldn't load the weather",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = sentenceCase(glyphSafe(message)),
                style = MaterialTheme.typography.bodyMedium,
                color = FgTokens.SecondaryLabel
            )
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.Button(
                onClick = onRetry,
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Try again")
            }
        }
    }
}

/**
 * Place chips (1.0.1): one horizontally scrolling row of glass chips —
 * the selected place, every saved place, Current Location, + Place,
 * and a labelled Refresh chip. Replaces the place pill + dropdown +
 * two mystery circles; every action names itself.
 */
@Composable
private fun PlaceRow(
    place: Place?,
    savedPlaces: List<Place>,
    isRefreshing: Boolean,
    onSelectPlace: (String) -> Unit,
    onLocationClick: () -> Unit,
    onAddPlace: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (savedPlaces.isEmpty()) {
            PlaceChip(
                label = place?.let {
                    it.name + if (it.stateCode.isNotBlank()) ", ${it.stateCode}" else ""
                } ?: "No place selected",
                icon = FgIcons.Location,
                selected = true,
                onClick = {}
            )
        }
        savedPlaces.forEach { saved ->
            PlaceChip(
                label = saved.name + if (saved.stateCode.isNotBlank()) ", ${saved.stateCode}" else "",
                icon = FgIcons.Location,
                selected = saved.id == place?.id,
                onClick = { onSelectPlace(saved.id) }
            )
        }
        PlaceChip(
            label = "Current Location",
            icon = FgIcons.MyLocation,
            selected = false,
            onClick = onLocationClick
        )
        PlaceChip(
            label = "Place",
            icon = FgIcons.Add,
            selected = false,
            onClick = onAddPlace
        )
        PlaceChip(
            label = if (isRefreshing) "Refreshing" else "Refresh",
            icon = FgIcons.Refresh,
            selected = false,
            enabled = !isRefreshing,
            showSpinner = isRefreshing,
            onClick = onRefresh
        )
    }
}

@Composable
private fun PlaceChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
    showSpinner: Boolean = false
) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(FgShapes.pill)
            .background(if (selected) FgTokens.Accent else FgTokens.Panel, FgShapes.pill)
            .border(
                if (FgTokens.retro) 1.dp else 0.5.dp,
                if (selected) FgTokens.Accent else FgTokens.Border,
                FgShapes.pill
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = FgTokens.SecondaryLabel
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) FgTokens.OnAccent else FgTokens.Accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) FgTokens.OnAccent else FgTokens.Label,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActiveAlertBanner(
    alertTitle: String,
    severity: AlertSeverity,
    count: Int,
    onClick: () -> Unit
) {
    // Solid pill-banner with a severity pill: the severity colour lives
    // only in the pill; the banner itself is a solid navy panel.
    FgCard(
        shape = FgShapes.pill,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = FgColors.severityColor(severity),
                shape = FgShapes.pill
            ) {
                Text(
                    text = FgColors.severityLabel(severity) +
                        if (count > 1) " - $count" else "",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = FgTokens.Label,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = alertTitle,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "View",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun HeroWeatherCard(
    state: FullWeatherState?,
    unitFormatter: UnitFormatter,
    freshnessText: String? = null
) {
    val tempFormatted = unitFormatter.formatTemperature(state?.current?.tempC)
    val feelsLikeFormatted = unitFormatter.formatTemperature(state?.current?.feelsLikeC)
    val condition = state?.current?.condition ?: WeatherCondition.ClearDay
    // A blank description (an NWS observation can carry an empty
    // textDescription) must fall back to the condition name — a blank
    // string is not null, so plain ?: never fired and the hero pill
    // rendered as an empty grey circle.
    val description = state?.current?.description?.ifBlank { null } ?: condition.displayName

    val todayDaily = state?.daily14d?.firstOrNull()
    // No invented high or low: when the daily high/low is missing the
    // UI shows "--". The hero used to fall back to the current
    // temperature for a missing high, presenting right-now as the
    // day's high.
    val highFormatted = unitFormatter.formatTemperature(todayDaily?.highC)
    val lowFormatted = unitFormatter.formatTemperature(todayDaily?.lowC)

    // Hero per skin: HIGform (1.1.0) and Depthform (1.2.0) get the
    // screen's one material hero — a lit gradient panel (warm for
    // HIGform, sky-lit paper for Depthform) with softened ink.
    // Retro gets the flat broadcast panel with a yellow temperature.
    // HIGdroid keeps the flat opaque card, unchanged.
    val materialHero = FgTokens.higform || FgTokens.depthform
    val heroModifier = if (materialHero) {
        Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (FgTokens.depthform) 10.dp else 6.dp,
                shape = FgShapes.large,
                clip = false
            )
            .clip(FgShapes.large)
            .background(Brush.linearGradient(FgTokens.HeroGradient))
            .border(0.5.dp, FgTokens.Border, FgShapes.large)
            .testTag("hero_weather_card")
    } else {
        Modifier
            .fillMaxWidth()
            .testTag("hero_weather_card")
    }
    val heroContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Static flat condition glyph —
            // icon-local animation (FgConditionIcon), never a
            // screen-level animation.
            FgConditionIcon(
                condition = condition,
                isDaytime = state?.solar?.isDaytime ?: true,
                modifier = Modifier.size(68.dp),
                contentDescription = description
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Optically centered on the numerals: the degree glyph hangs
            // off the right edge, so the numerals' visual center sits
            // left of the geometric center - a rightward shift puts the
            // numerals themselves on the panel center line. Re-derived
            // for Inter (Build 5), measured from the TTF with
            // fontTools: the degree glyph advances 879/2048 em, so at
            // 72sp it is 30.9dp wide and the digits' ink center sits
            // half that (15.5dp) left of the string's geometric center.
            // 15dp is the rounded value (the old face needed 22dp).
            // Fahrenheit form only: a metric "NN C" string carries a
            // second trailing glyph and would want a larger shift.
            Text(
                text = tempFormatted,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    lineHeight = 76.sp,
                    // HIGform display face for hero numerals (platform
                    // serif; a bundled display face is a later call).
                    fontFamily = if (FgTokens.higform) FontFamily.Serif
                    else MaterialTheme.typography.displayLarge.fontFamily
                ),
                fontWeight = if (FgTokens.higform) FontWeight.Medium else FontWeight.Bold,
                color = when {
                    FgTokens.retro -> FgTokens.Accent
                    materialHero -> FgTokens.HeroInk
                    else -> FgTokens.Label
                },
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(x = 8.dp)
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Condition as plain text, not a pill.
            Text(
                text = if (FgTokens.retro) description.uppercase() else description,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (materialHero) FgTokens.HeroInk else FgTokens.Label
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Feels-like and hi/lo as one plain line.
            Text(
                text = "Feels like $feelsLikeFormatted   H: $highFormatted L: $lowFormatted",
                style = MaterialTheme.typography.bodyMedium,
                color = if (materialHero) FgTokens.HeroSecondaryInk else FgTokens.SecondaryLabel
            )

            // Freshness detail lives here, under the hi/lo line.
            if (freshnessText != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = freshnessText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (materialHero) FgTokens.HeroSecondaryInk else FgTokens.SecondaryLabel
                )
            }
        }
    }
    if (materialHero) {
        Box(modifier = heroModifier) { heroContent() }
    } else {
        FgCard(shape = FgShapes.large, modifier = heroModifier) { heroContent() }
    }
}

@Composable
private fun MinuteCastCard(
    minutePoints: List<MinutePrecip>,
    summarySentence: String
) {
    FgCard(shape = FgShapes.medium, 
        modifier = Modifier
            .fillMaxWidth()
            .testTag("minute_cast_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            FgSectionTitle(text = "Next 60 minutes", icon = FgIcons.Drop)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = summarySentence,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Normal,
                color = FgTokens.Label
            )

            // The 60-minute bars always show when minute data exists —
            // a dry hour is a flat baseline, not a missing chart (1.0.1).
            if (minutePoints.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))

            // 60-Minute Canvas bar chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val width = size.width
                val height = size.height
                val count = minutePoints.size.coerceAtLeast(1)
                val barWidth = width / count

                val maxRate = (minutePoints.maxOfOrNull { it.mmPerHour } ?: 0.0).coerceAtLeast(2.0)

                minutePoints.forEachIndexed { idx, point ->
                    val barHeight = ((point.mmPerHour / maxRate) * height).toFloat().coerceIn(6f, height)
                    val x = idx * barWidth
                    val y = height - barHeight

                    val barColor = FgColors.precipColor(point.mmPerHour)

                    drawRect(
                        color = barColor,
                        topLeft = Offset(x, y),
                        size = androidx.compose.ui.geometry.Size(barWidth * 0.8f, barHeight)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Now", style = MaterialTheme.typography.labelSmall, color = FgTokens.SecondaryLabel)
                Text(text = "15 min", style = MaterialTheme.typography.labelSmall, color = FgTokens.SecondaryLabel)
                Text(text = "30 min", style = MaterialTheme.typography.labelSmall, color = FgTokens.SecondaryLabel)
                Text(text = "45 min", style = MaterialTheme.typography.labelSmall, color = FgTokens.SecondaryLabel)
                Text(text = "60 min", style = MaterialTheme.typography.labelSmall, color = FgTokens.SecondaryLabel)
            }
            }
        }
    }
}

@Composable
private fun HourlyForecastCard(
    hourlyPoints: List<HourlyPoint>,
    unitFormatter: UnitFormatter,
    zoneId: ZoneId = ZoneId.systemDefault(),
    // The hero card's temperature: the NOW cell must show this exact
    // value, not the hourly forecast's own temp (which can round a
    // degree apart — the reported 52 vs 53).
    currentTempC: Double? = null
) {
    val timeFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("h a", Locale.US).withZone(zoneId)
    }

    FgCard(shape = FgShapes.medium, 
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hourly_forecast_card")
    ) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            FgSectionTitle(
                text = "48-hour forecast",
                icon = FgIcons.Clock,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Exactly five cells fill the card width: the cell width is
            // derived from the measured card width, so the fifth cell
            // ends at the card edge and the sixth starts off-screen -
            // no partial sixth peeking in at the edge. Still scrolls.
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                // Start + end padding (16dp each) plus four 8dp gaps
                // is 64dp; the rest splits exactly five ways, so the
                // fifth cell ends at the card edge (1.0.1).
                val cellWidth = (maxWidth - 64.dp) / 5f
                LazyRow(
                    // fillMaxWidth constrains the row to the card width so
                    // it stays scrollable: without it the row can size to
                    // its content and the last item clips off-screen with
                    // no way to reach it.
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Stable keys: each hour is keyed by its instant, so
                    // a recomposition of the strip skips cells whose
                    // hour has not changed instead of re-running all 48.
                    items(hourlyPoints.size, key = { index -> hourlyPoints[index].time }) { index ->
                        val point = hourlyPoints[index]
                        // The first hour is now — label it, so the strip reads
                        // against the present instead of a redundant "9 AM".
                        val hourLabel = if (index == 0) "Now" else timeFormatter.format(point.time)
                        // Single source of truth for "now": the hero card
                        // shows the current observation, so the NOW cell
                        // shows the same value.
                        val nowTempC = if (index == 0) currentTempC ?: point.tempC else point.tempC
                        val temp = unitFormatter.formatTemperature(nowTempC)
                        val pop = point.popPct

                        // Plain cell on the navy panel: no glass, no pill
                        // highlight. "Now" is plain yellow text, not a fill.
                        Column(
                            modifier = Modifier
                                .width(cellWidth)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = hourLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (index == 0) FgTokens.Label else FgTokens.SecondaryLabel
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            FgConditionIcon(
                                condition = point.condition,
                                isDaytime = point.isDaytime,
                                modifier = Modifier.size(32.dp),
                                contentDescription = point.condition.displayName
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = temp,
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = InterFamily),
                                fontWeight = FontWeight.SemiBold,
                                color = FgTokens.Label
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            // Rain % always shown, 0% included (1.0.4):
                            // a blank spot under a clear hour reads as
                            // missing data, same defect as the 14-day
                            // rows. Missing value renders as 0%.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = FgIcons.Drop,
                                    contentDescription = "Rain chance",
                                    tint = FgColors.PopBlue,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = popPercentText(pop),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp, fontFamily = InterFamily),
                                    fontWeight = FontWeight.SemiBold,
                                    color = FgColors.PopBlue
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    dailyPoints: List<DailyPoint>,
    unitFormatter: UnitFormatter,
    // The current day/night, from the solar position: the TODAY row
    // must show the moon at night, matching the hero and hourly strip.
    // Future days keep day icons.
    isDaytimeNow: Boolean = true
) {
    // Screen width in dp: the condition label (full word vs short code)
    // is chosen from it — see dailyConditionLabel in DailyShortCodes.kt.
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat()

    FgCard(
        shape = FgShapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_forecast_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
            FgSectionTitle(text = "14-day outlook", icon = FgIcons.Clock)

            Spacer(modifier = Modifier.height(4.dp))

            dailyPoints.forEachIndexed { index, point ->
                val hi = unitFormatter.formatTemperature(point.highC)
                val lo = unitFormatter.formatTemperature(point.lowC)
                val pop = point.popPct ?: 0
                // Precip / snow amount: snow first, else rain, only
                // above a trace — dry days stay blank.
                val amountText = when {
                    (point.snowfallSumCm ?: 0.0) >= 0.1 ->
                        unitFormatter.formatSnowfall(point.snowfallSumCm)
                    (point.precipSumMm ?: 0.0) >= 0.25 ->
                        unitFormatter.formatPrecipitation(point.precipSumMm)
                    else -> ""
                }
                // The icon must agree with the rain chance (see
                // WeatherMappers.dailyDisplayCondition); text and icon
                // read this one value.
                val displayCondition = WeatherMappers.dailyDisplayCondition(
                    point.condition,
                    pop,
                    isDaytime = if (index == 0) isDaytimeNow else true
                )

                if (index > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp)
                            .height(0.5.dp)
                            .background(FgTokens.Border)
                    )
                }
                // Fixed column grid (1.0.4): day 56 (widened from 46
                // after Robert's 1.0.3 screenshot clipped "Thu 24") |
                // icon 27 | pop 33 (always rendered, "0%" included,
                // right-aligned) | condition flexible with 4dp start
                // and 2dp end padding | amount 52 (reserved even
                // when dry; "1.30 in" fits whole) | lo 31 | hi 31,
                // tabular and right-aligned. The trims pay for the
                // wider day column exactly, so the condition column
                // keeps its 1.0.3 width (see DailyShortCodes). Every
                // row shares the same x for every column; the day
                // label never wraps.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dailyDayLabel(index, point.date),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                        color = FgTokens.Label,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(56.dp)
                    )
                    FgConditionIcon(
                        condition = displayCondition,
                        isDaytime = if (index == 0) isDaytimeNow else true,
                        modifier = Modifier.size(27.dp),
                        contentDescription = displayCondition.displayName
                    )
                    Text(
                        text = popPercentText(pop),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = FgColors.PopBlue,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(33.dp)
                    )
                    Text(
                        text = dailyConditionLabel(displayCondition, screenWidthDp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = FgTokens.Label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp, end = 2.dp)
                    )
                    Text(
                        text = amountText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = InterFamily),
                        color = FgTokens.SecondaryLabel,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(52.dp)
                    )
                    Text(
                        text = lo,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFamily),
                        color = FgTokens.SecondaryLabel,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(31.dp)
                    )
                    Text(
                        text = hi,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = InterFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(31.dp)
                    )
                }
            }
        }
    }
}

/**
 * Daily-row day label: "Today", then "Thu 25" — weekday, space, day of
 * month. (The old "Eee" pattern printed the localized weekday number
 * with no space — "Thu05" — and wrapped in its column.)
 */
internal fun dailyDayLabel(index: Int, date: java.time.LocalDate): String =
    if (index == 0) {
        "Today"
    } else {
        DateTimeFormatter.ofPattern("EEE d", Locale.US).format(date)
    }

/**
 * 16-point compass label for a wind direction in degrees (0 = N).
 * "135°" means nothing to most people; "SE" does.
 */
private fun compassPoint(deg: Double): String {
    val points = listOf(
        "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"
    )
    val idx = ((deg % 360.0 + 360.0) % 360.0 / 22.5).roundToInt() % 16
    return points[idx]
}


@Composable
private fun WeatherDetailsGrid(
    state: FullWeatherState?,
    unitFormatter: UnitFormatter
) {
    val windFormatted = unitFormatter.formatWindSpeed(state?.current?.windMs)
    val windDir = state?.current?.windDirDeg?.roundToInt()
    val gustFormatted = unitFormatter.formatWindSpeed(state?.current?.windGustMs)
    // Calm check: below 0.5 m/s (~1 mph) the wind has no meaningful
    // direction — a bright arrow pointing "up" at true calm is noise.
    // A null speed is unknown, not calm, so it does not count.
    val isCalm = (state?.current?.windMs ?: Double.MAX_VALUE) < 0.5

    // Missing readings render as "--", never as invented 55% / 8 C / 180 deg.
    val humidity = state?.current?.humidityPct?.let { "${it.roundToInt()}%" } ?: "--"
    val dewPoint = unitFormatter.formatTemperature(state?.current?.dewPointC)

    val pressureFormatted = unitFormatter.formatPressure(state?.current?.pressurePa)
    val visibilityFormatted = unitFormatter.formatVisibility(state?.current?.visibilityM)
    val uvIndex = state?.daily14d?.firstOrNull()?.uvIndexMax
    // Nighttime (not missing data): the UV card should say so
    // intentionally instead of showing bare dashes. A null isDaytime
    // (no sun data) is unknown, not night, so it keeps "--".
    val isNight = state?.solar?.isDaytime == false
    // Night wins over today's max (0.3.3 item 6): the old order
    // checked the max first, so the NIGHT branch was unreachable
    // whenever a max was present and 11:53 PM showed "3 moderate".
    // The selection lives in uvCardState (pure, tested); the UI only
    // renders the outcome. In daylight the value is today's MAX, so
    // the sub-value says so next to the category label.
    val uvState = uvCardState(uvIndex, isNight)
    val uvMainValue = when (uvState) {
        UvCardState.Night -> "0"
        is UvCardState.Daytime -> "${uvState.uvIndexMax.roundToInt()}"
        UvCardState.Unknown -> "--"
    }
    val uvSubValue = when (uvState) {
        UvCardState.Night -> "Night"
        is UvCardState.Daytime -> "${FgColors.uvCategory(uvState.uvIndexMax)} - today's max"
        UvCardState.Unknown -> "--"
    }
    val uvIcon = if (uvState == UvCardState.Night) FgIcons.Moon else FgIcons.Sun
    val cloudCover = state?.current?.cloudCoverPct

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Wind Card. The sub-line carries the compass point and the
            // gust (only when there is one — "Gusts to --" is noise), and
            // the arrow is a clean upward arrow rotated downwind: wind
            // direction is the FROM direction, so the arrow turns
            // windDir + 180 and shows where the wind blows TO, not
            // where it comes from (0.3.3 item 7). The sub-line keeps
            // the meteorological FROM point ("SE" means from SE).
            // Not the Navigation triangle that reads as a play button.
            DetailMiniCard(
                title = "Wind",
                icon = FgIcons.Air,
                mainValue = windFormatted,
                subValue = if (isCalm) "Calm" else buildString {
                    windDir?.let { append(compassPoint(it.toDouble())) }
                    if (state?.current?.windGustMs != null) {
                        if (isNotEmpty()) append(" - ")
                        append("Gusts to ${gustFormatted.replace(" ", "\u00A0")}")
                    }
                    if (isEmpty()) append("--")
                },
                trailing = if (isCalm) null else if (windDir != null) {
                    {
                        Icon(
                            imageVector = FgIcons.ArrowUpward,
                            contentDescription = "Wind blowing to ${compassPoint((windDir + 180).toDouble())}",
                            tint = FgTokens.Accent,
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(windDir.toFloat() + 180f)
                        )
                    }
                } else null,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            // Humidity & Dew Point Card
            DetailMiniCard(
                title = "Humidity",
                icon = FgIcons.Drop,
                mainValue = humidity,
                subValue = "Dew point $dewPoint",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Pressure Card
            DetailMiniCard(
                title = "Pressure",
                icon = FgIcons.Compress,
                mainValue = pressureFormatted,
                subValue = pressureDescriptor(state?.current?.pressurePa) ?: "--",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            // Visibility Card
            DetailMiniCard(
                title = "Visibility",
                icon = FgIcons.Eye,
                mainValue = visibilityFormatted,
                subValue = visibilityDescriptor(state?.current?.visibilityM) ?: "--",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // UV Index Card: today's max in daylight, NIGHT after dark.
            DetailMiniCard(
                title = "UV index",
                icon = uvIcon,
                mainValue = uvMainValue,
                subValue = uvSubValue,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )

            // Cloud Cover Card
            DetailMiniCard(
                title = "Cloud cover",
                icon = FgIcons.Cloud,
                mainValue = cloudCover?.let { "${it.roundToInt()}%" } ?: "--",
                subValue = cloudCover?.let { FgColors.cloudCoverDesc(it) } ?: "--",
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun DetailMiniCard(
    title: String,
    icon: ImageVector,
    mainValue: String,
    subValue: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    FgCard(shape = FgShapes.medium, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FgSectionTitle(text = title, icon = icon)
                trailing?.invoke()
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = mainValue,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 28.sp,
                    lineHeight = 32.sp
                ),
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label,
                maxLines = 1,
                softWrap = false
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subValue,
                style = MaterialTheme.typography.bodySmall,
                color = FgTokens.SecondaryLabel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AirAndPollenSummaryCard(
    state: FullWeatherState?,
    onClick: () -> Unit
) {
    // No AQI from the provider means "unavailable" — never a made-up 28/Good.
    val aqi = state?.airQuality?.aqi
    val category = state?.airQuality?.category ?: "Unavailable"

    val aqiColor = FgColors.aqiColor(aqi)

    FgCard(shape = FgShapes.medium, 
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FgSectionTitle(text = "Air quality", icon = FgIcons.Air)
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (aqi != null) "AQI $aqi" else "AQI --",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            lineHeight = 32.sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        color = aqiColor.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = aqiColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                // Guidance wraps (was maxLines = 1 + Ellipsis, which cut
                // it off mid-word: "…little or no health r…").
                Text(
                    text = (state?.airQuality?.healthGuidance ?: "Air quality data is unavailable."),
                    style = MaterialTheme.typography.bodySmall,
                    color = FgTokens.SecondaryLabel
                )
            }

            Icon(
                imageVector = FgIcons.ChevronRight,
                contentDescription = "View Air Quality details",
                tint = FgTokens.TertiaryLabel,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SunAndMoonSummaryCard(
    state: FullWeatherState?,
    onClick: () -> Unit
) {
    val zoneId = remember(state?.place?.zoneId) {
        runCatching { ZoneId.of(state?.place?.zoneId ?: "") }.getOrDefault(ZoneId.systemDefault())
    }
    val timeFormatter = remember(zoneId) {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(zoneId)
    }

    // No invented sun/moon values: missing data renders as "--".
    val sunrise = state?.solar?.sunrise?.let { timeFormatter.format(it) } ?: "--"
    val sunset = state?.solar?.sunset?.let { timeFormatter.format(it) } ?: "--"
    val moonPhase = state?.lunar?.phaseName ?: "--"
    val illumination = state?.lunar?.illuminatedFraction?.let { "${(it * 100).roundToInt()}% illuminated" } ?: "--"

    FgCard(shape = FgShapes.medium, 
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                FgSectionTitle(text = "Sun & Moon", icon = FgIcons.Moon)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Sunrise reads the Frontglass sun (Build 1); sunset
                    // stays WbTwilight — there is no Frontglass dusk glyph
                    // in this build's scope.
                    FgConditionIcon(
                        condition = WeatherCondition.ClearDay,
                        isDaytime = true,
                        modifier = Modifier.size(16.dp),
                        contentDescription = "Sunrise"
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sunrise,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    Icon(
                        imageVector = FgIcons.Twilight,
                        contentDescription = "Sunset",
                        tint = FgColors.Sunset,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = sunset,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "$moonPhase ($illumination)",
                    style = MaterialTheme.typography.bodySmall,
                    color = FgTokens.SecondaryLabel
                )
            }

            Icon(
                imageVector = FgIcons.ChevronRight,
                contentDescription = "View Sun and Moon details",
                tint = FgTokens.TertiaryLabel,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

fun getWeatherIcon(condition: WeatherCondition, isDaytime: Boolean = true): ImageVector {
    // Mirrored (names, not vectors) by WeatherMappers.hourlyCellIconName
    // for the per-cell diagnostic log — change both together.
    // Frontglass illustrated glyphs (Build 1, v0.5.0): every branch returns
    // one of the Fg* vectors in FgConditionIcons.kt — no Material weather
    // icon is reachable from here (pinned by FgConditionIconsTest).
    return when (condition) {
        WeatherCondition.ClearDay -> if (isDaytime) FgSunIcon else FgMoonIcon
        WeatherCondition.ClearNight -> FgMoonIcon
        // Partly cloudy is day/night-driven, not variant-driven: the
        // two variants share the display name "Partly Cloudy", and the
        // glyph must show sun+cloud by day and moon+cloud by night so
        // partly is never identical to clear (widget-audit item 7c).
        WeatherCondition.PartlyCloudyDay,
        WeatherCondition.PartlyCloudyNight -> if (isDaytime) FgPartlyDayIcon else FgPartlyNightIcon
        WeatherCondition.Cloudy -> FgCloudIcon
        // Fog/haze is cloud + lines, never a plain overcast cloud
        // (widget-audit item 7c).
        WeatherCondition.Fog, WeatherCondition.Haze -> FgFogIcon
        WeatherCondition.Drizzle, WeatherCondition.Rain, WeatherCondition.HeavyRain -> FgRainIcon
        WeatherCondition.Thunderstorm -> FgThunderstormIcon
        // Snow/sleet/freezing rain is a snowflake, never a raindrop
        // (widget-audit item 7c).
        WeatherCondition.Snow, WeatherCondition.Sleet, WeatherCondition.FreezingRain -> FgSnowIcon
        WeatherCondition.Windy -> FgWindIcon
        WeatherCondition.Unknown -> if (isDaytime) FgSunIcon else FgNightsStayIcon
    }
}
