package com.example

import com.example.data.pollen.CountKind
import com.example.data.pollen.CountLevel
import com.example.data.pollen.GroundTruthState
import com.example.data.pollen.PollenCachePolicy
import com.example.data.pollen.PollenParsers
import com.example.data.pollen.PollenRepository
import com.example.data.pollen.PollenStations
import com.example.data.pollen.countLevel
import com.example.data.pollen.isStaleCount
import com.example.data.pollen.measuredLine
import com.example.data.pollen.nearestStation
import com.example.data.pollen.nearestStationAnyDistance
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Ground-truth pollen/mold (1.0.3): nearest-station selection,
 * published level boundaries, stale labelling, parsers against
 * captured real station pages, and honest fallback.
 */
class GroundTruthPollenTest {

    // Dry Ridge, KY: no registry station within 75 mi (researched
    // 2026-12-23); nearest is Canton, OH at roughly 225 mi.
    @Test
    fun dryRidgeHasNoStationInRange() {
        assertNull(nearestStation(38.68, -84.60))
        val nearest = nearestStationAnyDistance(38.68, -84.60)
        assertNotNull(nearest)
        assertEquals("canton-oh", nearest!!.station.id)
        assertTrue(nearest.distanceMiles in 200.0..260.0)
    }

    @Test
    fun stLouisPlaceFindsStLouisStation() {
        val nearest = nearestStation(38.63, -90.20)
        assertNotNull(nearest)
        assertEquals("st-louis-county-mo", nearest!!.station.id)
        assertTrue(nearest.distanceMiles < 5.0)
    }

    @Test
    fun cantonPlaceFindsCantonStation() {
        val nearest = nearestStation(40.80, -81.38)
        assertEquals("canton-oh", nearest?.station?.id)
    }

    @Test
    fun levelBoundariesMatchPublishedScale() {
        assertEquals(CountLevel.ABSENT, countLevel(CountKind.TREE, 0))
        assertEquals(CountLevel.LOW, countLevel(CountKind.TREE, 14))
        assertEquals(CountLevel.MODERATE, countLevel(CountKind.TREE, 15))
        assertEquals(CountLevel.MODERATE, countLevel(CountKind.TREE, 89))
        assertEquals(CountLevel.HIGH, countLevel(CountKind.TREE, 90))
        assertEquals(CountLevel.HIGH, countLevel(CountKind.TREE, 1499))
        assertEquals(CountLevel.VERY_HIGH, countLevel(CountKind.TREE, 1500))
        assertEquals(CountLevel.LOW, countLevel(CountKind.GRASS, 4))
        assertEquals(CountLevel.MODERATE, countLevel(CountKind.GRASS, 5))
        assertEquals(CountLevel.HIGH, countLevel(CountKind.GRASS, 20))
        assertEquals(CountLevel.VERY_HIGH, countLevel(CountKind.GRASS, 200))
        assertEquals(CountLevel.LOW, countLevel(CountKind.WEED, 9))
        assertEquals(CountLevel.MODERATE, countLevel(CountKind.WEED, 10))
        assertEquals(CountLevel.HIGH, countLevel(CountKind.WEED, 50))
        assertEquals(CountLevel.VERY_HIGH, countLevel(CountKind.WEED, 500))
        assertEquals(CountLevel.LOW, countLevel(CountKind.MOLD, 6499))
        assertEquals(CountLevel.MODERATE, countLevel(CountKind.MOLD, 6500))
        assertEquals(CountLevel.HIGH, countLevel(CountKind.MOLD, 13000))
        assertEquals(CountLevel.VERY_HIGH, countLevel(CountKind.MOLD, 50000))
        assertNull(countLevel(CountKind.MOLD, null))
    }

    @Test
    fun staleLabellingNamesTheCountDate() {
        val station = PollenStations.all.first()
        val today = LocalDate.of(2026, 12, 23)
        assertTrue(isStaleCount(LocalDate.of(2026, 12, 21), today))
        assertFalse(isStaleCount(today, today))
        val line = measuredLine(station, 12.4, LocalDate.of(2026, 12, 21), today)
        assertTrue(line.contains("12 mi away"))
        assertTrue(line.contains("Mon, Dec 21"))
        assertFalse(line.contains("today"))
        assertTrue(measuredLine(station, 0.4, today, today).contains("counted today"))
    }

    @Test
    fun cachePolicyReusesWithinTtl() {
        assertTrue(PollenCachePolicy.isFresh(1_000L, 1_000L + PollenCachePolicy.TTL_MS - 1))
        assertFalse(PollenCachePolicy.isFresh(1_000L, 1_000L + PollenCachePolicy.TTL_MS))
        assertFalse(PollenCachePolicy.isFresh(0L, 1_000L))
    }

