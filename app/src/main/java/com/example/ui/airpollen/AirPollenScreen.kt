package com.example.ui.airpollen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mapper.AllergyLevel
import com.example.data.pollen.CountKind
import com.example.data.pollen.CountLevel
import com.example.data.pollen.GroundTruthState
import com.example.data.pollen.POLLEN_STATION_RADIUS_MILES
import com.example.data.pollen.formatDistanceMiles
import com.example.data.pollen.isStaleCount
import com.example.data.pollen.measuredLine
import com.example.data.mapper.allergyIndex
import com.example.data.mapper.aqiSegments
import com.example.domain.model.AirQuality
import com.example.domain.model.PollenData
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgCard
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgSectionTitle
import com.example.ui.designsystem.FgTokens
import com.example.ui.widget.glyphSafe
import kotlin.math.roundToInt

@Composable
fun AirPollenScreen(
    airQuality: AirQuality?,
    pollen: PollenData?,
    groundTruth: GroundTruthState? = null,
    modifier: Modifier = Modifier
) {
    // No AQI from the provider means "unavailable" — never a made-up 28/Good.
    val aqi = airQuality?.aqi
    val category = airQuality?.category ?: "Unavailable"
    val guidance = airQuality?.healthGuidance ?: "Air quality data is unavailable."

    val aqiColor = FgColors.aqiColor(aqi)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("air_pollen_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            // Room for the floating phone bar, so the last row never
            // hides under it.
            bottom = FgBars.contentBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                FgSectionTitle(text = "Air quality", icon = FgIcons.Air)
                Text(
                    text = "Open-Meteo air quality",
                    style = MaterialTheme.typography.labelSmall,
                    color = FgTokens.SecondaryLabel
                )
            }
        }

        // AQI Card (segmented bar, Item 9)
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Era segmented AQI bar (Item 9, 0.3.3): the
                    // semicircular gauge was a modern element. Six
                    // segments match the EPA categories; each
                    // segment's fill comes from the pure
                    // aqiSegments() function (AqiSegments.kt) —
                    // Compose only draws what it returns. The big
                    // number and the category pill stay.
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = aqi?.toString() ?: "--",
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = FgTokens.Label
                        )
                        Text(
                            text = "US AQI",
                            style = MaterialTheme.typography.labelSmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        aqiSegments(aqi).forEach { segment ->
                            Box(
                                modifier = Modifier
                                    .weight(segment.widthFraction)
                                    .height(18.dp)
                            ) {
                                // Unfilled track: the band colour at
                                // low alpha, as the old gauge did.
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            FgColors.aqiColor(segment.representativeAqi)
                                                .copy(alpha = 0.30f)
                                        )
                                )
                                // Filled part, left to right.
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(segment.fillFraction)
                                        .fillMaxHeight()
                                        .background(
                                            FgColors.aqiColor(segment.representativeAqi)
                                        )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Surface(
                        color = aqiColor,
                        shape = FgShapes.pill
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = guidance,
                        style = MaterialTheme.typography.bodyMedium,
                        color = FgTokens.Label,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Source: ${(airQuality?.source ?: "Open-Meteo Air Quality")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
            }
        }

        // Pollutant Details
        item {
            FgSectionTitle(text = "Pollutant concentration")
            Text(
                text = "Current hour",
                style = MaterialTheme.typography.labelSmall,
                color = FgTokens.SecondaryLabel
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PollutantCard(
                    title = "PM2.5",
                    label = "Fine dust",
                    value = airQuality?.pm25?.let { glyphSafe("${it.roundToInt()} µg/m³") } ?: "--",
                    status = airQuality?.pm25?.let { if (it < 12.0) "Good" else "Moderate" } ?: "--",
                    modifier = Modifier.weight(1f)
                )

                PollutantCard(
                    title = "PM10",
                    label = "Coarse particles",
                    value = airQuality?.pm10?.let { glyphSafe("${it.roundToInt()} µg/m³") } ?: "--",
                    status = airQuality?.pm10?.let { if (it < 54.0) "Good" else "Moderate" } ?: "--",
                    modifier = Modifier.weight(1f)
                )

                PollutantCard(
                    title = "Ozone",
                    label = "O3 level",
                    value = airQuality?.ozonePpb?.let { glyphSafe("${it.roundToInt()} ppb") } ?: "--",
                    status = airQuality?.ozonePpb?.let { if (it < 54.0) "Good" else "Moderate" } ?: "--",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Local ground-truth pollen + mold (1.0.3): measured counts
        // from the nearest local counting station that publishes its
        // own data, labelled with station, distance, and count date.
        // No station in range / fetch failed / lookup off each get
        // their honest line — never a modelled number dressed as a
        // measurement.
        item {
            GroundTruthCard(groundTruth)
        }

        // Allergy Index: runs on air quality (and modelled pollen
        // where the provider has it — Europe only). The measured
        // counts above are the ground truth; the index stays a
        // simple, labelled summary.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Build D: a simple allergy index from the pollen
                    // counts and AQI already on this screen — the worst of
                    // the two, with the driver named. It is NOT a medical
                    // forecast; the note under it says so. Hidden when
                    // there is no data at all (no counts, no AQI).
                    val allergy = allergyIndex(
                        treeIndex = pollen?.treeIndex,
                        grassIndex = pollen?.grassIndex,
                        weedIndex = pollen?.weedIndex,
                        aqi = airQuality?.aqi
                    )
                    if (allergy != null) {
                        Text(
                            text = "Allergy index",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FgTokens.Label
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = allergy.level.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when (allergy.level) {
                                AllergyLevel.LOW -> FgTokens.Label
                                AllergyLevel.MODERATE -> FgTokens.Label
                                AllergyLevel.HIGH -> FgTokens.SystemOrange
                                AllergyLevel.VERY_HIGH -> FgTokens.SystemRed
                            }
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = allergy.driver,
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "A simple index from today's air quality. Not a medical forecast.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Modelled pollen from Open-Meteo is available in Europe only. Measured local counts, when a counting station is in range, appear above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun PollutantCard(
    title: String,
    label: String,
    value: String,
    status: String,
    modifier: Modifier = Modifier
) {
    FgCard(shape = FgShapes.medium, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = FgTokens.SecondaryLabel
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                color = FgTokens.PanelLight,
                shape = FgShapes.pill
            ) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = FgTokens.Label,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}


/**
 * Measured pollen + mold card (1.0.3). Opaque grouped card, no
 * glass on rows. Every state is labelled honestly: measured counts
 * carry station, distance, and count date; a stale (weekend/holiday)
 * count says it is the latest published, never today's.
 */
@Composable
private fun GroundTruthCard(state: GroundTruthState?) {
    FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Pollen & mold — measured locally",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label
            )
            Spacer(modifier = Modifier.height(6.dp))
            when (state) {
                null, is GroundTruthState.Loading -> {
                    Text(
                        text = "Checking for a local counting station…",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
                GroundTruthState.Disabled -> {
                    Text(
                        text = "Local count lookup is off. Turn on Local pollen & mold counts in Settings to see measured counts from the nearest counting station.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
                is GroundTruthState.NoStationInRange -> {
                    val nearest = state.nearest
                    Text(
                        text = if (nearest == null) {
                            "No local counting station is available for this place, so there is no measured pollen or mold count to show."
                        } else {
                            "No counting station within ${POLLEN_STATION_RADIUS_MILES.toInt()} mi of this place, so there is no local measured count to show. The nearest station in the registry is ${nearest.station.name} (${nearest.station.cityState}), ${formatDistanceMiles(nearest.distanceMiles)} away."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
                is GroundTruthState.FetchFailed -> {
                    Text(
                        text = "The nearest counting station is ${state.nearest.station.name}, ${formatDistanceMiles(state.nearest.distanceMiles)} away, but its latest count could not be loaded. ${state.reason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
                is GroundTruthState.Measured -> {
                    val today = java.time.LocalDate.now()
                    val count = state.count
                    CountRow("Tree pollen", count.treePerM3, count.levelFor(CountKind.TREE), "grains/m³")
                    CountRow("Grass pollen", count.grassPerM3, count.levelFor(CountKind.GRASS), "grains/m³")
                    CountRow("Weed pollen", count.weedPerM3, count.levelFor(CountKind.WEED), "grains/m³")
                    CountRow("Mold", count.moldPerM3, count.levelFor(CountKind.MOLD), "spores/m³")
                    if (count.species.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Species counted",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = FgTokens.Label
                        )
                        for (species in count.species) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = species.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.SecondaryLabel
                                )
                                Text(
                                    text = glyphSafe("${species.countPerM3} /m³"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FgTokens.Label
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = measuredLine(
                            state.nearest.station,
                            state.nearest.distanceMiles,
                            count.countDate,
                            today
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = FgTokens.SecondaryLabel
                    )
                    if (isStaleCount(count.countDate, today)) {
                        Text(
                            text = "Latest published count — stations count on weekdays, so this is not today's count.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FgTokens.SecondaryLabel
                        )
                    }
                    Text(
                        text = state.nearest.station.attribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = FgTokens.SecondaryLabel
                    )
                }
            }
        }
    }
}

@Composable
private fun CountRow(label: String, perM3: Int?, level: CountLevel?, unit: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = FgTokens.Label
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = when {
                    perM3 != null -> glyphSafe("$perM3 $unit")
                    level != null -> "Level as published"
                    else -> "Not counted"
                },
                style = MaterialTheme.typography.bodySmall,
                color = FgTokens.SecondaryLabel
            )
            if (level != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = when (level) {
                        CountLevel.ABSENT, CountLevel.LOW -> FgTokens.PanelLight
                        CountLevel.MODERATE -> FgTokens.SystemYellow
                        CountLevel.HIGH -> FgTokens.SystemOrange
                        CountLevel.VERY_HIGH -> FgTokens.SystemRed
                    },
                    shape = FgShapes.pill
                ) {
                    Text(
                        text = level.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (level == CountLevel.ABSENT || level == CountLevel.LOW) {
                            FgTokens.Label
                        } else {
                            Color.White
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
