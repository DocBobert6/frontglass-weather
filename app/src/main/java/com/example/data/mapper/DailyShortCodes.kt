package com.example.data.mapper

import com.example.domain.model.WeatherCondition

/**
 * Daily-row condition labels: the full condition name in sentence case
 * wherever it fits the condition column, else a short code. Width model
 * for Inter at 15sp bodyMedium: a conservative 8.4dp per character
 * (Inter averages about 0.55em; spaces count full, so the estimate
 * overstates). Column budget must match DailyForecastCard (1.0.1
 * fixed columns): screen width - 32 list padding - 32 card padding -
 * 52 day - 26 icon - 32 pop - 40 amount - 32 lo - 32 hi - 4 end
 * padding = screen - 282dp. That is 129dp at 411dp (every full name
 * fits) and 78dp at 360dp (long names fall back to short codes, and
 * the widest code at 67.2dp still fits).
 * Pure Kotlin.
 */

/** Inter advance estimate at 15sp bodyMedium, per char, in dp. */
fun conditionTextAdvanceDpPerChar(): Float = 8.4f

/** Estimated rendered width of [text] in Inter at 15sp, in dp. */
fun estimatedConditionTextWidthDp(text: String): Float =
    text.length * conditionTextAdvanceDpPerChar()

/** Width of the daily-row condition column for a screen [screenWidthDp] wide, in dp. */
fun dailyConditionColumnWidthDp(screenWidthDp: Float): Float {
    val listSidePaddingDp = 32f // LazyColumn contentPadding, 16dp each side
    val cardHorizontalPaddingDp = 32f // FgCard Column, 16dp each side
    val dayColumnDp = 52f
    val iconColumnDp = 26f
    val popColumnDp = 32f
    val amountColumnDp = 40f
    val loColumnDp = 32f
    val hiColumnDp = 32f
    val conditionEndPaddingDp = 4f
    return screenWidthDp - listSidePaddingDp - cardHorizontalPaddingDp -
        dayColumnDp - iconColumnDp - popColumnDp - amountColumnDp -
        loColumnDp - hiColumnDp - conditionEndPaddingDp
}

/** Full display name when it fits the column, else the short code. */
fun dailyConditionLabel(condition: WeatherCondition, screenWidthDp: Float): String {
    val full = condition.displayName
    return if (estimatedConditionTextWidthDp(full) <= dailyConditionColumnWidthDp(screenWidthDp)) {
        full
    } else {
        shortConditionCode(condition)
    }
}

fun shortConditionCode(condition: WeatherCondition): String = when (condition) {
    WeatherCondition.ClearDay, WeatherCondition.ClearNight -> "Clear"
    WeatherCondition.PartlyCloudyDay, WeatherCondition.PartlyCloudyNight -> "Pt cldy"
    WeatherCondition.Cloudy -> "Cloudy"
    WeatherCondition.Fog -> "Fog"
    WeatherCondition.Haze -> "Hazy"
    WeatherCondition.Drizzle -> "Drizzle"
    WeatherCondition.Rain -> "Rain"
    WeatherCondition.HeavyRain -> "Hvy rain"
    WeatherCondition.Thunderstorm -> "T-storms"
    WeatherCondition.Snow -> "Snow"
    WeatherCondition.Sleet -> "Sleet"
    WeatherCondition.FreezingRain -> "Frz rain"
    WeatherCondition.Windy -> "Windy"
    WeatherCondition.Unknown -> "Fair"
}
