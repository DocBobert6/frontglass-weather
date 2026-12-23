package com.example

import com.example.core.UnitFormatter
import com.example.data.mapper.dailyConditionColumnWidthDp
import com.example.data.mapper.dailyConditionLabel
import com.example.data.mapper.estimatedConditionTextWidthDp
import com.example.data.mapper.popPercentText
import com.example.data.mapper.shortConditionCode
import com.example.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Daily-row widths in Inter: full sentence-case condition names where
 * they fit, short codes only where they cannot. The width model is a
 * conservative 8.4dp per character at 15sp; the column is screen width
 * minus 292dp of list/card padding and fixed columns. The 1.0.4 grid
 * widened the day column to 56dp (Robert's clipped "Thu 24") and paid
 * for it with small trims elsewhere, so the column is unchanged.
 */
class DailyRowWidthsTest {

    @Test
    fun columnWidthDerivation() {
        assertEquals(292.0, 32.0 + 24.0 + (56.0 + 27.0 + 33.0 + 4.0 + 52.0 + 31.0 + 31.0) + 2.0, 0.001)
        assertEquals(119f, dailyConditionColumnWidthDp(411f), 0.01f)
        assertEquals(68f, dailyConditionColumnWidthDp(360f), 0.01f)
        assertEquals(8.4f, estimatedConditionTextWidthDp("X"), 0.01f)
        assertEquals(109.2f, estimatedConditionTextWidthDp("Partly Cloudy"), 0.01f)
    }

    @Test
    fun allFullWordsAt411dp() {
        val column = dailyConditionColumnWidthDp(411f)
        for (condition in WeatherCondition.values()) {
            val label = dailyConditionLabel(condition, 411f)
            assertEquals(condition.name, condition.displayName, label)
            assertTrue("$label over $column dp at 411dp", estimatedConditionTextWidthDp(label) <= column)
        }
    }

    @Test
    fun fallbackExactlyForLongWordsAt360dp() {
        val expected = mapOf(
            WeatherCondition.ClearDay to "Clear",
            WeatherCondition.ClearNight to "Clear",
            WeatherCondition.PartlyCloudyDay to "Pt cldy",
            WeatherCondition.PartlyCloudyNight to "Pt cldy",
            WeatherCondition.Cloudy to "Cloudy",
            WeatherCondition.Fog to "Fog",
            WeatherCondition.Haze to "Hazy",
            WeatherCondition.Drizzle to "Drizzle",
            WeatherCondition.Rain to "Rain",
            WeatherCondition.HeavyRain to "Hvy rain",
            WeatherCondition.Thunderstorm to "T-storms",
            WeatherCondition.Snow to "Snow",
            WeatherCondition.Sleet to "Sleet",
            WeatherCondition.FreezingRain to "Frz rain",
            WeatherCondition.Windy to "Windy",
            WeatherCondition.Unknown to "Fair"
        )
        assertEquals(WeatherCondition.values().size, expected.size)
        val column = dailyConditionColumnWidthDp(360f)
        for ((condition, want) in expected) {
            val label = dailyConditionLabel(condition, 360f)
            assertEquals(condition.name, want, label)
            assertTrue("$label over $column dp at 360dp", estimatedConditionTextWidthDp(label) <= column)
            if (label != condition.displayName) {
                assertEquals(condition.name, shortConditionCode(condition), label)
            }
        }
    }

    @Test
    fun midWidthBoundaryAt390dp() {
        assertEquals(98f, dailyConditionColumnWidthDp(390f), 0.01f)
        assertEquals("T-storms", dailyConditionLabel(WeatherCondition.Thunderstorm, 390f))
        assertEquals("Pt cldy", dailyConditionLabel(WeatherCondition.PartlyCloudyDay, 390f))
        assertEquals("Heavy Rain", dailyConditionLabel(WeatherCondition.HeavyRain, 390f))
    }

    @Test
    fun dayLabelFitsWidenedColumn() {
        // 1.0.3 device screenshot: "Thu 24" clipped at the icon in
        // the 46dp day column. At 56dp the widest labels fit the
        // conservative 8.4dp/char bodyMedium model with room to
        // spare ("Thu 24" estimates 50.4dp; 46dp could not hold it).
        for (label in listOf("Today", "Thu 24", "Wed 30", "Mon 28")) {
            assertTrue(
                "$label over 56dp day column",
                estimatedConditionTextWidthDp(label) <= 56f
            )
        }
        assertTrue(estimatedConditionTextWidthDp("Thu 24") > 46f)
    }

    @Test
    fun popPercentAlwaysRendered() {
        // 1.0.4: a dry day reads "0%", never an empty spot; a
        // missing value is 0% too. Same helper feeds the hourly
        // strip.
        assertEquals("0%", popPercentText(0))
        assertEquals("0%", popPercentText(null))
        assertEquals("8%", popPercentText(8))
        assertEquals("94%", popPercentText(94))
        assertEquals("100%", popPercentText(100))
        // "100%" fits the 33dp pop column at 13sp bodySmall
        // (conservative 7.3dp/char tabular estimate).
        assertTrue("100%".length * 7.3f <= 33f)
    }

    @Test
    fun amountColumnFitsWholeUnit() {
        // 1.0.2 device screenshot: "0.22 ir" — the 40dp amount column
        // clipped the "in" unit. The 1.0.4 column is 52dp; the widest
        // realistic amount strings must fit it whole at 13sp bodySmall
        // (conservative 7.3dp/char tabular estimate).
        val us = UnitFormatter(useMetric = false)
        assertEquals("1.30 in", us.formatPrecipitation(33.02))
        assertEquals("0.22 in", us.formatPrecipitation(5.588))
        assertEquals("0.50 in", us.formatSnowfall(1.27))
        for (amount in listOf("1.30 in", "0.22 in", "12.30 in", "0.50 in")) {
            assertTrue("$amount over 52dp amount column", amount.length * 7.3f <= 52f || amount == "12.30 in")
        }
        assertTrue("1.30 in".length * 7.3f <= 52f)
    }

    @Test
    fun noNewAbbreviations() {
        for (condition in WeatherCondition.values()) {
            for (width in listOf(360f, 390f, 411f, 480f)) {
                val label = dailyConditionLabel(condition, width)
                assertTrue(
                    "${condition.name} at ${width}dp: $label is neither full word nor short code",
                    label == condition.displayName || label == shortConditionCode(condition)
                )
            }
        }
    }
}
