package com.example.ui.home

import com.example.domain.model.WeatherCondition

/**
 * Icon-local shimmer for the Retro skin's condition glyphs (1.2.0),
 * ported from Aura: a slow 2.4 s cycle — 800 ms dim, 1600 ms
 * bright, 600 ms smoothstep fades — with rain streaks gliding
 * 1.5 dp as the glyph brightens. Pure function of elapsed time, so
 * each icon derives its own state and recomposes alone; the driver
 * sleeps through plateaus and wakes in 50 ms steps only during a
 * fade. Reduce Motion holds the glyph bright and still.
 */
object RetroIconShimmer {

    const val DIM_DURATION_MS: Long = 800L
    const val BRIGHT_DURATION_MS: Long = 1600L
    const val PERIOD_MS: Long = DIM_DURATION_MS + BRIGHT_DURATION_MS
    const val FADE_DURATION_MS: Long = 600L
    const val FADE_STEP_MS: Long = 50L
    const val DIM_ALPHA: Float = 0.55f
    const val BRIGHT_ALPHA: Float = 1.0f
    const val RAIN_OFFSET_DP: Float = 1.5f

    private fun smoothstep(t: Float): Float = t * t * (3f - 2f * t)

    private fun lerp(from: Float, to: Float, t: Float): Float =
        from + (to - from) * t

    fun alphaAt(elapsedMs: Long): Float {
        val phase = Math.floorMod(elapsedMs, PERIOD_MS)
        return when {
            phase < DIM_DURATION_MS - FADE_DURATION_MS -> DIM_ALPHA
            phase < DIM_DURATION_MS -> {
                val t = (phase - (DIM_DURATION_MS - FADE_DURATION_MS)).toFloat() /
                    FADE_DURATION_MS
                lerp(DIM_ALPHA, BRIGHT_ALPHA, smoothstep(t))
            }
            phase < PERIOD_MS - FADE_DURATION_MS -> BRIGHT_ALPHA
            else -> {
                val t = (phase - (PERIOD_MS - FADE_DURATION_MS)).toFloat() /
                    FADE_DURATION_MS
                lerp(BRIGHT_ALPHA, DIM_ALPHA, smoothstep(t))
            }
        }
    }

    fun rainOffsetDpAt(elapsedMs: Long): Float {
        val phase = Math.floorMod(elapsedMs, PERIOD_MS)
        return when {
            phase < DIM_DURATION_MS - FADE_DURATION_MS -> 0f
            phase < DIM_DURATION_MS -> {
                val t = (phase - (DIM_DURATION_MS - FADE_DURATION_MS)).toFloat() /
                    FADE_DURATION_MS
                lerp(0f, RAIN_OFFSET_DP, smoothstep(t))
            }
            phase < PERIOD_MS - FADE_DURATION_MS -> RAIN_OFFSET_DP
            else -> {
                val t = (phase - (PERIOD_MS - FADE_DURATION_MS)).toFloat() /
                    FADE_DURATION_MS
                lerp(RAIN_OFFSET_DP, 0f, smoothstep(t))
            }
        }
    }

    /** Milliseconds until the driver should wake again (1..1000). */
    fun millisUntilNextWake(elapsedMs: Long): Long {
        val phase = Math.floorMod(elapsedMs, PERIOD_MS)
        return when {
            phase < DIM_DURATION_MS - FADE_DURATION_MS ->
                DIM_DURATION_MS - FADE_DURATION_MS - phase
            phase < DIM_DURATION_MS ->
                minOf(FADE_STEP_MS, DIM_DURATION_MS - phase)
            phase < PERIOD_MS - FADE_DURATION_MS ->
                PERIOD_MS - FADE_DURATION_MS - phase
            else ->
                minOf(FADE_STEP_MS, PERIOD_MS - phase)
        }
    }

    fun isRainFamily(condition: WeatherCondition): Boolean =
        when (condition) {
            WeatherCondition.Drizzle,
            WeatherCondition.Rain,
            WeatherCondition.HeavyRain,
            WeatherCondition.Thunderstorm -> true
            else -> false
        }
}
