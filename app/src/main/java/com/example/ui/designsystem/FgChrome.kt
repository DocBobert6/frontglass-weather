package com.example.ui.designsystem

import com.example.core.UnitFormatter
import com.example.data.mapper.pressureDescriptor
import com.example.data.mapper.visibilityDescriptor
import com.example.domain.model.FullWeatherState

/**
 * Immersive chrome, header battery, and ticker-pill decisions
 * (1.0.3, Robert's direction 2026-12-23; battery shape, corner
 * ticker pill, and header inset reworked 1.0.4). Pure functions so unit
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

data class BatteryState(
    val percent: Int,
    val charging: Boolean,
    val powerSave: Boolean = false
)

/** Which color family the battery fill uses (iOS reference, 1.0.4). */
enum class BatteryFillKind {
    /** Label color (black in light mode, white in dark). */
    NORMAL,

    /** System red at 20 percent or below. */
    LOW,

    /** System yellow while Low Power Mode is on. */
    LOW_POWER,

    /** Otto cyan with the sweeping shimmer band while charging. */
    CHARGING
}

/**
 * Fill precedence: charging wins over everything (Otto's rule, so
 * the cyan pulse is never masked), then Low Power yellow over the
 * low-battery red (the iOS rule), then red at 20 percent or below.
 */
fun batteryFillKind(state: BatteryState): BatteryFillKind = when {
    state.charging -> BatteryFillKind.CHARGING
    state.powerSave -> BatteryFillKind.LOW_POWER
    state.percent <= 20 -> BatteryFillKind.LOW
    else -> BatteryFillKind.NORMAL
}

/**
 * Battery percent from ACTION_BATTERY_CHANGED extras; null when the
 * level/scale are missing or invalid — never a decorative number.
 */
fun batteryState(
    level: Int,
    scale: Int,
    status: Int,
    powerSave: Boolean = false
): BatteryState? {
    if (level < 0 || scale <= 0) return null
    val percent = (level * 100 / scale).coerceIn(0, 100)
    // BatteryManager.BATTERY_STATUS_CHARGING = 2, _FULL = 5.
    val charging = status == 2 || status == 5
    return BatteryState(percent, charging, powerSave)
}

fun batteryLabel(state: BatteryState): String {
    val base = "Battery ${state.percent} percent"
    return when {
        state.charging && state.powerSave -> "$base, charging, low power"
        state.charging -> "$base, charging"
        state.powerSave -> "$base, low power"
        else -> base
    }
}

/**
 * Header top offset from the screen's top edge (1.2.1, Robert:
 * "just underneath where the camera cutout is"). With a cutout
 * the header sits [marginUnderCutoutDp] below the cutout inset;
 * without one it keeps a sane [marginNoCutoutDp] from the edge
 * instead of gluing to it. Pure arithmetic, unit-tested; the
 * composable feeds it the real cutout inset.
 */
fun headerTopOffsetDp(
    cutoutTopDp: Float,
    marginUnderCutoutDp: Float = 2f,
    marginNoCutoutDp: Float = 8f
): Float =
    if (cutoutTopDp > 0f) cutoutTopDp + marginUnderCutoutDp
    else marginNoCutoutDp

/**
 * Top padding the scrolling content needs so the floating header
 * pill never covers it (1.0.4 fix; 1.2.1 header raised): header
 * top offset + the 52dp header + a 12dp gap. Place chips stay
 * fully uncovered in every skin.
 */
fun contentTopPaddingDp(
    cutoutTopDp: Float,
    headerHeightDp: Float = 52f,
    gapDp: Float = 12f
): Float = headerTopOffsetDp(cutoutTopDp) + headerHeightDp + gapDp

/**
 * Bottom clearance the scrolling content reserves so its last
 * row can scroll fully clear of the ticker pill/bar and the
 * raised tab capsule (1.2.1): capsule bottom margin + capsule +
 * ticker gap + ticker + 12dp breathing room. FgBars feeds the
 * real metrics; the arithmetic is unit-tested here.
 */
