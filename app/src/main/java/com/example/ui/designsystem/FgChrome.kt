package com.example.ui.designsystem

import com.example.core.UnitFormatter
import com.example.data.mapper.pressureDescriptor
import com.example.data.mapper.visibilityDescriptor
import com.example.domain.model.FullWeatherState

/**
 * Immersive chrome, header battery, and ticker-pill decisions
 * (1.0.3, Robert's direction 2026-12-23). Pure functions so unit
 * tests cover the formatting and mode selection; the composables
 * and window calls live in MainActivity / WeatherNavDisplay.
 *
 * Hiding the Android status/navigation bars is a named deviation
 * from HIGdroid's "Android owns status/nav bars" rule, ordered by
 * Robert: immersive-sticky, swipe from the edge reveals the bars
 * temporarily, and the header battery indicator replaces the
 * hidden system battery readout.
 */

/** Hide system bars except in multi-window, where the system owns layout. */
fun shouldHideSystemBars(isInMultiWindowMode: Boolean): Boolean = !isInMultiWindowMode

data class BatteryState(val percent: Int, val charging: Boolean)

/**
 * Battery percent from ACTION_BATTERY_CHANGED extras; null when the
 * level/scale are missing or invalid — never a decorative number.
 */
fun batteryState(level: Int, scale: Int, status: Int): BatteryState? {
    if (level < 0 || scale <= 0) return null
    val percent = (level * 100 / scale).coerceIn(0, 100)
    // BatteryManager.BATTERY_STATUS_CHARGING = 2, _FULL = 5.
    val charging = status == 2 || status == 5
    return BatteryState(percent, charging)
}

fun batteryLabel(state: BatteryState): String =
    if (state.charging) "Battery ${state.percent} percent, charging"
    else "Battery ${state.percent} percent"

enum class TickerMode {
    /** Scrolling marquee text. */
    MARQUEE,

    /** Reduce Motion: static fact, rotating on the 6-second cadence. */
    ROTATE_STATIC
}

fun tickerMode(reduceMotion: Boolean): TickerMode =
    if (reduceMotion) TickerMode.ROTATE_STATIC else TickerMode.MARQUEE

/** Old Aura cadence for the static rotation. */
const val TICKER_ROTATE_MS: Long = 6_000L

/**
 * Ticker facts from the loaded weather only (Aura's set: visibility,
 * barometric pressure, wind, dew point). A missing fact is skipped,
 * never invented; no loaded weather means an empty list and no
 * pill. Sentence case for the iOS pill (Aura shouted in caps).
 * Humidity stays out: it already lives in the detail grid.
 */
fun buildTickerItems(state: FullWeatherState?, unitFormatter: UnitFormatter): List<String> =
    buildTickerItems(state?.current, unitFormatter)

fun buildTickerItems(
    current: com.example.domain.model.CurrentConditions?,
    unitFormatter: UnitFormatter
): List<String> {
    if (current == null) return emptyList()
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
