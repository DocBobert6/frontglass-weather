package com.example

import com.example.data.mapper.WeatherMappers
import com.example.domain.model.WeatherCondition
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Frontglass illustrated icon set (Build 1, v0.5.0) — pure Kotlin, so it
 * runs in the kotlinc + JUnit harness.
 *
 * `getWeatherIcon` itself is Compose (CI-only), so — the same pattern
 * as WidgetAppIconArtworkTest — what is pinned here is everything pure
 * underneath it:
 *
 * 1. The pure name mirror [WeatherMappers.hourlyCellIconName] returns
 *    the new Frontglass glyph name for every condition, day and night.
 * 2. A source guard over HomeScreen.kt's `getWeatherIcon` body: no
 *    Material weather icon (WbSunny, Cloud, WaterDrop, AcUnit,
 *    Thunderstorm, Air, DarkMode, NightsStay) is reachable from it,
 *    and every Frontglass vector is referenced by it. The guard fails on
 *    the 0.4.3 tree (Material icons in the body) and passes on the fix
 *    — the discrimination the plan requires.
 * 3. The vectors themselves exist in FgConditionIcons.kt under their
 *    Fg names.
 *
 * Source files are found via the `frontglass.repo.root` system property (the
 * pure-test script passes it); the fallback walks up from the working
 * directory, then tries this worker's scratch worktree.
 */
class FgConditionIconsTest {

    private fun repoRoot(): File {
        System.getProperty("frontglass.repo.root")?.let { return File(it) }
        var dir: File? = File(System.getProperty("user.dir")).absoluteFile
        while (dir != null) {
            if (File(dir, "app/src/main/java/com/example/ui/home/HomeScreen.kt").exists()) return dir
            dir = dir.parentFile
        }
        throw IllegalStateException(
            "Could not locate the repo root: no frontglass.repo.root property, " +
                "no HomeScreen.kt walking up from user.dir=${System.getProperty("user.dir")}, "
        )
    }

    private fun homeScreenSource(): String =
        File(repoRoot(), "app/src/main/java/com/example/ui/home/HomeScreen.kt").readText()

    private fun ws4000IconsSource(): String =
        File(repoRoot(), "app/src/main/java/com/example/ui/home/FgConditionIcons.kt").readText()

