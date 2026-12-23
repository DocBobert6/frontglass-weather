package com.example.ui.radar.engine

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * CRT filter parameters for the Retro skin's radar (1.2.0), ported
 * from Aura Weather's radar tuning: horizontal scanlines, a faint
 * vertical aperture grille, warm phosphor tint, vignette, animated
 * grain, edge fringing, plus the pixel pass (softness blur +
 * thresholded bloom) in [CrtFilterLayer]. Aura's numbers are kept
 * exactly — they are the device-tuned values, not a re-guess.
 *
 * The filter is the final stage over the radar: tiles are decoded,
 * smoothed, contoured, and recoloured by the 1.0.2 shader chain
 * first (Apple palette in every skin, Retro included), and the CRT
 * mask + softness sit on top of the finished map, below the chrome.
 * Chrome (segmented control, scrubber card, legend) stays crisp
 * above it, which is what keeps labels legible.
 *
 * Pure Kotlin, no Compose / Android imports, so every number here
 * is unit-testable. Spacings are dp, alphas 0..1 fractions.
 */
object CrtFilter {

    /** Default in Retro: on — the era look includes the tube. */
    const val DEFAULT_ENABLED = true

    const val SCANLINE_SPACING_DP = 3f
    const val SCANLINE_THICKNESS_DP = 1f
    const val SCANLINE_ALPHA = 0.10f

    const val GRILLE_SPACING_DP = 3f
    const val GRILLE_THICKNESS_DP = 1f
    const val GRILLE_ALPHA = 0.03f

    /** Warm phosphor glass, ARGB. */
    const val PHOSPHOR_TINT_ARGB = 0xFFFFF3D6L
    const val PHOSPHOR_TINT_ALPHA = 0.03f

    const val VIGNETTE_EDGE_ALPHA = 0.28f

    /** Vignette stays transparent inside this centre-to-corner fraction. */
    const val VIGNETTE_INNER_FRACTION = 0.55f

    /** One tuning of the chain; every stage's strength lives here. */
    data class CrtStrength(
        val scanlineAlpha: Float,
        val grilleAlpha: Float,
        val tintAlpha: Float,
        val vignetteEdgeAlpha: Float,
        val grainAlpha: Float,
        val fringeMaxDp: Float,
        val fringeAlpha: Float,
        val blurRadiusDp: Float,
        val glowAlpha: Float,
        val glowBlurRadiusDp: Float
    ) {
        fun isValid(): Boolean =
            scanlineAlpha in 0f..1f &&
                grilleAlpha in 0f..1f &&
                tintAlpha in 0f..1f &&
                vignetteEdgeAlpha in 0f..1f &&
                grainAlpha in 0f..1f &&
                fringeMaxDp >= 0f &&
                fringeAlpha in 0f..1f &&
                blurRadiusDp in 0f..MAX_BLUR_RADIUS_DP &&
                glowAlpha in 0f..1f &&
                glowBlurRadiusDp in 0f..MAX_GLOW_BLUR_RADIUS_DP
    }

    /** Softness blur is a whisper — never more than 4dp, or text dissolves. */
    const val MAX_BLUR_RADIUS_DP = 4f

    /** The bloom halo is wide and soft — never more than 16dp. */
    const val MAX_GLOW_BLUR_RADIUS_DP = 16f

    /**
     * Radar tuning, Aura's pinned numbers: scanlines 0.10, grille
     * 0.03, tint 0.03, vignette 0.28 edge, grain 0.02, fringe 1dp at
     * 0.05, softness blur 0.5dp, bloom 0.10 at a 6dp halo. The blur
     * and bloom stay light so small map labels remain legible.
     */
    val RADAR_STRENGTH = CrtStrength(
        scanlineAlpha = 0.10f,
        grilleAlpha = 0.03f,
        tintAlpha = 0.03f,
        vignetteEdgeAlpha = 0.28f,
        grainAlpha = 0.02f,
        fringeMaxDp = 1.0f,
        fringeAlpha = 0.05f,
        blurRadiusDp = 0.5f,
        glowAlpha = 0.10f,
        glowBlurRadiusDp = 6f
    )

    /**
     * Whether the CRT treatment draws at all: Retro skin only, the
     * Settings toggle on, and Reduce Transparency off (the mask is a
     * transparency effect; turning Reduce Transparency on removes it
     * without rewriting the stored toggle). Every other skin's radar
     * is exactly the 1.1.0 radar.
     */
    fun isActive(skin: String, settingEnabled: Boolean, reduceTransparency: Boolean): Boolean =
        skin == "retro" && settingEnabled && !reduceTransparency

    // ---- Pixel pass: softness + thresholded bloom (API 31+) ----

    /** android.graphics.RenderEffect arrived in API 31. */
    const val RENDER_EFFECT_MIN_API = 31

    fun softnessAvailable(apiLevel: Int): Boolean = apiLevel >= RENDER_EFFECT_MIN_API

    fun blurRadiusPx(density: Float, strength: CrtStrength = RADAR_STRENGTH): Float =
        strength.blurRadiusDp * density

