package com.example.ui.sunmoon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.LunarTimes
import com.example.domain.model.SolarTimes
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgCard
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgTokens
import com.example.ui.home.FgSunIcon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SunMoonScreen(
    solar: SolarTimes?,
    lunar: LunarTimes?,
    modifier: Modifier = Modifier,
    tomorrowSolar: SolarTimes? = null,
    zoneId: String? = null,
    placeName: String? = null,
    tickerVisible: Boolean = false
) {
    val zone = remember(zoneId) {
        runCatching { ZoneId.of(zoneId ?: "") }.getOrDefault(ZoneId.systemDefault())
    }
    val timeFormatter = remember(zone) {
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).withZone(zone)
    }

    // No invented sun/moon values: missing data renders as "--".
    val sunriseStr = solar?.sunrise?.let { timeFormatter.format(it) } ?: "--"
    val sunsetStr = solar?.sunset?.let { timeFormatter.format(it) } ?: "--"
    val tomorrowSunriseStr = tomorrowSolar?.sunrise?.let { timeFormatter.format(it) } ?: "--"
    val tomorrowSunsetStr = tomorrowSolar?.sunset?.let { timeFormatter.format(it) } ?: "--"
    val noonStr = solar?.solarNoon?.let { timeFormatter.format(it) } ?: "--"
    val dawnStr = solar?.civilDawn?.let { timeFormatter.format(it) } ?: "--"
    val duskStr = solar?.civilDusk?.let { timeFormatter.format(it) } ?: "--"

    val dayHours = solar?.dayLengthMinutes?.div(60)
    val dayMinutes = solar?.dayLengthMinutes?.rem(60)
    val deltaMins = solar?.dayLengthDeltaYesterdayMinutes

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sun_moon_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 16.dp,
            // Room for the floating phone bar, so the last row never
            // hides under it.
            bottom = FgBars.contentBottomPadding(tickerVisible)
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Sun & moon dynamics",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = FgTokens.Label
                )
                Text(
                    text = ("Sunrise, sunset and moon times" + (placeName?.let { " for $it" } ?: "")),
                    style = MaterialTheme.typography.labelSmall,
                    color = FgTokens.SecondaryLabel
                )
            }
        }

        // Sun times as a classic table (R4): label + time rows, numbers in
        // yellow. The solar-arc Canvas is dropped — the golden/blue-hour
        // ranges below carry the twilight detail as text.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Sun times",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FgTokens.Label
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tomorrow's sunrise/sunset sit beside today's, in
                    // the same table style. Missing tomorrow data
                    // renders as "--", never an invented time.
                    SunTimeColumnHeader()
                    SunTimeRow2(label = "Sunrise", today = sunriseStr, tomorrow = tomorrowSunriseStr)
                    SunTimeRow2(label = "Sunset", today = sunsetStr, tomorrow = tomorrowSunsetStr)
                    SunTimeRow(label = "Solar noon", time = noonStr)
                    SunTimeRow(label = "Civil dawn", time = dawnStr)
                    SunTimeRow(label = "Civil dusk", time = duskStr)

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (dayHours != null && dayMinutes != null && deltaMins != null) {
                            "Daylight: ${dayHours}H ${dayMinutes}M (${if (deltaMins >= 0) "+$deltaMins MIN" else "$deltaMins MIN"})"
                        } else {
                            "Daylight: --"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label
                    )
                }
            }
        }

        // Golden Hour & Blue Hour Photography Bands
        item {
            Text(
                text = "Lighting & twilight phases",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TwilightCard(
                    title = "Golden Hour",
                    icon = FgSunIcon,
                    rawColors = true,
                    accentColor = FgTokens.Label,
                    morning = formatRange(solar?.goldenHourMorningStart, solar?.goldenHourMorningEnd, timeFormatter),
                    evening = formatRange(solar?.goldenHourEveningStart, solar?.goldenHourEveningEnd, timeFormatter),
                    modifier = Modifier.weight(1f)
                )

                TwilightCard(
                    title = "Blue Hour",
                    icon = FgIcons.Twilight,
                    accentColor = FgTokens.Border,
                    morning = formatRange(solar?.blueHourMorningStart, solar?.blueHourMorningEnd, timeFormatter),
                    evening = formatRange(solar?.blueHourEveningStart, solar?.blueHourEveningEnd, timeFormatter),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Lunar phase
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Lunar cycle",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = FgTokens.Label
            )
        }

        item {
            val phaseName = lunar?.phaseName ?: "--"
            val illFraction = lunar?.illuminatedFraction ?: 0.0
            val illPercent = (illFraction * 100).roundToInt()

            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shaded-sphere moon disc: a true terminator curve
                    // driven by the illuminated fraction and waxing
                    // flag (see MoonDisc.kt), not the old flat
                    // two-circle drawing.
                    MoonDiscCanvas(
                        illuminatedFraction = illFraction,
                        isWaxing = lunar?.isWaxing ?: true,
                        modifier = Modifier.size(80.dp)
                    )

                    Spacer(modifier = Modifier.width(20.dp))

                    Column {
                        Text(
                            text = phaseName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = FgTokens.Label
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (lunar != null) "$illPercent% ILLUMINATED DISK" else "--",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FgTokens.SecondaryLabel
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // The nearer event is prominent; the farther one is dim.
                        // "16d" reads as jargon — say "in 16 days".
                        Row {
                            val fullFirst = (lunar?.nextFullMoonDays ?: Int.MAX_VALUE) <= (lunar?.nextNewMoonDays ?: Int.MAX_VALUE)
                            val fullText = lunar?.nextFullMoonDays?.let {
                                if (it <= 0) "Full Moon today" else "Full Moon in $it\u00A0day${if (it == 1) "" else "s"}"
                            } ?: "Full Moon: --"
                            val newText = lunar?.nextNewMoonDays?.let {
                                if (it <= 0) "New Moon today" else "New Moon in $it\u00A0day${if (it == 1) "" else "s"}"
                            } ?: "New Moon: --"
                            Text(
                                text = fullText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (fullFirst) FontWeight.Bold else FontWeight.Normal,
                                color = if (fullFirst) FgTokens.Label else FgTokens.SecondaryLabel
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = newText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (!fullFirst) FontWeight.Bold else FontWeight.Normal,
                                color = if (!fullFirst) FgTokens.Label else FgTokens.SecondaryLabel
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row {
                            Text(
                                text = "Moonrise ${lunar?.moonrise?.let { timeFormatter.format(it) } ?: "--"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FgTokens.SecondaryLabel
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Moonset ${lunar?.moonset?.let { timeFormatter.format(it) } ?: "--"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = FgTokens.SecondaryLabel
                            )
                        }
                    }
                }
            }
        }

        // Four-phase row: the next First / Full / Last / New, each with
        // its own phase-appropriate disc and its date. A missing date
        // renders as "--", never an invented one.
        item {
            FgCard(shape = FgShapes.medium, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Next phases",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = FgTokens.Label
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        PhaseCell(
                            label = "First",
                            date = lunar?.nextFirstQuarterDate,
                            illuminatedFraction = 0.5,
                            isWaxing = true
                        )
                        PhaseCell(
                            label = "Full",
                            date = lunar?.nextFullMoonDate,
                            illuminatedFraction = 1.0,
                            isWaxing = true
                        )
                        PhaseCell(
                            label = "Last",
                            date = lunar?.nextLastQuarterDate,
                            illuminatedFraction = 0.5,
                            isWaxing = false
                        )
                        PhaseCell(
                            label = "New",
                            date = lunar?.nextNewMoonDate,
                            illuminatedFraction = 0.0,
                            isWaxing = false
                        )
                    }
                }
            }
        }
    }
}

