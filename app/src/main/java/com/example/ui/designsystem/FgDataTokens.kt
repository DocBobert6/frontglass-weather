package com.example.ui.designsystem

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.example.domain.model.AlertSeverity

/**
 * Data color scales (severity, AQI, temperature, precipitation) in the
 * iOS system palette, plus the motion springs. Semantic UI colors live
 * in [FgTokens]; radar legend colors are the NWS reflectivity scale.
 */
object FgColors {

    /** The de-facto brand accent, pasted 13 times before tokenisation. */
    val Accent: Color get() = FgTokens.Accent
    val OnAccent: Color get() = FgTokens.OnAccent
    val AccentContainer: Color get() = FgTokens.PanelLight

    /** Warning amber — stale-data text and error icons. */
    val Warning: Color get() = FgTokens.SystemOrange

    /** Water blue — precipitation icons and rain-chance text. */
    val Water: Color get() = FgTokens.Accent
    val PopBlue: Color get() = FgTokens.Accent

    /** Sunset coral — the sunset icon. */
    val Sunset: Color get() = FgTokens.SystemOrange

    /** Rain — the animated rain streaks in the sky. */
    val Rain: Color get() = FgTokens.Accent

    /**
     * Moon shadow — fixed dark in both modes. A phase shadow must read as
     * dark; the scheme surface would go light in light mode and break the
     * phase rendering.
     */
    val MoonShadow: Color = Color(0xFF0F172A)

    /** Moon blue — the "Next Full Moon" text. */
    val MoonBlue: Color get() = FgTokens.SystemTeal

    /** Pollen gauge "has data" green — the active gauge icon tint. */
    val PollenActive: Color get() = FgTokens.SystemGreen

    /**
     * Minute-cast bar colour by precipitation rate (mm/h): light rain is
     * blue, moderate amber, heavy red; the baseline is a faint neutral.
     */
    fun precipColor(mmPerHour: Double): Color =
        when {
            mmPerHour > 5.0 -> FgTokens.SystemRed
            mmPerHour > 2.0 -> FgTokens.SystemOrange
            mmPerHour > 0.1 -> FgTokens.Accent
            else -> FgTokens.SecondaryLabel.copy(alpha = 0.25f)
        }

    /**
     * Radar echo-intensity legend (dBZ bands), used by the Radar
     * screen's legend row. Chips are sampled from the exact Apple
     * palette the shader chain renders (1.0.2), at each band's
     * representative reflectivity, for the current appearance.
     * Snow is the pale blue-white variant used when a source flags
     * frozen precipitation.
     * Labels are ranges only (1.0.4): the wordy labels overflowed
     * the legend row and stacked "Snow" letter by letter on
     * Robert's phone; ascending dBZ ranges keep the meaning clear
     * in one line. Must match RADAR_LEGEND_LABELS in
     * MapLibreRadarScreen, whose width model is unit-tested.
     */
    val RadarLegend: List<Pair<String, Color>>
        get() {
            val dark = FgTokens.dark
            fun chip(dbz: Float, snow: Boolean = false): Color =
                Color(com.example.ui.radar.engine.radarPaletteArgb(dbz, dark, snow))
                    .copy(alpha = 1f)
            return listOf(
                "5\u201320" to chip(12f),
                "20\u201335" to chip(27f),
                "35\u201350" to chip(42f),
                "50\u201365" to chip(57f),
                "Snow" to chip(20f, snow = true),
            )
        }

    /**
     * The one severity scale, shared by Home and Alerts. Sentence-case
     * labels; iOS system colors.
     */
    fun severityStyle(severity: AlertSeverity): Pair<Color, String> =
        when (severity) {
            AlertSeverity.Extreme -> FgTokens.SystemRed to "Extreme"
            AlertSeverity.Severe -> FgTokens.SystemOrange to "Severe"
            AlertSeverity.Moderate -> FgTokens.SystemYellow to "Moderate"
            AlertSeverity.Minor -> FgTokens.Accent to "Advisory"
            AlertSeverity.Unknown -> Color(0xFF5856D6) to "Statement"
        }

