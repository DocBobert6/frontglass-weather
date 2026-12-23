package com.example.data.pollen

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Local ground-truth pollen + mold (1.0.3).
 *
 * Some local health departments and universities run their own
 * rooftop counting stations and publish the measured counts freely.
 * Frontglass keeps a registry of those stations (PollenStations.kt,
 * each entry terms-checked), finds the nearest one to the selected
 * place, and shows its latest published count labelled for what it
 * is: measured at that station, on that date. Nothing here is a
 * model, a forecast, or a seasonal estimate, and a stale count is
 * never dressed as today's.
 *
 * The AAAAI National Allergy Bureau's counts are NOT used: the NAB
 * prohibits reuse without prior written consent. Only stations that
 * publish their own data freely are in the registry. The level
 * thresholds below are the published standard scale for labelling
 * measured counts (grains or spores per cubic meter).
 *
 * Pure Kotlin — unit tests cover selection, levels, and labelling.
 */

/** How a station's published page/feed is parsed. */
enum class PollenSourceKind {
    /** St. Louis County homepage: report date + level words. */
    ST_LOUIS_COUNTY,

    /** Canton City Public Health daily counts table (numeric). */
    CANTON_OHIO
}

data class PollenStation(
    val id: String,
    val name: String,
    val operator: String,
    val cityState: String,
    val lat: Double,
    val lon: Double,
    val sourceUrl: String,
    val kind: PollenSourceKind,
    /** e.g. "Weekdays, usually by noon Central" */
    val cadence: String,
    val attribution: String,
    /** Why reuse is allowed, recorded per station. */
    val termsBasis: String
)

data class SpeciesCount(val name: String, val countPerM3: Int)

data class GroundTruthCount(
    val stationId: String,
    /** The day the sample was counted for, as published. */
    val countDate: LocalDate,
    val treePerM3: Int?,
    val grassPerM3: Int?,
    val weedPerM3: Int?,
    val moldPerM3: Int?,
    val species: List<SpeciesCount> = emptyList(),
    /**
     * Published level words for stations that publish levels rather
     * than numeric counts on their daily page (St. Louis County).
     * Shown as published; a numeric count is never invented from a
     * level word.
     */
    val treeLevel: CountLevel? = null,
    val grassLevel: CountLevel? = null,
    val weedLevel: CountLevel? = null,
    val moldLevel: CountLevel? = null
) {
    fun levelFor(kind: CountKind): CountLevel? = when (kind) {
        CountKind.TREE -> treeLevel ?: countLevel(kind, treePerM3)
        CountKind.GRASS -> grassLevel ?: countLevel(kind, grassPerM3)
        CountKind.WEED -> weedLevel ?: countLevel(kind, weedPerM3)
        CountKind.MOLD -> moldLevel ?: countLevel(kind, moldPerM3)
    }
}

enum class CountLevel(val label: String) {
    ABSENT("Absent"),
    LOW("Low"),
    MODERATE("Moderate"),
    HIGH("High"),
    VERY_HIGH("Very high")
}

enum class CountKind { TREE, GRASS, WEED, MOLD }

/**
 * Published standard level scale for measured counts, per cubic
 * meter: tree 0 / 1-14 / 15-89 / 90-1499 / 1500+, grass 0 / 1-4 /
 * 5-19 / 20-199 / 200+, weed 0 / 1-9 / 10-49 / 50-499 / 500+,
 * mold 0 / 1-6499 / 6500-12999 / 13000-49999 / 50000+.
 */
fun countLevel(kind: CountKind, perM3: Int?): CountLevel? {
    if (perM3 == null) return null
    if (perM3 <= 0) return CountLevel.ABSENT
    val (lowMax, moderateMax, highMax) = when (kind) {
        CountKind.TREE -> Triple(14, 89, 1499)
        CountKind.GRASS -> Triple(4, 19, 199)
        CountKind.WEED -> Triple(9, 49, 499)
        CountKind.MOLD -> Triple(6499, 12999, 49999)
    }
    return when {
        perM3 <= lowMax -> CountLevel.LOW
        perM3 <= moderateMax -> CountLevel.MODERATE
        perM3 <= highMax -> CountLevel.HIGH
        else -> CountLevel.VERY_HIGH
    }
}