    fun glowBlurRadiusPx(density: Float, strength: CrtStrength = RADAR_STRENGTH): Float =
        strength.glowBlurRadiusDp * density

    /** Bloom threshold luminance: at or below, no contribution. */
    const val GLOW_THRESHOLD = 0.35f

    /** Bloom gain before the strength's glow alpha scales it. */
    const val GLOW_GAIN = 2.0f

    /** Pure model of the bloom ColorMatrix for one pixel. */
    fun bloomContribution(luminance: Float, strength: CrtStrength = RADAR_STRENGTH): Float =
        ((luminance - GLOW_THRESHOLD).coerceAtLeast(0f) * GLOW_GAIN * strength.glowAlpha)
            .coerceIn(0f, 1f)

    fun glowMatrixScale(strength: CrtStrength): Float = GLOW_GAIN * strength.glowAlpha

    fun glowMatrixOffset(strength: CrtStrength): Float =
        -GLOW_THRESHOLD * GLOW_GAIN * strength.glowAlpha

    // ---- Mask geometry ----

    fun scanlineSpacingPx(density: Float): Float = SCANLINE_SPACING_DP * density

    fun grilleSpacingPx(density: Float): Float = GRILLE_SPACING_DP * density

    fun cornerDistancePx(widthPx: Float, heightPx: Float): Float =
        sqrt((widthPx / 2f) * (widthPx / 2f) + (heightPx / 2f) * (heightPx / 2f))

    /** Sinusoidal scanline alpha at [yPx]: peak at pitch boundaries. */
    fun scanlineAlphaAt(yPx: Float, density: Float, strength: CrtStrength = RADAR_STRENGTH): Float {
        val pitch = scanlineSpacingPx(density)
        if (pitch <= 0f) return 0f
        val phase = ((yPx / pitch) % 1f + 1f) % 1f
        return strength.scanlineAlpha * (0.5f + 0.5f * cos(2f * PI.toFloat() * phase))
    }

    fun waveStops(peakAlpha: Float): List<Pair<Float, Float>> = listOf(
        0f to peakAlpha,
        0.25f to peakAlpha * 0.5f,
        0.5f to 0f,
        0.75f to peakAlpha * 0.5f,
        1f to peakAlpha
    )

    fun scanlineGradientStops(strength: CrtStrength = RADAR_STRENGTH): List<Pair<Float, Float>> =
        waveStops(strength.scanlineAlpha)

    fun grilleGradientStops(strength: CrtStrength = RADAR_STRENGTH): List<Pair<Float, Float>> =
        waveStops(strength.grilleAlpha)

    /** Grain advances one frame every 250 ms — slow drift. */
    const val GRAIN_FRAME_MS = 250L

    const val GRAIN_FRAMES_PER_CYCLE = 16

    const val GRAIN_CELL_DP = 12f

    fun grainCellSizePx(density: Float): Float = GRAIN_CELL_DP * density

    /** Deterministic analog-noise value for one grain cell + frame. */
    fun grainValue(cellX: Int, cellY: Int, frame: Int): Float {
        var h = cellX * 374761393 + cellY * 668265263 + frame * 144665
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return ((h and 0x7fffffff) % 1000) / 1000f
    }

    /** Edge fringing offset in px, quadratic toward the corner. */
    fun fringeOffsetPx(distanceFraction: Float, density: Float, strength: CrtStrength = RADAR_STRENGTH): Float {
        val f = distanceFraction.coerceIn(0f, 1f)
        return strength.fringeMaxDp * density * f * f
    }

    fun vignetteAlphaAt(distanceFraction: Float, strength: CrtStrength): Float {
        if (distanceFraction <= VIGNETTE_INNER_FRACTION) return 0f
        val t = (distanceFraction - VIGNETTE_INNER_FRACTION) / (1f - VIGNETTE_INNER_FRACTION)
        return strength.vignetteEdgeAlpha * t.coerceIn(0f, 1f)
    }

    fun vignetteStops(strength: CrtStrength): List<Pair<Float, Float>> {
        val mid = (VIGNETTE_INNER_FRACTION + 1f) / 2f
        return listOf(
            0f to 0f,
            VIGNETTE_INNER_FRACTION to 0f,
            mid to vignetteAlphaAt(mid, strength),
            1f to strength.vignetteEdgeAlpha
        )
    }

    fun isValid(): Boolean =
        SCANLINE_SPACING_DP > SCANLINE_THICKNESS_DP &&
            GRILLE_SPACING_DP > GRILLE_THICKNESS_DP &&
            RADAR_STRENGTH.isValid() &&
            RADAR_STRENGTH.scanlineAlpha == SCANLINE_ALPHA &&
            RADAR_STRENGTH.grilleAlpha == GRILLE_ALPHA &&
            RADAR_STRENGTH.tintAlpha == PHOSPHOR_TINT_ALPHA &&
            RADAR_STRENGTH.vignetteEdgeAlpha == VIGNETTE_EDGE_ALPHA
}