/** One cell of the four-phase row: a small phase disc + date. */
@Composable
private fun PhaseCell(
    label: String,
    date: LocalDate?,
    illuminatedFraction: Double,
    isWaxing: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MoonDiscCanvas(
            illuminatedFraction = illuminatedFraction,
            isWaxing = isWaxing,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = FgTokens.Label
        )
        Text(
            text = formatPhaseDate(date),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label
        )
    }
}

/**
 * A shaded-sphere moon disc. The dark disc is drawn first (the unlit
 * sphere, with a faint limb so it reads against the navy panel); the
 * lit region is the limb arc on the lit side closed by the terminator
 * half-ellipse from [terminatorGeometry], filled with a radial
 * gradient so the disc reads as a sphere, not a flat circle. Craters
 * are drawn only on a (near-)full moon, as soft shaded bowls
 * ([FULL_MOON_CRATER_SHADE]): a radial-gradient bowl fading to
 * transparent at its rim, a deeper core offset away from the light,
 * and a faint highlight arc on the rim towards the light.
 */
@Composable
private fun MoonDiscCanvas(
    illuminatedFraction: Double,
    isWaxing: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val geometry = terminatorGeometry(illuminatedFraction, isWaxing)
        val r = size.minDimension / 2.2f
        val center = Offset(size.width / 2, size.height / 2)

        // The unlit sphere.
        drawCircle(
            color = FgColors.MoonShadow,
            radius = r,
            center = center
        )
        drawCircle(
            color = FgTokens.Border,
            radius = r,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        if (!geometry.isFullyDark) {
            val litBrush = Brush.radialGradient(
                colors = listOf(Color.White, Color(0xFFD9DEE8)),
                center = center + Offset(
                    x = if (geometry.litSideRight) r * 0.25f else -r * 0.25f,
                    y = -r * 0.2f
                ),
                radius = r * 1.4f
            )
            if (geometry.isFullyLit) {
                drawCircle(
                    brush = litBrush,
                    radius = r * 0.995f,
                    center = center
                )
            } else {
                val discOval = Rect(
                    center - Offset(r, r),
                    center + Offset(r, r)
                )
                val litPath = Path().apply {
                    // Top of the disc.
                    moveTo(center.x, center.y - r)
                    // Outer limb down the lit side (270 -> 90 through
                    // 0 for the right side, through 180 for the left).
                    arcTo(
                        rect = discOval,
                        startAngleDegrees = 270f,
                        sweepAngleDegrees = if (geometry.litSideRight) 180f else -180f,
                        forceMoveTo = false
                    )
                    if (geometry.terminatorSemiMinor < 0.02f) {
                        // Quarter: the terminator is a diameter.
                        lineTo(center.x, center.y - r)
                    } else {
                        val termHalfWidth = (r * geometry.terminatorSemiMinor).toFloat()
                        val termOval = Rect(
                            left = center.x - termHalfWidth,
                            top = center.y - r,
                            right = center.x + termHalfWidth,
                            bottom = center.y + r
                        )
                        // Terminator back up the other way (90 -> 270
                        // through 0 for the right side, through 180
                        // for the left).
                        arcTo(
                            rect = termOval,
                            startAngleDegrees = 90f,
                            sweepAngleDegrees = if (geometry.terminatorViaRight) -180f else 180f,
                            forceMoveTo = false
                        )
                    }
                    close()
                }
                drawPath(path = litPath, brush = litBrush)
            }

            // Crater detail on a (near-)full moon: soft shaded bowls,
            // not flat dots. Each crater is a radial-gradient bowl
            // fading to transparent at its rim (no hard edge), a
            // smaller deeper core offset away from the light, and a
            // faint highlight arc on the rim towards the light — quiet
            // surface mottling with depth, at low contrast against the
            // lit disc. Same positions and count as before.
            if (geometry.illuminatedFraction >= 0.9) {
                val shade = FULL_MOON_CRATER_SHADE
                for (crater in FULL_MOON_CRATERS) {
                    val craterCenter = center + Offset(
                        x = (crater.x * r).toFloat(),
                        y = (crater.y * r).toFloat()
                    )
                    val craterRadius = (crater.radius * r).toFloat()
                    // Soft bowl: muted tint, strongest at the centre,
                    // fading to nothing at the rim.
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(shade.bowlArgb).copy(alpha = shade.bowlCenterAlpha),
                                Color(shade.bowlArgb).copy(alpha = shade.bowlEdgeAlpha)
                            ),
                            center = craterCenter,
                            radius = craterRadius
                        ),
                        radius = craterRadius,
                        center = craterCenter
                    )
                    // Deeper core, offset away from the light (down
                    // and to the dark side) so the bowl reads as a
                    // depression rather than a spot.
                    val coreRadius = craterRadius * shade.coreRadiusFraction.toFloat()
                    val coreCenter = craterCenter + Offset(
                        x = if (geometry.litSideRight) -craterRadius * 0.15f else craterRadius * 0.15f,
                        y = craterRadius * 0.15f
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(shade.coreArgb).copy(alpha = shade.coreAlpha),
                                Color(shade.coreArgb).copy(alpha = 0f)
                            ),
                            center = coreCenter,
                            radius = coreRadius
                        ),
                        radius = coreRadius,
                        center = coreCenter
                    )
                    // Faint highlight arc on the rim towards the light.
                    drawArc(
                        color = Color.White.copy(alpha = shade.rimHighlightAlpha),
                        startAngle = if (geometry.litSideRight) -95f else -185f,
                        sweepAngle = 100f,
                        useCenter = false,
                        topLeft = craterCenter - Offset(craterRadius, craterRadius),
                        size = Size(craterRadius * 2f, craterRadius * 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }
    }
}