fun haversineMiles(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val earthMiles = 3958.8
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    return 2 * earthMiles * atan2(sqrt(a), sqrt(1 - a))
}

/** Lookup radius: a count farther than this is not "local" for a place. */
const val POLLEN_STATION_RADIUS_MILES = 75.0

data class NearestStation(val station: PollenStation, val distanceMiles: Double)

/** Nearest registry station within [radiusMiles], or null. */
fun nearestStation(
    lat: Double,
    lon: Double,
    stations: List<PollenStation> = PollenStations.all,
    radiusMiles: Double = POLLEN_STATION_RADIUS_MILES
): NearestStation? =
    stations
        .map { NearestStation(it, haversineMiles(lat, lon, it.lat, it.lon)) }
        .filter { it.distanceMiles <= radiusMiles }
        .minByOrNull { it.distanceMiles }

/** Nearest station regardless of radius (for honest fallback copy). */
fun nearestStationAnyDistance(
    lat: Double,
    lon: Double,
    stations: List<PollenStation> = PollenStations.all
): NearestStation? =
    stations
        .map { NearestStation(it, haversineMiles(lat, lon, it.lat, it.lon)) }
        .minByOrNull { it.distanceMiles }

fun formatDistanceMiles(miles: Double): String =
    if (miles < 1.0) "under 1 mi" else "${miles.roundToInt()} mi"

private val countDateFormat: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)

/**
 * Honest provenance line: "Measured at St. Louis County Pollen and
 * Mold Center, 12 mi away · counted Tue, Dec 22". When the count is
 * not today's, the date says so plainly — weekends and holidays show
 * the last published count with its date, never as today's.
 */
fun measuredLine(station: PollenStation, distanceMiles: Double, countDate: LocalDate, today: LocalDate): String {
    val counted = when (countDate) {
        today -> "counted today"
        today.minusDays(1) -> "counted yesterday (${countDateFormat.format(countDate)})"
        else -> "counted ${countDateFormat.format(countDate)}"
    }
    return "Measured at ${station.name}, ${formatDistanceMiles(distanceMiles)} away · $counted"
}

/** True when the count predates today (weekend/holiday/late publish). */
fun isStaleCount(countDate: LocalDate, today: LocalDate): Boolean = countDate.isBefore(today)

/**
 * Cache policy: counts publish once a day on weekdays, so a fetched
 * count is reused for [TTL_MS]; a refresh re-checks only when the
 * cache is older than that. No hammering a county server.
 */
object PollenCachePolicy {
    const val TTL_MS: Long = 3L * 60L * 60L * 1000L // 3 hours

    fun isFresh(fetchedAtMs: Long, nowMs: Long): Boolean =
        fetchedAtMs > 0L && nowMs - fetchedAtMs in 0 until TTL_MS
}

/** What the Air Quality tab shows for ground-truth counts. */
sealed interface GroundTruthState {
    /** Lookup disabled in Settings. */
    data object Disabled : GroundTruthState

    /** No registry station within the radius of the selected place. */
    data class NoStationInRange(val nearest: NearestStation?) : GroundTruthState

    /** Station found; fetch in flight or not yet attempted. */
    data class Loading(val nearest: NearestStation) : GroundTruthState

    /** Latest published count from the nearest station. */
    data class Measured(
        val nearest: NearestStation,
        val count: GroundTruthCount,
        val fetchedAtMs: Long
    ) : GroundTruthState

    /** Station in range but the fetch/parse failed; honest error. */
    data class FetchFailed(val nearest: NearestStation, val reason: String) : GroundTruthState
}
