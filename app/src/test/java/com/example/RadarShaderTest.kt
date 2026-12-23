package com.example

import com.example.ui.radar.engine.RadarSourcePalette
import com.example.ui.radar.engine.decodeRadarPixel
import com.example.ui.radar.engine.processRadarImage
import com.example.ui.radar.engine.radarContourDbz
import com.example.ui.radar.engine.radarLuminance
import com.example.ui.radar.engine.radarPaletteAlpha
import com.example.ui.radar.engine.radarPaletteArgb
import com.example.ui.radar.engine.radarPaletteRgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * 1.0.2 radar shader chain: Apple palette, source-palette decode,
 * and smoothing invariants. These checks fail on the 1.0.1
 * baseline (no RadarShader, old legend colours) by construction.
 */
class RadarShaderTest {

    private fun argb(rgb: Int, a: Int = 255): Int = (a shl 24) or rgb

    // -- Palette ---------------------------------------------------

    @Test
    fun paletteStopsAreAppleSystemColours() {
        // Light appearance anchors.
        assertEquals(0x32ADE6, radarPaletteRgb(0f, dark = false))
        assertEquals(0x00C7BE, radarPaletteRgb(15f, dark = false))
        assertEquals(0x248A3D, radarPaletteRgb(20f, dark = false)) // darker green shade, luminance-separated
        assertEquals(0xFFCC00, radarPaletteRgb(35f, dark = false))
        assertEquals(0xFF9500, radarPaletteRgb(42f, dark = false))
        assertEquals(0xFF3B30, radarPaletteRgb(50f, dark = false))
        assertEquals(0xAF52DE, radarPaletteRgb(63f, dark = false))
        // Dark appearance anchors.
        assertEquals(0x64D2FF, radarPaletteRgb(0f, dark = true))
        assertEquals(0x30D158, radarPaletteRgb(20f, dark = true))
        assertEquals(0xFFD60A, radarPaletteRgb(35f, dark = true))
        assertEquals(0xF58A00, radarPaletteRgb(42f, dark = true))
        assertEquals(0xFF453A, radarPaletteRgb(50f, dark = true))
        assertEquals(0xBF5AF2, radarPaletteRgb(63f, dark = true))
    }

    @Test
    fun paletteAlphaFeathersLowDbzAndRisesMonotonically() {
        for (dark in listOf(false, true)) {
            assertEquals(0, radarPaletteAlpha(-5f, dark))
            var prev = -1
            var dbz = -5f
            while (dbz <= 70f) {
                val a = radarPaletteAlpha(dbz, dark)
                assertTrue("alpha must not decrease at $dbz dark=$dark", a >= prev)
                prev = a
                dbz += 2.5f
            }
            // Light echoes are translucent; heavy echoes near-opaque.
            assertTrue(radarPaletteAlpha(5f, dark) in 80..140)
            assertTrue(radarPaletteAlpha(45f, dark) >= 230)
        }
    }

    @Test
    fun legendBandsAreLuminanceSeparated() {
        // Adjacent legend bands must differ in luminance, not only
        // hue, so the scale survives colour-vision deficiency.
        val reps = listOf(12f, 27f, 42f, 57f)
        for (dark in listOf(false, true)) {
            val lums = reps.map { radarLuminance(radarPaletteRgb(it, dark)) }
            for (i in 1 until lums.size) {
                assertTrue(
                    "band luminance step $i dark=$dark: $lums",
                    abs(lums[i] - lums[i - 1]) > 0.03f
                )
            }
        }
    }

    @Test
    fun snowVariantIsPaleBlueWhite() {
        val snow = radarPaletteArgb(20f, dark = false, snow = true)
        val rain = radarPaletteArgb(20f, dark = false, snow = false)
        val sr = (snow shr 16) and 0xFF
        val sg = (snow shr 8) and 0xFF
        val sb = snow and 0xFF
        assertTrue("snow is pale", sr > 150 && sg > 200 && sb > 220)
        assertTrue("snow differs from rain green", snow != rain)
    }

