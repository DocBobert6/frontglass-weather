package com.example

import com.example.data.mapper.dailyConditionColumnWidthDp
import com.example.data.mapper.estimatedConditionTextWidthDp
import com.example.data.mapper.shortConditionCode
import com.example.domain.model.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyShortCodesTest {

    @Test
    fun allConditionsHaveSentenceCaseCodes() {
        for (condition in WeatherCondition.values()) {
            val code = shortConditionCode(condition)
            assertTrue(condition.name, code.isNotBlank())
            assertEquals(condition.name, code.first().uppercase(), code.first().toString())
        }
    }

    @Test
    fun truncatedCasesAreFixed() {
        assertEquals("Pt cldy", shortConditionCode(WeatherCondition.PartlyCloudyDay))
        assertEquals("Pt cldy", shortConditionCode(WeatherCondition.PartlyCloudyNight))
        assertEquals("Drizzle", shortConditionCode(WeatherCondition.Drizzle))
    }

    @Test
    fun widestConditionsHaveShortCodes() {
        assertEquals("T-storms", shortConditionCode(WeatherCondition.Thunderstorm))
        assertEquals("Hvy rain", shortConditionCode(WeatherCondition.HeavyRain))
        assertEquals("Frz rain", shortConditionCode(WeatherCondition.FreezingRain))
    }

    @Test
    fun remainingConditions() {
        assertEquals("Clear", shortConditionCode(WeatherCondition.ClearDay))
        assertEquals("Clear", shortConditionCode(WeatherCondition.ClearNight))
        assertEquals("Cloudy", shortConditionCode(WeatherCondition.Cloudy))
        assertEquals("Fog", shortConditionCode(WeatherCondition.Fog))
        assertEquals("Hazy", shortConditionCode(WeatherCondition.Haze))
        assertEquals("Rain", shortConditionCode(WeatherCondition.Rain))
        assertEquals("Snow", shortConditionCode(WeatherCondition.Snow))
        assertEquals("Sleet", shortConditionCode(WeatherCondition.Sleet))
        assertEquals("Windy", shortConditionCode(WeatherCondition.Windy))
        assertEquals("Fair", shortConditionCode(WeatherCondition.Unknown))
    }

    @Test
    fun widestCodeFitsTheDailyColumn() {
        val widest = WeatherCondition.values().maxOf { shortConditionCode(it).length }
        assertEquals(8, widest)
        assertTrue(estimatedConditionTextWidthDp("T-storms") <= dailyConditionColumnWidthDp(360f))
        assertTrue(estimatedConditionTextWidthDp("Partly Cloudy") > dailyConditionColumnWidthDp(360f))
        assertTrue(estimatedConditionTextWidthDp("Partly Cloudy") <= dailyConditionColumnWidthDp(411f))
    }
}