    /** The body of `fun getWeatherIcon(...)`, brace-matched. */
    private fun getWeatherIconBody(source: String): String {
        val start = source.indexOf("fun getWeatherIcon(")
        assertTrue("getWeatherIcon not found in HomeScreen.kt", start >= 0)
        val open = source.indexOf('{', start)
        var depth = 0
        var i = open
        while (i < source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) return source.substring(open, i + 1)
                }
            }
            i++
        }
        throw IllegalStateException("getWeatherIcon body never closes")
    }

    // --- The pure mirror: every condition, day and night --------------

    @Test
    fun testMirrorMapsEveryConditionDayAndNightToFgGlyphs() {
        val expected = mapOf(
            (WeatherCondition.ClearDay to true) to "FgSun",
            (WeatherCondition.ClearDay to false) to "FgMoon",
            (WeatherCondition.ClearNight to true) to "FgMoon",
            (WeatherCondition.ClearNight to false) to "FgMoon",
            (WeatherCondition.PartlyCloudyDay to true) to "FgPartlyDay",
            (WeatherCondition.PartlyCloudyDay to false) to "FgPartlyNight",
            (WeatherCondition.PartlyCloudyNight to true) to "FgPartlyDay",
            (WeatherCondition.PartlyCloudyNight to false) to "FgPartlyNight",
            (WeatherCondition.Cloudy to true) to "FgCloud",
            (WeatherCondition.Cloudy to false) to "FgCloud",
            (WeatherCondition.Fog to true) to "FgFog",
            (WeatherCondition.Fog to false) to "FgFog",
            (WeatherCondition.Haze to true) to "FgFog",
            (WeatherCondition.Haze to false) to "FgFog",
            (WeatherCondition.Drizzle to true) to "FgRain",
            (WeatherCondition.Drizzle to false) to "FgRain",
            (WeatherCondition.Rain to true) to "FgRain",
            (WeatherCondition.Rain to false) to "FgRain",
            (WeatherCondition.HeavyRain to true) to "FgRain",
            (WeatherCondition.HeavyRain to false) to "FgRain",
            (WeatherCondition.Thunderstorm to true) to "FgThunderstorm",
            (WeatherCondition.Thunderstorm to false) to "FgThunderstorm",
            (WeatherCondition.Snow to true) to "FgSnow",
            (WeatherCondition.Snow to false) to "FgSnow",
            (WeatherCondition.Sleet to true) to "FgSnow",
            (WeatherCondition.Sleet to false) to "FgSnow",
            (WeatherCondition.FreezingRain to true) to "FgSnow",
            (WeatherCondition.FreezingRain to false) to "FgSnow",
            (WeatherCondition.Windy to true) to "FgWind",
            (WeatherCondition.Windy to false) to "FgWind",
            (WeatherCondition.Unknown to true) to "FgSun",
            (WeatherCondition.Unknown to false) to "FgNightsStay"
        )
        assertEquals(WeatherCondition.entries.size * 2, expected.size)
        for ((key, name) in expected) {
            val (condition, isDaytime) = key
            assertEquals(
                "$condition day=$isDaytime",
                name,
                WeatherMappers.hourlyCellIconName(condition, isDaytime)
            )
        }
    }

    @Test
    fun testMirrorNamesAreAllFgNames() {
        // No Material name can leak through the mirror for any pair.
        for (condition in WeatherCondition.entries) {
            for (isDaytime in listOf(true, false)) {
                val name = WeatherMappers.hourlyCellIconName(condition, isDaytime)
                assertTrue("$condition day=$isDaytime -> $name", name.startsWith("Fg"))
            }
        }
    }

    // --- Source guard over getWeatherIcon ------------------------------

    @Test
    fun testNoMaterialWeatherIconReachableFromGetWeatherIcon() {
        // Discrimination: this fails on the 0.4.3 tree, where the body
        // returns WbSunny / DarkMode / Cloud / WaterDrop / Thunderstorm
        // / AcUnit / Air / NightsStay. The body must contain no
        // Icons.Default reference at all — the Frontglass vectors are
        // plain vals, not Material icons.
        val body = getWeatherIconBody(homeScreenSource())
        assertFalse("getWeatherIcon still reaches a Material icon", body.contains("Icons.Default"))
        // Scoped to Icons.Default.*: the bare words appear legitimately
        // as WeatherCondition names (Cloudy, Thunderstorm), so only a
        // Material reference counts.
        for (material in listOf("WbSunny", "DarkMode", "Cloud", "WaterDrop", "Thunderstorm", "AcUnit", "Air", "NightsStay")) {
            assertFalse("getWeatherIcon still names $material", body.contains("Icons.Default.$material"))
        }
    }

    @Test
    fun testEveryFgGlyphReachableFromGetWeatherIcon() {
        val body = getWeatherIconBody(homeScreenSource())
        for (glyph in listOf(
            "FgSunIcon",
            "FgMoonIcon",
            "FgPartlyDayIcon",
            "FgPartlyNightIcon",
            "FgCloudIcon",
            "FgFogIcon",
            "FgRainIcon",
            "FgThunderstormIcon",
            "FgSnowIcon",
            "FgWindIcon",
            "FgNightsStayIcon"
        )) {
            assertTrue("getWeatherIcon never returns $glyph", body.contains(glyph))
        }
    }

    @Test
    fun testFgVectorsDefinedWithFgNames() {
        // Each vector's builder name is the mirror's name: the source
        // of truth for the icon-name agreement.
        val source = ws4000IconsSource()
        for (name in listOf(
            "FgSun",
            "FgMoon",
            "FgPartlyDay",
            "FgPartlyNight",
            "FgCloud",
            "FgFog",
            "FgRain",
            "FgThunderstorm",
            "FgSnow",
            "FgWind",
            "FgNightsStay"
        )) {
            assertTrue("FgConditionIcons.kt never defines $name", source.contains("name = \"$name\""))
        }
    }
}