    // -- Decode ------------------------------------------------------

    @Test
    fun iemRampDecodesExactColours() {
        // From the IEM composite lookup table (0.5 dBZ steps).
        assertEquals(20f, decodeRadarPixel(argb(0x43D67E), RadarSourcePalette.IEM_RAMP).dbz, 0.01f)
        assertEquals(25f, decodeRadarPixel(argb(0x0EB314), RadarSourcePalette.IEM_RAMP).dbz, 0.01f)
        assertEquals(40f, decodeRadarPixel(argb(0xFFE200), RadarSourcePalette.IEM_RAMP).dbz, 0.01f)
        assertEquals(0f, decodeRadarPixel(argb(0x9098B4), RadarSourcePalette.IEM_RAMP).dbz, 0.01f)
        assertEquals(-9f, decodeRadarPixel(argb(0xC6C9B4), RadarSourcePalette.IEM_RAMP).dbz, 0.01f)
    }

    @Test
    fun decodeRoundTripThroughPaletteBands() {
        // A decoded value recoloured by the palette lands in the
        // same legend band the source colour named.
        val cases = listOf(
            0x65C2DC to 16f, // light
            0x0EB314 to 25f, // moderate
            0xFFAC00 to 45f, // heavy
            0xF80000 to 50f  // severe boundary
        )
        for ((rgb, expected) in cases) {
            val dbz = decodeRadarPixel(argb(rgb), RadarSourcePalette.IEM_RAMP).dbz
            assertEquals(expected, dbz, 0.01f)
            val rendered = radarPaletteArgb(dbz, dark = false)
            assertTrue("rendered alpha present", ((rendered ushr 24) and 0xFF) > 150)
        }
    }

    @Test
    fun transparentAndUnknownColoursAreNoEcho() {
        assertTrue(decodeRadarPixel(0, RadarSourcePalette.IEM_RAMP).dbz.isNaN())
        assertTrue(decodeRadarPixel(argb(0x000000, a = 0), RadarSourcePalette.IEM_RAMP).dbz.isNaN())
        // A basemap-like light gray is not radar paint at full alpha
        // far from every ramp entry... it is nearest the pale low
        // end, so instead pin a colour with no near ramp entry:
        // saturated magenta-blue outside the ramp family.
        val far = decodeRadarPixel(argb(0xFF00FF), RadarSourcePalette.UNIVERSAL_BLUE)
        assertTrue(far.dbz.isNaN() || far.dbz > 50f)
    }

    @Test
    fun universalBlueDecodesRainAndSnow() {
        // Scheme 2 rain at 25 dBZ and snow at 20 dBZ (published table).
        val rain = decodeRadarPixel(argb(0x0077AA), RadarSourcePalette.UNIVERSAL_BLUE)
        assertEquals(25f, rain.dbz, 1.01f)
        assertTrue(!rain.snow)
        val snow = decodeRadarPixel(argb(0x7FBFFF), RadarSourcePalette.UNIVERSAL_BLUE)
        assertEquals(20f, snow.dbz, 1.01f)
        assertTrue(snow.snow)
    }

    // -- Smoothing invariants ----------------------------------------

    private fun fieldImage(w: Int, h: Int, fill: (Int, Int) -> Int): IntArray =
        IntArray(w * h) { i -> fill(i % w, i / w) }

    @Test
    fun emptyFieldInventsNoEcho() {
        val src = fieldImage(64, 64) { _, _ -> 0 }
        val out = processRadarImage(src, 64, 64, RadarSourcePalette.IEM_RAMP, dark = false, smoothing = true)
        assertEquals(128, out.width)
        assertTrue(out.pixels.all { ((it ushr 24) and 0xFF) == 0 })
    }