    fun severityColor(severity: AlertSeverity): Color = severityStyle(severity).first
    fun severityLabel(severity: AlertSeverity): String = severityStyle(severity).second

    /** Rank for picking the most severe alert (the banner shows that one). */
    fun severityRank(severity: AlertSeverity): Int = when (severity) {
        AlertSeverity.Extreme -> 4
        AlertSeverity.Severe -> 3
        AlertSeverity.Moderate -> 2
        AlertSeverity.Minor -> 1
        AlertSeverity.Unknown -> 0
    }

    /** Temperature → colour for the 7-day range bars (cold blue → warm orange/red). */
    fun tempColor(tempC: Double): Color = when {
        tempC < 0.0 -> Color(0xFF5856D6)
        tempC < 10.0 -> FgTokens.Accent
        tempC < 20.0 -> FgTokens.SystemTeal
        tempC < 27.0 -> FgTokens.SystemGreen
        tempC < 32.0 -> FgTokens.SystemOrange
        else -> FgTokens.SystemRed
    }

    /** UV index → the EPA category word. */
    fun uvCategory(uv: Double): String = when {
        uv < 3.0 -> "Low"
        uv < 6.0 -> "Moderate"
        uv < 8.0 -> "High"
        uv < 11.0 -> "Very High"
        else -> "Extreme"
    }

    /** Cloud cover % → a plain-language description. */
    fun cloudCoverDesc(pct: Double): String = when {
        pct < 10.0 -> "Clear sky"
        pct < 30.0 -> "Mostly clear"
        pct < 60.0 -> "Partly cloudy"
        pct < 90.0 -> "Mostly cloudy"
        else -> "Overcast"
    }

    /**
     * The one AQI band scale (the Air screen's complete 6-band version; Home
     * pasted a truncated copy of the same scale). Null means unavailable —
     * never a made-up value — and renders as secondary label.
     */
    fun aqiColor(aqi: Int?): Color =
        when {
            aqi == null -> FgTokens.SecondaryLabel
            aqi <= 50 -> FgTokens.SystemGreen
            aqi <= 100 -> FgTokens.SystemYellow
            aqi <= 150 -> FgTokens.SystemOrange
            aqi <= 200 -> FgTokens.SystemRed
            aqi <= 300 -> Color(0xFFAF52DE)
            else -> Color(0xFF8E8E93)
        }
}

/**
 * Motion tokens: the one spring set every press / selection / bar / sheet
 * animation references. Duration/easing curves are kept only for page
 * enter/exit transitions. Springs collapse to instant changes when reduced
 * motion is on. (The bouncier expressive set was removed with the palette
 * system in R1; there is a single motion treatment now.)
 */
data class FgSprings(
    /** Press squash on pills and buttons. */
    val press: SpringSpec<Float>,
    /** Selection morph on nav / tab pills. */
    val selection: SpringSpec<Float>,
    /** Floating bar hide/show. */
    val bar: SpringSpec<Float>,
    /** Sheets and expanding cards. */
    val sheet: SpringSpec<Float>
)

object FgMotion {
    val standardSprings: FgSprings = FgSprings(
        press = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        selection = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        bar = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        sheet = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )



    /**
     * True when the user turned animations off system-wide
     * (animator duration scale = 0). Callers switch to instant state changes.
     */
    fun reducedMotion(context: Context): Boolean =
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f

    /** Composable wrapper for [reducedMotion]: the animator scale is read once. */
    @Composable
    fun rememberReducedMotion(): Boolean {
        val context = LocalContext.current
        return remember { reducedMotion(context) }
    }

    /**
     * The animation spec for one interactive spring (2.4d): the chosen
     * spring set, or an instant (0ms) tween when reduced motion is on.
     * Returns a [FiniteAnimationSpec] so it also fits `scaleIn` /
     * `scaleOut`, which do not take a general animation spec. The caller
     * picks which spring of the set with [pick] — `{ press }`, `{ bar }` …
     */
    @Composable
    fun <T> spec(pick: FgSprings.() -> FiniteAnimationSpec<T>): FiniteAnimationSpec<T> =
        if (FgTokens.reduceMotion || rememberReducedMotion()) tween(durationMillis = 0) else standardSprings.pick()
}
