package com.example

import com.example.data.mapper.WeatherMappers
import com.example.domain.model.WeatherCondition
import com.example.ui.widget.AppIconArtwork
import com.example.ui.widget.MAIN_CONDITION_SP
import com.example.ui.widget.MAIN_HIGHLOW_SP
import com.example.ui.widget.MAIN_ICON_DP
import com.example.ui.widget.MAIN_LOGO_SP
import com.example.ui.widget.MAIN_PLACE_SP
import com.example.ui.widget.MAIN_TEMP_SP
import com.example.ui.widget.MAIN_TICKER_SP
import com.example.ui.widget.MAIN_UPDATED_SP
import com.example.ui.widget.STRIP_ICON_DP
import com.example.ui.widget.STRIP_LABEL_SP
import com.example.ui.widget.STRIP_TEMP_SP
import com.example.ui.widget.WidgetConditionIcon
import com.example.ui.widget.appArtwork
import com.example.ui.widget.appIconArtworkFor
import com.example.ui.widget.conditionToWidgetIcon
import com.example.ui.widget.mainWidgetSizing
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Widget audit #4, item D: the widget draws the SAME artwork as the
 * app, and its Inter type sizes read like the app's typography.
 *
 * Pure Kotlin — no Compose, no Android — so it runs in the kotlinc +
 * JUnit harness. `getWeatherIcon` itself is Compose (CI-only); what
 * is pinned here is the pure mirror of it ([appIconArtworkFor]), the
 * widget's selection ([conditionToWidgetIcon]) agreeing with that
 * mirror for every condition day and night, and — by reading the
 * shipped drawable XMLs — the widget drawables matching the app's
 * vectors by path/geometry, not just by name. The drawable/layout
 * files are found via the `frontglass.repo.root` system property (the
 * pure-test script passes it) with a walk-up fallback for CI, where
 * the test working directory is the module dir.
 */
class WidgetAppIconArtworkTest {

    // --- Locating the source tree --------------------------------------