/** One row of the classic sun-times table: label left, time right. */
@Composable
private fun SunTimeRow(label: String, time: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = FgTokens.SecondaryLabel
        )
        Text(
            text = time,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label
        )
    }
}

/** Header for the two-column sun-times rows: TODAY / TOMORROW. */
@Composable
private fun SunTimeColumnHeader() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "Today",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = FgTokens.SecondaryLabel,
            textAlign = TextAlign.End,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = "Tomorrow",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = FgTokens.SecondaryLabel,
            textAlign = TextAlign.End,
            modifier = Modifier.width(88.dp)
        )
    }
}

/** A sun-times row with today's and tomorrow's times side by side. */
@Composable
private fun SunTimeRow2(label: String, today: String, tomorrow: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = FgTokens.SecondaryLabel,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = today,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label,
            textAlign = TextAlign.End,
            modifier = Modifier.width(88.dp)
        )
        Text(
            text = tomorrow,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label,
            textAlign = TextAlign.End,
            modifier = Modifier.width(88.dp)
        )
    }
}

/**
 * A twilight window as a start–end range ("6:56 AM – 7:13 AM"). The model
 * has both ends; showing only the start hid half the window.
 */
private fun formatRange(
    start: Instant?,
    end: Instant?,
    timeFormatter: DateTimeFormatter
): String {
    if (start == null || end == null) return "--"
    return "${timeFormatter.format(start)} - ${timeFormatter.format(end)}"
}

@Composable
private fun TwilightCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    morning: String,
    evening: String,
    modifier: Modifier = Modifier,
    // True when the icon carries its own baked colours (the Frontglass
    // sun): draw it untinted, so the yellow disc
    // survive. Material icons still take the accent tint.
    rawColors: Boolean = false
) {
    FgCard(shape = FgShapes.medium, modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (rawColors) Color.Unspecified else accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = FgTokens.Label
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Morning",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = FgTokens.SecondaryLabel
            )
            Text(
                text = morning,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Evening",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = FgTokens.SecondaryLabel
            )
            Text(
                text = evening,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = FgTokens.Label
            )
        }
    }
}
