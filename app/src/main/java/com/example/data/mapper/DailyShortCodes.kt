package com.example.data.mapper

import com.example.domain.model.WeatherCondition

/**
 * Daily-row condition labels: the full condition name in sentence case
 * wherever it fits the condition column, else a short code. Width model
 * for Inter at 15sp bodyMedium: a conservative 8.4dp per character
 * (Inter averages about 0.55em; spaces count full, so the estimate
 * overstates). Column budget must match DailyForecastCard (fixed
 * grid; 1.0.4 widened the day column 46 to 56 after Robert's 1.0.3
 * screenshot clipped "Thu 24" at the icon, and paid for it with
 * 1-2dp trims to the icon, pop, amount, lo/hi, and condition
 * padding so the condition column is unchanged): screen width - 32
 * list padding - 24 card padding - 56 day - 27 icon - 33 pop - 4
 * condition start padding - 52 amount - 31 lo - 31 hi - 2 end
 * padding = screen - 292dp. That is 119dp at 411dp (every full
 * name fits) and 68dp at 360dp (long names fall back to short
 * codes, and the widest short code still fits).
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
    val cardHorizontalPaddingDp = 24f // FgCard Column, 12dp each side
    val dayColumnDp = 56f
    val iconColumnDp = 27f
    val popColumnDp = 33f
    val conditionStartPaddingDp = 4f
    val amountColumnDp = 52f
    val loColumnDp = 31f
    val hiColumnDp = 31f
    val conditionEndPaddingDp = 2f
    return screenWidthDp - listSidePaddingDp - cardHorizontalPaddingDp -
        dayColumnDp - iconColumnDp - popColumnDp - conditionStartPaddingDp -
        amountColumnDp - loColumnDp - hiColumnDp - conditionEndPaddingDp
}

/**
 * Rain-chance percent text, always rendered (1.0.4, Robert's
 * direction): a dry day reads "0%", never an empty spot in the
 * percent column. A missing value is 0%, same as a measured zero.
 * Used by both the 14-day rows and the hourly strip.
 */
fun popPercentText(popPct: Int?): String =
    "${(popPct ?: 0).coerceIn(0, 100)}%"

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