    // Captured from https://pollenandmold.stlouisco.com/ 2026-12-23.
    @Test
    fun parsesStLouisHomepageLevels() {
        val station = PollenStations.all.first { it.id == "st-louis-county-mo" }
        val html = """
            <table><tr><td>Most Recent Pollen and Mold Report</td></tr>
            <tr><td>Report Date:</td><td><a href="Pollen_Day.aspx?TargetID=13735">
            <strong>Wednesday, Dec 23, 2026</strong></a></td></tr>
            <tr><td>Tree Count:</td><td>Absent</td></tr>
            <tr><td>Grass Count:</td><td>Absent</td></tr>
            <tr><td>Weed Count:</td><td>Absent</td></tr>
            <tr><td>Mold Count:</td><td>Low</td></tr></table>
            <p>We provide the official area pollen and mold readings for
            other agencies and the media.</p>
        """.trimIndent()
        val count = PollenParsers.parse(station, html)
        assertNotNull(count)
        assertEquals(LocalDate.of(2026, 12, 23), count!!.countDate)
        assertEquals(CountLevel.ABSENT, count.levelFor(CountKind.TREE))
        assertEquals(CountLevel.LOW, count.levelFor(CountKind.MOLD))
        // Level-only station: no numeric count invented.
        assertNull(count.moldPerM3)
    }

    // Captured from Canton daily counts page, report 2026-10-16.
    @Test
    fun parsesCantonNumericTable() {
        val station = PollenStations.all.first { it.id == "canton-oh" }
        val html = """
            <h2>Canton City Public Health</h2>
            <h2>Reporting date: 2026-10-16</h2>
            <table><tr><td>Grass - 0</td><td>Tree - 0</td>
            <td>Weed - 3</td><td>Mold - 5320</td></tr>
            <tr><td>Species Present: None Observed</td>
            <td>Species Present: None Observed</td>
            <td>Species Present: Ragweed Goldenrod</td>
            <td>Species Present: Cladosporium (1740) Alternaria (10)
            Unidentified Molds (3570)</td></tr></table>
            <p>Counts represent Pollen grains or spores per cubic meter.</p>
        """.trimIndent()
        val count = PollenParsers.parse(station, html)
        assertNotNull(count)
        assertEquals(LocalDate.of(2026, 10, 16), count!!.countDate)
        assertEquals(0, count.grassPerM3)
        assertEquals(0, count.treePerM3)
        assertEquals(3, count.weedPerM3)
        assertEquals(5320, count.moldPerM3)
        assertEquals(CountLevel.LOW, count.levelFor(CountKind.WEED))
        assertEquals(CountLevel.LOW, count.levelFor(CountKind.MOLD))
        assertTrue(count.species.any { it.name.contains("Cladosporium") && it.countPerM3 == 1740 })
    }

    @Test
    fun unparseablePageReturnsNull() {
        val station = PollenStations.all.first()
        assertNull(PollenParsers.parse(station, "<html><body>Site maintenance</body></html>"))
    }

    @Test
    fun repositoryFallbacksAreHonest() = runTest {
        val repo = PollenRepository(fetchText = { throw IllegalStateException("offline") })
        // Disabled.
        assertEquals(GroundTruthState.Disabled, repo.lookup(38.63, -90.20, enabled = false))
        // No station in range for Dry Ridge.
        val noStation = repo.lookup(38.68, -84.60, enabled = true)
        assertTrue(noStation is GroundTruthState.NoStationInRange)
        // Station in range, fetch fails: honest failure, no count.
        val failed = repo.lookup(38.63, -90.20, enabled = true)
        assertTrue(failed is GroundTruthState.FetchFailed)
    }

    @Test
    fun repositoryCachesWithinTtl() = runTest {
        var fetches = 0
        var now = 1_000_000L
        val html = """
            Report Date: Wednesday, Dec 23, 2026
            Tree Count: Absent Grass Count: Absent
            Weed Count: Absent Mold Count: Low
        """.trimIndent()
        val repo = PollenRepository(
            fetchText = { fetches++; html },
            nowMs = { now }
        )
        val first = repo.lookup(38.63, -90.20, enabled = true)
        assertTrue(first is GroundTruthState.Measured)
        now += PollenCachePolicy.TTL_MS - 1
        repo.lookup(38.63, -90.20, enabled = true)
        assertEquals(1, fetches)
        now += 2
        repo.lookup(38.63, -90.20, enabled = true)
        assertEquals(2, fetches)
    }
}