    private fun repoRoot(): File {
        System.getProperty("frontglass.repo.root")?.let { return File(it) }
        System.getenv("FRONTGLASS_REPO")?.let { return File(it) }
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/res/drawable/ic_widget_sunny.xml").isFile) return dir
            dir = dir.parentFile
        }
        throw AssertionError(
            "Could not locate the repo root: no frontglass.repo.root property, " +
                "no FRONTGLASS_REPO env, no app/src/main/res/drawable/ic_widget_sunny.xml " +
                "walking up from user.dir=${System.getProperty("user.dir")}, "
        )
    }

    private fun drawableXml(artwork: AppIconArtwork): String {
        val file = File(repoRoot(), "app/src/main/res/drawable/${artwork.widgetDrawableName}.xml")
        assertTrue("missing drawable ${artwork.widgetDrawableName}.xml", file.isFile)
        return file.readText()
    }

    private fun widgetLayoutXml(name: String): String {
        val file = File(repoRoot(), "app/src/main/res/layout/$name.xml")
        assertTrue("missing layout $name.xml", file.isFile)
        return file.readText()
    }

    // --- The app's artwork, for every condition day and night -----------

    @Test
    fun testAppArtworkForMapsEveryConditionDayAndNight() {
        // Explicit table: every WeatherCondition, day and night — the
        // same branches as getWeatherIcon in HomeScreen.kt.
        val expected = listOf(
            Triple(WeatherCondition.ClearDay, true, AppIconArtwork.FgSun),
            Triple(WeatherCondition.ClearDay, false, AppIconArtwork.FgMoon),
            Triple(WeatherCondition.ClearNight, true, AppIconArtwork.FgMoon),
            Triple(WeatherCondition.ClearNight, false, AppIconArtwork.FgMoon),
            Triple(WeatherCondition.PartlyCloudyDay, true, AppIconArtwork.FgPartlyDay),
            Triple(WeatherCondition.PartlyCloudyDay, false, AppIconArtwork.FgPartlyNight),
            Triple(WeatherCondition.PartlyCloudyNight, true, AppIconArtwork.FgPartlyDay),
            Triple(WeatherCondition.PartlyCloudyNight, false, AppIconArtwork.FgPartlyNight),
            Triple(WeatherCondition.Cloudy, true, AppIconArtwork.FgCloud),
            Triple(WeatherCondition.Cloudy, false, AppIconArtwork.FgCloud),
            Triple(WeatherCondition.Fog, true, AppIconArtwork.FgFog),
            Triple(WeatherCondition.Fog, false, AppIconArtwork.FgFog),
            Triple(WeatherCondition.Haze, true, AppIconArtwork.FgFog),
            Triple(WeatherCondition.Haze, false, AppIconArtwork.FgFog),
            Triple(WeatherCondition.Drizzle, true, AppIconArtwork.FgRain),
            Triple(WeatherCondition.Drizzle, false, AppIconArtwork.FgRain),
            Triple(WeatherCondition.Rain, true, AppIconArtwork.FgRain),
            Triple(WeatherCondition.Rain, false, AppIconArtwork.FgRain),
            Triple(WeatherCondition.HeavyRain, true, AppIconArtwork.FgRain),
            Triple(WeatherCondition.HeavyRain, false, AppIconArtwork.FgRain),
            Triple(WeatherCondition.Thunderstorm, true, AppIconArtwork.FgStorm),
            Triple(WeatherCondition.Thunderstorm, false, AppIconArtwork.FgStorm),
            Triple(WeatherCondition.Snow, true, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.Snow, false, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.Sleet, true, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.Sleet, false, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.FreezingRain, true, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.FreezingRain, false, AppIconArtwork.FgSnow),
            Triple(WeatherCondition.Windy, true, AppIconArtwork.FgWind),
            Triple(WeatherCondition.Windy, false, AppIconArtwork.FgWind),
            Triple(WeatherCondition.Unknown, true, AppIconArtwork.FgSun),
            Triple(WeatherCondition.Unknown, false, AppIconArtwork.FgNightsStay)
        )
        assertEquals(WeatherCondition.entries.size * 2, expected.size)
        for ((condition, isDaytime, artwork) in expected) {
            assertEquals(
                "$condition day=$isDaytime",
                artwork,
                appIconArtworkFor(condition, isDaytime)
            )
        }
    }

    @Test
    fun testWidgetSelectionAgreesWithAppForEveryConditionDayAndNight() {
        // The widget's conditionToWidgetIcon and the app's
        // getWeatherIcon (via its pure mirror) must name the same
        // artwork for all 32 pairs — including the three the old
        // mapping got wrong: ClearDay at night (was a sun, app shows
        // the DarkMode moon), Windy (was a cloud, app shows Air),
        // Unknown at night (was the plain moon, app shows NightsStay).
        for (condition in WeatherCondition.entries) {
            for (isDaytime in listOf(true, false)) {
                assertEquals(
                    "$condition day=$isDaytime",
                    appIconArtworkFor(condition, isDaytime),
                    conditionToWidgetIcon(condition, isDaytime).appArtwork()
                )
            }
        }
    }

    @Test
    fun testAppMirrorAndWidgetMirrorNameTheSameArtwork() {
        // The hole that let Unknown-at-night diverge: the agreement test
        // above compares the widget's two mirrors with each other, but
        // nothing compared either of them with the app's pure mirror
        // (hourlyCellIconName) — so appIconArtworkFor could say
        // NightsStay while getWeatherIcon's mirror said Moon and every
        // test stayed green. This closes it: the widget mirror's
        // appIconName must equal the app mirror's name for all 32 pairs.
        for (condition in WeatherCondition.entries) {
            for (isDaytime in listOf(true, false)) {
                assertEquals(
                    "$condition day=$isDaytime",
                    WeatherMappers.hourlyCellIconName(condition, isDaytime),
                    appIconArtworkFor(condition, isDaytime).appIconName
                )
            }
        }
    }

    @Test
    fun testEveryArtworkNamesADistinctWidgetDrawable() {
        val names = AppIconArtwork.entries.map { it.widgetDrawableName }
        assertEquals(AppIconArtwork.entries.size, names.distinct().size)
        for (name in names) {
            assertTrue(name, name.startsWith("ic_widget_"))
        }
        // The widget's selection covers every artwork: no artwork is
        // unreachable from a WidgetConditionIcon.
        val reachable = WidgetConditionIcon.entries.map { it.appArtwork() }.toSet()
        assertEquals(AppIconArtwork.entries.toSet(), reachable)
    }

    // --- The shipped drawables match the app's vectors by geometry -----

    @Test
    fun testEveryArtworkGeometryMatchesItsShippedDrawable() {
        // Each artwork's pathData strings must appear VERBATIM in its
        // drawable XML — this is the geometry check, not a name check:
        // a drawable renamed without its paths, or reverted to the old
        // simplified artwork, fails here. Viewport and fill rule are
        // checked too (the crescents need evenOdd; nothing else does).
        for (artwork in AppIconArtwork.entries) {
            val xml = drawableXml(artwork)
            assertTrue("${artwork.widgetDrawableName}: 24x24 viewport", xml.contains("android:viewportWidth=\"24\""))
            assertTrue("${artwork.widgetDrawableName}: 24x24 viewport", xml.contains("android:viewportHeight=\"24\""))
            for (pathData in artwork.fillPathData) {
                assertTrue(
                    "${artwork.widgetDrawableName}: fill pathData missing from XML",
                    xml.contains(pathData)
                )
            }
            for (pathData in artwork.strokePathData) {
                assertTrue(
                    "${artwork.widgetDrawableName}: stroke pathData missing from XML",
                    xml.contains(pathData)
                )
            }
            assertEquals(
                "${artwork.widgetDrawableName}: evenOdd fill",
                artwork.usesEvenOddFill,
                xml.contains("android:fillType=\"evenOdd\"")
            )
        }
    }

    @Test
    fun testEveryWidgetDrawableCarriesFgColours() {
        // Build 1: the drawables carry their OWN colours — the render
        // path no longer tints (see WidgetRemoteViews), so the old
        // all-white rule is inverted. Every fill and stroke colour
        // must be in the Frontglass palette, every drawable must have the
        // transparent outline, and every drawable except the wind
        // lines must carry a non-white illustration colour (yellow
        // sun, grey cloud, blue rain). The wind glyph is white lines
        // with a transparent outline by design — its illustrated
        // construction is the double stroke (black under-stroke for
        // the outline, white over-stroke for the line itself).
        val palette = setOf(
            "#00000000", "#FFCC00", "#FFE680", "#F2F2F7", "#C7C7CC",
            "#AEAEB2", "#8E8E93", "#FFFFFF", "#007AFF", "#E5E5EA"
        )
        for (artwork in AppIconArtwork.entries) {
            val xml = drawableXml(artwork)
            val fills = Regex("android:fillColor=\"([^\"]+)\"").findAll(xml).map { it.groupValues[1] }.toList()
            val strokes = Regex("android:strokeColor=\"([^\"]+)\"").findAll(xml).map { it.groupValues[1] }.toList()
            if (artwork != AppIconArtwork.FgWind) {
                assertTrue("${artwork.widgetDrawableName}: no fill path", fills.isNotEmpty())
            }
            assertTrue("${artwork.widgetDrawableName}: no stroke path", strokes.isNotEmpty())
            for (colour in fills + strokes) {
                assertTrue("${artwork.widgetDrawableName}: $colour not in Frontglass palette", colour in palette)
            }
            assertTrue("${artwork.widgetDrawableName}: transparent outline", strokes.contains("#00000000"))
            if (artwork == AppIconArtwork.FgWind) {
                assertTrue("windy: transparent under-stroke", xml.contains("android:strokeWidth=\"3\""))
                assertTrue("windy: grey over-stroke", xml.contains("android:strokeWidth=\"1.5\""))
            } else {
                assertTrue(
                    "${artwork.widgetDrawableName}: illustrated colour, not monochrome",
                    (fills + strokes).any { it != "#FFFFFF" && it != "#00000000" }
                )
            }
        }
    }

    // --- Inter type sizes read like the app's typography -----------------
    // App references (Type.kt / HomeScreen.kt): hero temp displayLarge
    // 72sp with a 68dp icon, place titleLarge 22sp, condition
    // titleMedium 16sp, hourly label labelSmall 11sp, hourly temp
    // titleMedium 16sp with a 32dp icon. The widget cannot use 72sp
    // literally (a 2x2 widget is ~180-280dp wide), so alignment means
    // the same PROPORTIONS at the widget's icon sizes.

    @Test
    fun testHeroTempMatchesAppProportions() {
        // The hero temp was 34sp — 0.47x the app's 72sp, while every
        // other widget size sat at 0.59-0.92x its app counterpart.
        // 44sp restores the app's proportions: temp/icon 44/44 = 1.0
        // against the app's 72/68 = 1.06, and temp/place 44/13 = 3.38
        // against the app's 72/22 = 3.27.
        assertEquals(44f, MAIN_TEMP_SP)
        assertEquals(44f, MAIN_ICON_DP)
        assertTrue(abs(MAIN_TEMP_SP / MAIN_ICON_DP - 72f / 68f) < 0.1f)
        assertTrue(abs(MAIN_TEMP_SP / MAIN_PLACE_SP - 72f / 22f) < 0.2f)
        // The hero dominates the place line the way the app's does.
        assertTrue(MAIN_TEMP_SP / MAIN_PLACE_SP > 3.0f)
        // At a LARGE placement the hero renders 66sp, close to the
        // app's 72sp hero.
        assertEquals(66f, mainWidgetSizing(400, 400).tempSp)
    }

    @Test
    fun testOtherWidgetSizesAlreadyMatchTheApp() {
        // These were already aligned and must not drift: place 13sp
        // (app 22sp at the widget's scale), condition / high-low 12sp
        // (app titleMedium 16sp), updated 10sp (app labelSmall 11sp),
        // logo 12sp and ticker 11sp (app label sizes).
        assertEquals(13f, MAIN_PLACE_SP)
        assertEquals(12f, MAIN_CONDITION_SP)
        assertEquals(12f, MAIN_HIGHLOW_SP)
        assertEquals(10f, MAIN_UPDATED_SP)
        assertEquals(12f, MAIN_LOGO_SP)
        assertEquals(11f, MAIN_TICKER_SP)
        // Strip: label 11sp IS the app's labelSmall 11sp; temp 15sp
        // is within 1sp of the app's titleMedium 16sp; icon 28dp
        // against the app's 32dp. Icon sizes are pinned: 44dp main,
        // 28dp strip at DEFAULT scale.
        assertEquals(11f, STRIP_LABEL_SP)
        assertEquals(15f, STRIP_TEMP_SP)
        assertEquals(28f, STRIP_ICON_DP)
    }

    // --- Bitmap text only, no host-resolved fonts -----------------------

    @Test
    fun testWidgetLayoutsUseBitmapTextOnly() {
        // The @font/ XML route failed on a Pixel launcher (all
        // widgets rendered system sans, proved 2026-11-16), so widget
        // text is bitmap-rendered sentence-case text and no widget layout may
        // carry a TextView, a fontFamily, a <Space> or an <include>.
        // (widget_preview.xml is the picker preview, not a widget
        // layout, and is out of scope here.)
        for (name in listOf("widget_main", "widget_strip", "widget_radar")) {
            val xml = widgetLayoutXml(name)
            assertTrue("$name: no TextView", !xml.contains("<TextView"))
            assertTrue("$name: no fontFamily", !xml.contains("fontFamily"))
            assertTrue("$name: no Space", !xml.contains("<Space"))
            assertTrue("$name: no include", !xml.contains("<include"))
        }
    }

    @Test
    fun testStripAndRadarLayoutsContainNoPlainView() {
        // Plain android.view.View is not a @RemoteView-allowed class
        // and kills a widget (audit #4 item A). The strip and radar
        // layouts contain none. The main layout's six weight-1 spacer
        // Views are Worker A's item to replace — this test deliberately
        // does not assert on widget_main.xml, so it stays green
        // before and after that fix lands.
        for (name in listOf("widget_strip", "widget_radar")) {
            val xml = widgetLayoutXml(name)
            assertTrue("$name: no plain View", !xml.contains("<View"))
        }
    }
}
