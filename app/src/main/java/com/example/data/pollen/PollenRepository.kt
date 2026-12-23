package com.example.data.pollen

import com.example.core.HttpClients
import com.example.core.ProviderEndpoints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.LocalDate

/**
 * Fetches the nearest ground-truth station's latest published count
 * (1.0.3). One polite request to the station's own published page,
 * identified by the app User-Agent, cached for
 * [PollenCachePolicy.TTL_MS] — counts publish once a day, so a
 * refresh inside the TTL reuses the cache instead of re-asking a
 * county server. Failures are honest: [GroundTruthState.FetchFailed]
 * with the reason, never a fabricated count.
 */
class PollenRepository(
    private val client: OkHttpClient = HttpClients.plainClient(),
    private val fetchText: suspend (String) -> String = { url -> defaultFetch(client, url) },
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private var cacheStationId: String? = null
    private var cacheCount: GroundTruthCount? = null
    private var cacheFetchedAtMs: Long = 0L

    suspend fun lookup(lat: Double, lon: Double, enabled: Boolean): GroundTruthState {
        if (!enabled) return GroundTruthState.Disabled
        val nearest = nearestStation(lat, lon)
            ?: return GroundTruthState.NoStationInRange(nearestStationAnyDistance(lat, lon))

        val cached = cacheCount
        if (cached != null && cacheStationId == nearest.station.id &&
            PollenCachePolicy.isFresh(cacheFetchedAtMs, nowMs())
        ) {
            return GroundTruthState.Measured(nearest, cached, cacheFetchedAtMs)
        }

        return try {
            val body = fetchText(nearest.station.sourceUrl)
            val count = PollenParsers.parse(nearest.station, body)
                ?: return GroundTruthState.FetchFailed(
                    nearest,
                    "The station page did not contain a readable count."
                )
            cacheStationId = nearest.station.id
            cacheCount = count
            cacheFetchedAtMs = nowMs()
            GroundTruthState.Measured(nearest, count, cacheFetchedAtMs)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // A failed re-check keeps the last measured count visible
            // with its date rather than blanking the section.
            if (cached != null && cacheStationId == nearest.station.id) {
                GroundTruthState.Measured(nearest, cached, cacheFetchedAtMs)
            } else {
                GroundTruthState.FetchFailed(
                    nearest,
                    "Could not reach the station (${e.message ?: e.javaClass.simpleName})."
                )
            }
        }
    }

    companion object {
        private suspend fun defaultFetch(client: OkHttpClient, url: String): String =
            withContext(Dispatchers.IO) {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", ProviderEndpoints.APP_USER_AGENT)
                    .header("Accept", "text/html,application/json")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    response.body?.string()
                        ?: throw IllegalStateException("empty response")
                }
            }
    }
}

/**
 * Diagnostics line for Settings (1.0.3), updated by the ViewModel on
 * every lookup — same pattern as the radar render state. Reads from
 * live state, never a hard-coded string.
 */
object PollenDiagnostics {
    @Volatile
    var line: String = "Ground-truth pollen: no lookup yet"
        private set

    fun record(state: GroundTruthState, today: LocalDate = LocalDate.now()) {
        line = when (state) {
            GroundTruthState.Disabled -> "Ground-truth pollen: lookup off in Settings"
            is GroundTruthState.NoStationInRange -> {
                val nearest = state.nearest
                if (nearest == null) {
                    "Ground-truth pollen: no station in registry"
                } else {
                    "Ground-truth pollen: no station within " +
                        "${POLLEN_STATION_RADIUS_MILES.toInt()} mi " +
                        "(nearest ${nearest.station.name}, " +
                        "${formatDistanceMiles(nearest.distanceMiles)})"
                }
            }
            is GroundTruthState.Loading ->
                "Ground-truth pollen: fetching ${state.nearest.station.name} " +
                    "(${formatDistanceMiles(state.nearest.distanceMiles)})"
            is GroundTruthState.Measured ->
                "Ground-truth pollen: ${state.nearest.station.name}, " +
                    "${formatDistanceMiles(state.nearest.distanceMiles)}, " +
                    "counted ${state.count.countDate}" +
                    if (isStaleCount(state.count.countDate, today)) " (latest published)" else ""
            is GroundTruthState.FetchFailed ->
                "Ground-truth pollen: ${state.nearest.station.name} fetch failed"
        }
    }
}
