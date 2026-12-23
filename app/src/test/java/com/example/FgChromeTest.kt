package com.example

import com.example.core.UnitFormatter
import com.example.domain.model.CurrentConditions
import com.example.domain.model.WeatherCondition
import com.example.ui.designsystem.BatteryFillKind
import com.example.ui.designsystem.BatteryState
import com.example.ui.designsystem.TICKER_FADE_OUT_MS
import com.example.ui.designsystem.TICKER_GAP_MS
import com.example.ui.designsystem.TICKER_HOLD_MS
import com.example.ui.designsystem.TICKER_POP_IN_MS
import com.example.ui.designsystem.TickerMode
import com.example.ui.designsystem.batteryFillKind
import com.example.ui.designsystem.batteryLabel
import com.example.ui.designsystem.batteryState
import com.example.ui.designsystem.buildTickerItems
import com.example.ui.designsystem.contentBottomPaddingDp
import com.example.ui.designsystem.contentTopPaddingDp
import com.example.ui.designsystem.headerTopOffsetDp
import com.example.ui.designsystem.shouldHideSystemBars
import com.example.ui.designsystem.tickerMode
import com.example.ui.navigation.ScreenDestination
import com.example.ui.navigation.headerShowsMusic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Immersive chrome, battery, header, and ticker decisions (1.0.4). */
class FgChromeTest {

    @Test
    fun immersiveHiddenExceptMultiWindow() {
        assertTrue(shouldHideSystemBars(isInMultiWindowMode = false))
        assertFalse(shouldHideSystemBars(isInMultiWindowMode = true))
    }

    @Test
    fun batteryPercentAndCharging() {
        // BatteryManager status: 2 charging, 3 discharging, 5 full.
        assertEquals(72, batteryState(level = 72, scale = 100, status = 3)?.percent)
        assertEquals(false, batteryState(72, 100, 3)?.charging)
        assertEquals(true, batteryState(72, 100, 2)?.charging)
        assertEquals(true, batteryState(100, 100, 5)?.charging)
        assertEquals(50, batteryState(level = 1, scale = 2, status = 3)?.percent)
        assertNull(batteryState(level = -1, scale = 100, status = 3))
        assertNull(batteryState(level = 50, scale = 0, status = 3))
        assertEquals("Battery 72 percent", batteryLabel(batteryState(72, 100, 3)!!))
        assertEquals(
            "Battery 72 percent, charging",
            batteryLabel(batteryState(72, 100, 2)!!)
        )
    }

    @Test
    fun batteryFillKindPrecedence() {
        // Charging cyan wins over Low Power yellow and low red.
        assertEquals(
            BatteryFillKind.CHARGING,
            batteryFillKind(BatteryState(percent = 15, charging = true, powerSave = true))
        )
        assertEquals(
            BatteryFillKind.CHARGING,
            batteryFillKind(BatteryState(percent = 15, charging = true))
        )
        // Low Power yellow wins over low red.
        assertEquals(
            BatteryFillKind.LOW_POWER,
            batteryFillKind(BatteryState(percent = 15, charging = false, powerSave = true))
        )
        assertEquals(
            BatteryFillKind.LOW_POWER,
            batteryFillKind(BatteryState(percent = 76, charging = false, powerSave = true))
        )
        // Red at 20 and below, normal above.
        assertEquals(
            BatteryFillKind.LOW,
            batteryFillKind(BatteryState(percent = 20, charging = false))
        )
        assertEquals(
            BatteryFillKind.NORMAL,
            batteryFillKind(BatteryState(percent = 21, charging = false))
        )
        assertEquals(
            BatteryFillKind.NORMAL,
            batteryFillKind(BatteryState(percent = 100, charging = false))
        )
    }

    @Test
    fun batteryPowerSavePassthroughAndLabel() {
        assertEquals(true, batteryState(18, 100, 3, powerSave = true)?.powerSave)
        assertEquals(false, batteryState(18, 100, 3)?.powerSave)
        assertEquals(
            "Battery 18 percent, low power",
            batteryLabel(batteryState(18, 100, 3, powerSave = true)!!)
        )
        assertEquals(
            "Battery 76 percent, charging, low power",
            batteryLabel(batteryState(76, 100, 2, powerSave = true)!!)
        )
    }