fun contentBottomPaddingDp(
    capsuleBottomMarginDp: Float = 14f,
    barHeightDp: Float = 56f,
    tickerGapDp: Float = 8f,
    tickerHeightDp: Float = 36f,
    breathingRoomDp: Float = 12f
): Float =
    capsuleBottomMarginDp + barHeightDp + tickerGapDp +
        tickerHeightDp + breathingRoomDp

/**
 * Corner ticker pill motion (1.0.4, Robert's direction): a small
 * pill in the bottom-right corner shows one fact at a time — it
 * pops in, holds, fades out, and the next fact pops in. The old
 * full-width marquee is gone.
 */
enum class TickerMode {
    /** Pop in (scale + fade), hold, fade out, next fact. */
    POP_CYCLE,

    /** Reduce Motion: crossfade only, no scale. */
    CROSSFADE
}

fun tickerMode(reduceMotion: Boolean): TickerMode =
    if (reduceMotion) TickerMode.CROSSFADE else TickerMode.POP_CYCLE

/** How long one ticker fact stays fully visible, in milliseconds. */
const val TICKER_HOLD_MS: Long = 4_500L

/** Ticker fade-out duration, in milliseconds. */
const val TICKER_FADE_OUT_MS: Long = 300L

/** Empty gap between one fact fading out and the next popping in. */
const val TICKER_GAP_MS: Long = 350L

/** Ticker pop-in / crossfade-in duration, in milliseconds. */
const val TICKER_POP_IN_MS: Long = 300L

/**
 * Ticker facts from the loaded weather only (Aura's set: visibility,
 * barometric pressure, wind, dew point). A missing fact is skipped,
 * never invented; no loaded weather means an empty list and no
 * pill. Sentence case for the small corner pill (Aura shouted in
 * caps); labels stay short so the pill stays small.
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
        items.add("Pressure: ${unitFormatter.formatPressure(it)}$desc")
    }
    current.windMs?.let {
        items.add("Wind: ${unitFormatter.formatWindSpeed(it)}")
    }
    current.dewPointC?.let {
        items.add("Dew point: ${unitFormatter.formatTemperature(it)}")
    }
    return items
}

/**
 * Ticker form per skin (1.2.0). Retro gets Aura's rotating fact
 * bar: full width, ticker blue, one fact every 6 seconds, in the
 * same reserved slot above the tab capsule — the no-cover-content
 * rule (reserved space in the scroll padding) holds in every skin.
 * Every other skin keeps the 1.0.4 corner pill.
 */
enum class TickerForm {
    CORNER_PILL,
    RETRO_BAR
}

fun tickerForm(skin: String): TickerForm =
    if (skin == FgSkin.RETRO) TickerForm.RETRO_BAR else TickerForm.CORNER_PILL

/** Retro fact-bar rotation period: Aura's 6 seconds. */
const val RETRO_TICKER_PERIOD_MS: Long = 6_000L

/**
 * Header contents per tab and skin (hard requirement, 1.0.4):
 * music toggle and battery are present on every tab in every skin,
 * Sun & Moon included. Pure so the matrix is unit-tested.
 */
fun headerShowsBattery(
    destinationName: String,
    showSunMoon: Boolean,
    skin: String
): Boolean = true

fun headerShowsMusicForSkin(
    destinationName: String,
    showSunMoon: Boolean,
    skin: String
): Boolean = true

/**
 * Diagnostics skin line (1.2.0): active skin, CRT state, music set.
 * Pure so the exact wording is unit-tested.
 */
fun skinDiagnosticsLine(
    skin: String,
    crtSettingEnabled: Boolean,
    reduceTransparency: Boolean,
    musicSetLabel: String
): String {
    val crt = when {
        FgSkin.normalize(skin) != FgSkin.RETRO -> "CRT n/a (Retro only)"
        !crtSettingEnabled -> "CRT off"
        reduceTransparency -> "CRT on, held off by Reduce Transparency"
        else -> "CRT on"
    }
    return "Design ${FgSkin.labelFor(skin)}; $crt; music $musicSetLabel"
}