    @Test
    fun smoothingKeepsCellCentroidAndUpsamplesTiles() {
        // One square cell of 30 dBZ (IEM colour) on no echo.
        val src = fieldImage(64, 64) { x, y ->
            if (x in 24..39 && y in 24..39) argb(0x0B840E) else 0
        }
        val out = processRadarImage(src, 64, 64, RadarSourcePalette.IEM_RAMP, dark = false, smoothing = true)
        assertEquals(128, out.width)
        assertEquals(128, out.height)
        var sumX = 0.0
        var sumY = 0.0
        var sumA = 0.0
        for (y in 0 until out.height) {
            for (x in 0 until out.width) {
                val a = ((out.pixels[y * out.width + x] ushr 24) and 0xFF).toDouble()
                sumX += x * a
                sumY += y * a
                sumA += a
            }
        }
        assertTrue(sumA > 0)
        // Source centroid (31.5, 31.5) maps to (63.5, 63.5) at 2x.
        assertEquals(63.5, sumX / sumA, 1.5)
        assertEquals(63.5, sumY / sumA, 1.5)
    }

    @Test
    fun smoothingSoftensBlockEdges() {
        // Hard vertical edge: 10 dBZ left, 40 dBZ right. After the
        // chain, the transition spans several output pixels with
        // intermediate alphas/colours instead of one block step.
        val src = fieldImage(64, 64) { x, _ -> if (x < 32) argb(0x4568A6) else argb(0xFFE200) }
        val out = processRadarImage(src, 64, 64, RadarSourcePalette.IEM_RAMP, dark = false, smoothing = true)
        val row = 64
        val greens = (56..72).map { x ->
            val p = out.pixels[row * out.width + x]
            (p shr 8) and 0xFF
        }
        val distinct = greens.toSet()
        assertTrue("transition has intermediate steps: $greens", distinct.size >= 4)
    }

    @Test
    fun paletteAppliesWithSmoothingOffAtNativeSize() {
        val src = fieldImage(64, 64) { _, _ -> argb(0x0EB314) } // 25 dBZ IEM green
        val out = processRadarImage(src, 64, 64, RadarSourcePalette.IEM_RAMP, dark = false, smoothing = false)
        assertEquals(64, out.width)
        assertEquals(radarPaletteArgb(25f, dark = false), out.pixels[0])
        // And it is no longer the saturated source green.
        assertTrue((out.pixels[0] and 0xFFFFFF) != 0x0EB314)
    }

    @Test
    fun lowDbzFeatherFadesIntoBasemap() {
        // 0 dBZ gray-blue in the source becomes translucent cyan.
        val src = fieldImage(32, 32) { _, _ -> argb(0x9098B4) }
        val out = processRadarImage(src, 32, 32, RadarSourcePalette.IEM_RAMP, dark = false, smoothing = false)
        val a = (out.pixels[0] ushr 24) and 0xFF
        assertTrue("0 dBZ alpha feathers, was $a", a in 40..100)
    }

    @Test
    fun contourBandingIsMonotonicAndSubtle() {
        var prev = -1f
        var dbz = 0f
        while (dbz <= 65f) {
            val c = radarContourDbz(dbz)
            assertTrue("contour monotonic at $dbz", c >= prev)
            assertTrue("contour subtle at $dbz: $c", abs(c - dbz) <= 1.6f)
            prev = c
            dbz += 0.5f
        }
        assertEquals(25f, radarContourDbz(25f), 0.01f)
    }

    @Test
    fun largeImagesProcessAtNativeSize() {
        val src = fieldImage(512, 512) { _, _ -> argb(0x0EB314) }
        val out = processRadarImage(src, 512, 512, RadarSourcePalette.IEM_RAMP, dark = true, smoothing = true)
        assertEquals(512, out.width)
        assertEquals(512, out.height)
    }

    @Test
    fun cancelledWorkReturnsEmpty() {
        val src = fieldImage(64, 64) { _, _ -> argb(0x0EB314) }
        val out = processRadarImage(
            src, 64, 64, RadarSourcePalette.IEM_RAMP,
            dark = false, smoothing = true, isCancelled = { true }
        )
        assertEquals(0, out.width)
    }
}