    @Test
    fun headerSitsJustUnderCutout() {
        // 1.2.1: 2dp under the cutout inset; 8dp from the edge
        // on a device with no cutout (never glued to it).
        assertEquals(26f, headerTopOffsetDp(cutoutTopDp = 24f), 0.01f)
        assertEquals(50f, headerTopOffsetDp(cutoutTopDp = 48f), 0.01f)
        assertEquals(8f, headerTopOffsetDp(cutoutTopDp = 0f), 0.01f)
    }

    @Test
    fun contentTopPaddingClearsCutoutAndHeader() {
        // Header offset + 52 header + 12 gap; chips uncovered.
        assertEquals(72f, contentTopPaddingDp(cutoutTopDp = 0f), 0.01f)
        assertEquals(90f, contentTopPaddingDp(cutoutTopDp = 24f), 0.01f)
        assertEquals(114f, contentTopPaddingDp(cutoutTopDp = 48f), 0.01f)
        assertEquals(
            90f,
            contentTopPaddingDp(
                cutoutTopDp = 24f,
                headerHeightDp = 52f,
                gapDp = 12f
            ),
            0.01f
        )
    }

    @Test
    fun contentBottomPaddingClearsTickerAndRaisedCapsule() {
        // 1.2.1: 14 margin + 56 capsule + 8 gap + 36 ticker + 12.
        assertEquals(126f, contentBottomPaddingDp(), 0.01f)
        // The reserved space always covers margin+capsule+ticker,
        // so the last row scrolls clear in every skin.
        assertTrue(contentBottomPaddingDp() > 14f + 56f + 8f + 36f)
    }

    @Test
    fun musicToggleOnEveryTab() {
        // Robert, 1.0.4: "Music icon should still be there" — on
        // Forecast, Radar, Alerts, Air Quality, Settings, and the
        // pushed Sun & Moon screen. It was Forecast-only in 1.0.3.
        for (destination in ScreenDestination.entries) {
            assertTrue(destination.name, headerShowsMusic(destination, showSunMoon = false))
            assertTrue(destination.name, headerShowsMusic(destination, showSunMoon = true))
        }
        assertEquals(5, ScreenDestination.entries.size)
    }

    @Test
    fun tickerModeFollowsReduceMotion() {
        assertEquals(TickerMode.POP_CYCLE, tickerMode(reduceMotion = false))
        assertEquals(TickerMode.CROSSFADE, tickerMode(reduceMotion = true))
        // Corner-pill cadence: pop in, hold, fade out, gap, next.
        assertEquals(300L, TICKER_POP_IN_MS)
        assertEquals(4_500L, TICKER_HOLD_MS)
        assertEquals(300L, TICKER_FADE_OUT_MS)
        assertEquals(350L, TICKER_GAP_MS)
    }

    private fun current(
        visibilityM: Double? = null,
        pressurePa: Double? = null,
        windMs: Double? = null,
        dewPointC: Double? = null
    ) = CurrentConditions(
        observedAt = Instant.now(),
        station = null,
        condition = WeatherCondition.Rain,
        description = "Rain",
        tempC = 10.0,
        feelsLikeC = 10.0,
        dewPointC = dewPointC,
        humidityPct = 80.0,
        windMs = windMs,
        windGustMs = null,
        windDirDeg = null,
        pressurePa = pressurePa,
        visibilityM = visibilityM
    )

    @Test
    fun tickerFactsOnlyFromLoadedData() {
        val formatter = UnitFormatter(useMetric = false)
        assertTrue(buildTickerItems(null as CurrentConditions?, formatter).isEmpty())
        assertTrue(buildTickerItems(current(), formatter).isEmpty())
        val items = buildTickerItems(
            current(visibilityM = 16093.0, pressurePa = 101325.0, windMs = 4.47, dewPointC = 5.0),
            formatter
        )
        assertEquals(4, items.size)
        assertTrue(items[0].startsWith("Visibility:"))
        assertTrue(items[1].startsWith("Pressure:"))
        assertTrue(items[2].startsWith("Wind:"))
        assertTrue(items[3].startsWith("Dew point:"))
        // Missing facts skipped, never invented; humidity never repeats.
        val partial = buildTickerItems(current(windMs = 4.47), formatter)
        assertEquals(1, partial.size)
        assertFalse(partial.any { it.contains("Humidity") })
    }
}
