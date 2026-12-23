package com.example.ui.radar.engine

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Radar shader chain (1.0.2) — pure Kotlin, no Android imports.
 *
 * The radar sources serve pre-coloured PNGs, but their palettes are
 * published and invertible, so the chain recovers a dBZ field per
 * pixel and re-renders it instead of stretching coloured blocks:
 *
 * 1. Decode: IEM NEXRAD and HRRR tiles use the IEM composite ramp
 *    (index 1 = -32 dBZ, 0.5 dBZ steps, IEM raster lookup table,
 *    verified against live tiles 2026-12-23). MRMS exportImage uses
 *    the same colour family resampled by the server, so it decodes
 *    by nearest ramp colour. LibreWXR scheme 2 is RainViewer
 *    Universal Blue (rain and snow tables, 1 dBZ steps); snow
 *    pixels keep a snow flag.
 * 2. Smooth (toggle on): Catmull-Rom bicubic 2x upsampling of the
 *    dBZ field (clamped to the local neighbourhood, so no new
 *    extremes are invented), then a 3x3 edge-preserving bilateral
 *    pass, then a gentle unsharp step. Cells are not moved: every
 *    stage is symmetric and the tests pin the centroid.
 * 3. Contour: the field is softly banded every 5 dBZ (flat band
 *    centres, smoothstep transitions), which reads sharper than a
 *    plain blur without hiding the underlying values.
 * 4. Colour: the Frontglass Apple palette (iOS system colours,
 *    same hue families as the source ramps) with a low-dBZ alpha
 *    feather, so the lightest echoes fade into the basemap instead
 *    of ending in a hard gray-blue edge. Palette applies whether
 *    smoothing is on or off; the toggle controls stages 2-3 only.
 *
 * Honest ceiling: this reconstructs a smooth field from the
 * colours the source already published. It cannot add real detail
 * the source grid does not contain, and per-tile processing can
 * leave a faint seam where neighbouring tiles disagree at an edge.
 */

/** Which published source palette a radar image was coloured with. */
enum class RadarSourcePalette { IEM_RAMP, UNIVERSAL_BLUE }

/** Palette revision, part of every processed-tile cache key. */
const val RADAR_PALETTE_VERSION: Int = 1

/** dBZ value used for no-echo pixels inside the smoothing field. */
const val RADAR_NO_ECHO_DBZ: Float = -8f

// ---------------------------------------------------------------------------
// Apple palette: iOS system colours, light and dark variants.
// Stops are (dBZ, RGB). Alpha has its own stops so the low end
// feathers into either basemap.
// ---------------------------------------------------------------------------

private val LIGHT_STOPS: Array<Pair<Float, Int>> = arrayOf(
    0f to 0x32ADE6,   // systemCyan
    15f to 0x00C7BE,  // systemMint
    // systemGreen's darker shade: the bright #34C759 shares its
    // luminance with the cyan and orange bands, so moderate rain
    // would read by hue alone.
    20f to 0x248A3D,
    28f to 0x248A3D,
    35f to 0xFFCC00,  // systemYellow
    42f to 0xFF9500,  // systemOrange
    50f to 0xFF3B30,  // systemRed
    56f to 0xFF2D55,  // systemPink
    63f to 0xAF52DE,  // systemPurple
    72f to 0x5856D6   // systemIndigo
)

private val DARK_STOPS: Array<Pair<Float, Int>> = arrayOf(
    0f to 0x64D2FF,
    15f to 0x63E6E2,
    20f to 0x30D158,
    28f to 0x30D158,
    35f to 0xFFD60A,
    42f to 0xF58A00,  // between systemOrange light/dark: luminance step from green
    50f to 0xFF453A,
    56f to 0xFF375F,
    63f to 0xBF5AF2,
    72f to 0x5E5CE6
)

private val LIGHT_ALPHA_STOPS: Array<Pair<Float, Float>> = arrayOf(
    -5f to 0f, 0f to 64f, 5f to 110f, 10f to 150f, 15f to 185f,
    20f to 210f, 30f to 225f, 45f to 235f, 65f to 240f
)

private val DARK_ALPHA_STOPS: Array<Pair<Float, Float>> = arrayOf(
    -5f to 0f, 0f to 80f, 5f to 125f, 10f to 165f, 15f to 200f,
    20f to 220f, 30f to 232f, 45f to 240f, 65f to 245f
)

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/** Palette RGB (0xRRGGBB) at [dbz] for the given appearance. */
fun radarPaletteRgb(dbz: Float, dark: Boolean): Int {
    val stops = if (dark) DARK_STOPS else LIGHT_STOPS
    if (dbz <= stops.first().first) return stops.first().second
    if (dbz >= stops.last().first) return stops.last().second
    for (i in 1 until stops.size) {
        val (x1, c1) = stops[i]
        if (dbz <= x1) {
            val (x0, c0) = stops[i - 1]
            val t = (dbz - x0) / (x1 - x0)
            val r = lerp(((c0 shr 16) and 0xFF).toFloat(), ((c1 shr 16) and 0xFF).toFloat(), t)
            val g = lerp(((c0 shr 8) and 0xFF).toFloat(), ((c1 shr 8) and 0xFF).toFloat(), t)
            val b = lerp((c0 and 0xFF).toFloat(), (c1 and 0xFF).toFloat(), t)
            return (r.roundToInt() shl 16) or (g.roundToInt() shl 8) or b.roundToInt()
        }
    }
    return stops.last().second
}

/** Palette alpha (0-255) at [dbz]: the low-dBZ feather. */
fun radarPaletteAlpha(dbz: Float, dark: Boolean): Int {
    val stops = if (dark) DARK_ALPHA_STOPS else LIGHT_ALPHA_STOPS
    if (dbz <= stops.first().first) return stops.first().second.roundToInt()
    if (dbz >= stops.last().first) return stops.last().second.roundToInt()
    for (i in 1 until stops.size) {
        val (x1, a1) = stops[i]
        if (dbz <= x1) {
            val (x0, a0) = stops[i - 1]
            return lerp(a0, a1, (dbz - x0) / (x1 - x0)).roundToInt()
        }
    }
    return stops.last().second.roundToInt()
}

/**
 * Full palette ARGB at [dbz]. Snow echoes (LibreWXR snow flag) are
 * pulled toward pale blue-white so frozen precipitation stays
 * distinct from rain at the same reflectivity. Heavy cores get a
 * subtle inner highlight (up to 12 percent toward white above
 * 50 dBZ) so the strongest cells read as cores, not flat fills.
 */
fun radarPaletteArgb(dbz: Float, dark: Boolean, snow: Boolean = false): Int {
    var rgb = radarPaletteRgb(dbz, dark)
    if (snow) {
        val target = if (dark) 0xBFE6FF else 0xCDEBFF
        rgb = mixRgb(rgb, target, 0.85f)
    } else if (dbz > 50f) {
        rgb = mixRgb(rgb, 0xFFFFFF, 0.12f * smoothstep(50f, 65f, dbz))
    }
    val a = radarPaletteAlpha(dbz, dark)
    return (a shl 24) or rgb
}

private fun mixRgb(c0: Int, c1: Int, t: Float): Int {
    val r = lerp(((c0 shr 16) and 0xFF).toFloat(), ((c1 shr 16) and 0xFF).toFloat(), t)
    val g = lerp(((c0 shr 8) and 0xFF).toFloat(), ((c1 shr 8) and 0xFF).toFloat(), t)
    val b = lerp((c0 and 0xFF).toFloat(), (c1 and 0xFF).toFloat(), t)
    return (r.roundToInt() shl 16) or (g.roundToInt() shl 8) or b.roundToInt()
}

/** Relative luminance (0-1) of an RGB colour, for legend checks. */
fun radarLuminance(rgb: Int): Float {
    fun lin(v: Int): Float {
        val s = v / 255f
        return if (s <= 0.03928f) s / 12.92f else Math.pow(((s + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    }
    return 0.2126f * lin((rgb shr 16) and 0xFF) +
        0.7152f * lin((rgb shr 8) and 0xFF) +
        0.0722f * lin(rgb and 0xFF)
}

// ---------------------------------------------------------------------------
// Source palette decode: published ramp colour -> dBZ.
// Input pixels are premultiplied ARGB (Android Bitmap.getPixels);
// low-alpha colours are un-premultiplied before matching.
// ---------------------------------------------------------------------------


// Exact-colour maps built once from the tables below.
private val IEM_EXACT: Map<Int, Float> by lazy {
    val m = HashMap<Int, Float>(IEM_RAMP_HEX.size * 2)
    for (i in IEM_RAMP_HEX.indices) {
        // Index 0 of the table is -32 dBZ; steps are 0.5 dBZ.
        m[IEM_RAMP_HEX[i].toInt(16)] = -32f + i * 0.5f
    }
    m
}

private val IEM_RGB: IntArray by lazy {
    IntArray(IEM_RAMP_HEX.size) { IEM_RAMP_HEX[it].toInt(16) }
}

private fun parseRgbaHex(hex: String): IntArray {
    // RRGGBBAA table entries; returns rgb and alpha.
    val v = hex.toLong(16)
    return intArrayOf((v shr 8).toInt(), (v and 0xFF).toInt())
}

private val UB_RAIN_RGB: IntArray by lazy {
    IntArray(UNIVERSAL_BLUE_RAIN_HEX.size) { parseRgbaHex(UNIVERSAL_BLUE_RAIN_HEX[it])[0] }
}
private val UB_RAIN_ALPHA: IntArray by lazy {
    IntArray(UNIVERSAL_BLUE_RAIN_HEX.size) { parseRgbaHex(UNIVERSAL_BLUE_RAIN_HEX[it])[1] }
}
private val UB_SNOW_RGB: IntArray by lazy {
    IntArray(UNIVERSAL_BLUE_SNOW_HEX.size) { parseRgbaHex(UNIVERSAL_BLUE_SNOW_HEX[it])[0] }
}
private val UB_SNOW_ALPHA: IntArray by lazy {
    IntArray(UNIVERSAL_BLUE_SNOW_HEX.size) { parseRgbaHex(UNIVERSAL_BLUE_SNOW_HEX[it])[1] }
}

/** One decoded pixel: dBZ (NaN = no echo) plus the snow flag. */
class RadarDecoded(val dbz: Float, val snow: Boolean)

private fun dist2(rgb: Int, r: Int, g: Int, b: Int): Int {
    val dr = ((rgb shr 16) and 0xFF) - r
    val dg = ((rgb shr 8) and 0xFF) - g
    val db = (rgb and 0xFF) - b
    return dr * dr + dg * dg + db * db
}

/**
 * Decode one premultiplied ARGB pixel from [palette] to dBZ.
 * Transparent and far-from-ramp pixels are no echo (NaN) — the
 * chain never invents an echo from a colour it does not know.
 */
fun decodeRadarPixel(argb: Int, palette: RadarSourcePalette): RadarDecoded {
    val a = (argb ushr 24) and 0xFF
    if (a < 16) return RadarDecoded(Float.NaN, false)
    var r = (argb shr 16) and 0xFF
    var g = (argb shr 8) and 0xFF
    var b = argb and 0xFF
    if (a < 255) {
        // Undo premultiplication (Android bitmaps store premultiplied).
        r = min(255, r * 255 / a)
        g = min(255, g * 255 / a)
        b = min(255, b * 255 / a)
    }
    val rgb = (r shl 16) or (g shl 8) or b
    return when (palette) {
        RadarSourcePalette.IEM_RAMP -> {
            IEM_EXACT[rgb]?.let { return RadarDecoded(it, false) }
            var best = -1
            var bestD = Int.MAX_VALUE
            for (i in IEM_RGB.indices) {
                val d = dist2(IEM_RGB[i], r, g, b)
                if (d < bestD) { bestD = d; best = i }
            }
            // Server-resampled colours sit between ramp entries;
            // anything farther than this is not radar paint.
            if (best < 0 || bestD > 90 * 90) RadarDecoded(Float.NaN, false)
            else RadarDecoded(-32f + best * 0.5f, false)
        }
        RadarSourcePalette.UNIVERSAL_BLUE -> {
            var bestRain = -1
            var bestRainD = Int.MAX_VALUE
            for (i in UB_RAIN_RGB.indices) {
                if (UB_RAIN_ALPHA[i] == 0) continue
                val d = dist2(UB_RAIN_RGB[i], r, g, b)
                if (d < bestRainD) { bestRainD = d; bestRain = i }
            }
            var bestSnow = -1
            var bestSnowD = Int.MAX_VALUE
            for (i in UB_SNOW_RGB.indices) {
                if (UB_SNOW_ALPHA[i] == 0) continue
                val d = dist2(UB_SNOW_RGB[i], r, g, b)
                if (d < bestSnowD) { bestSnowD = d; bestSnow = i }
            }
            val snowWins = bestSnow >= 0 && bestSnowD < bestRainD * 0.7f
            val best = if (snowWins) bestSnow else bestRain
            val bestD = if (snowWins) bestSnowD else bestRainD
            if (best < 0 || bestD > 90 * 90) RadarDecoded(Float.NaN, false)
            else RadarDecoded(-32f + best.toFloat(), snowWins)
        }
    }
}

// ---------------------------------------------------------------------------
// Field processing: decode -> optional smooth/contour -> palette.
// ---------------------------------------------------------------------------

/** Processed radar image: ARGB pixels plus dimensions. */
class RadarProcessedImage(val pixels: IntArray, val width: Int, val height: Int)

// Range-weight lookup for the bilateral pass: |dBZ difference|
// quantised to 0.5 dBZ, sigma 7 dBZ (edge-preserving: a 15 dBZ
// step across a cell edge barely mixes).
private val BILATERAL_RANGE_LUT: FloatArray = FloatArray(161) { i ->
    val d = i * 0.5f
    exp(-(d * d) / (2f * 7f * 7f))
}

private fun bilateral(field: FloatArray, w: Int, h: Int, radius: Int): FloatArray {
    val out = FloatArray(field.size)
    // Spatial weights exp(-d2 / (2 sigma2)), sigma = radius / 1.5,
    // so the kernel spans the source cell that made the blocks.
    val sigma = max(1f, radius / 1.5f)
    val spatial = FloatArray(2 * radius + 1) { i ->
        val d = (i - radius).toFloat()
        exp(-(d * d) / (2f * sigma * sigma))
    }
    for (y in 0 until h) {
        val y0 = max(0, y - radius)
        val y1 = min(h - 1, y + radius)
        for (x in 0 until w) {
            val x0 = max(0, x - radius)
            val x1 = min(w - 1, x + radius)
            val centre = field[y * w + x]
            var sum = 0f
            var wsum = 0f
            for (yy in y0..y1) {
                val sy = spatial[yy - y + radius]
                val row = yy * w
                for (xx in x0..x1) {
                    val v = field[row + xx]
                    val diff = abs(v - centre)
                    val lutIndex = min(160, (diff * 2f).roundToInt())
                    val weight = sy * spatial[xx - x + radius] * BILATERAL_RANGE_LUT[lutIndex]
                    sum += v * weight
                    wsum += weight
                }
            }
            out[y * w + x] = if (wsum > 0f) sum / wsum else centre
        }
    }
    return out
}

private fun boxBlur3(field: FloatArray, w: Int, h: Int): FloatArray {
    // Separable 3-tap blur (horizontal then vertical), edge-clamped.
    val tmp = FloatArray(field.size)
    val out = FloatArray(field.size)
    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            val x0 = max(0, x - 1)
            val x1 = min(w - 1, x + 1)
            tmp[row + x] = (field[row + x0] + field[row + x] + field[row + x1]) / 3f
        }
    }
    for (y in 0 until h) {
        val y0 = max(0, y - 1) * w
        val y1 = min(h - 1, y + 1) * w
        val row = y * w
        for (x in 0 until w) {
            out[row + x] = (tmp[y0 + x] + tmp[row + x] + tmp[y1 + x]) / 3f
        }
    }
    return out
}

private fun catmullRom(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
    val t2 = t * t
    val t3 = t2 * t
    return 0.5f * ((2f * p1) + (-p0 + p2) * t +
        (2f * p0 - 5f * p1 + 4f * p2 - p3) * t2 +
        (-p0 + 3f * p1 - 3f * p2 + p3) * t3)
}

/**
 * 2x Catmull-Rom upsample, clamped to the 4x4 neighbourhood range
 * so interpolation never invents a stronger (or weaker) echo than
 * the source contains.
 */
private fun upsample2x(field: FloatArray, w: Int, h: Int): FloatArray {
    val ow = w * 2
    val oh = h * 2
    val out = FloatArray(ow * oh)
    val rows = FloatArray(4)
    val p = FloatArray(4)
    for (oy in 0 until oh) {
        val fy = (oy + 0.5f) / 2f - 0.5f
        val iy = floor(fy.toDouble()).toInt()
        val ty = fy - iy
        for (ox in 0 until ow) {
            val fx = (ox + 0.5f) / 2f - 0.5f
            val ix = floor(fx.toDouble()).toInt()
            val tx = fx - ix
            var lo = Float.MAX_VALUE
            var hi = -Float.MAX_VALUE
            for (j in 0 until 4) {
                val yy = (iy - 1 + j).coerceIn(0, h - 1)
                for (i in 0 until 4) {
                    val xx = (ix - 1 + i).coerceIn(0, w - 1)
                    val v = field[yy * w + xx]
                    p[i] = v
                    if (v < lo) lo = v
                    if (v > hi) hi = v
                }
                rows[j] = catmullRom(p[0], p[1], p[2], p[3], tx)
            }
            val v = catmullRom(rows[0], rows[1], rows[2], rows[3], ty)
            out[oy * ow + ox] = v.coerceIn(lo, hi)
        }
    }
    return out
}

/** Box downsample by a power-of-two [factor] (dimensions divide). */
private fun downsampleBox(field: FloatArray, w: Int, h: Int, factor: Int): FloatArray {
    if (factor <= 1) return field
    val ow = w / factor
    val oh = h / factor
    val out = FloatArray(ow * oh)
    val inv = 1f / (factor * factor)
    for (oy in 0 until oh) {
        for (ox in 0 until ow) {
            var sum = 0f
            for (dy in 0 until factor) {
                val row = (oy * factor + dy) * w + ox * factor
                for (dx in 0 until factor) sum += field[row + dx]
            }
            out[oy * ow + ox] = sum * inv
        }
    }
    return out
}

/**
 * Soft 5 dBZ contour banding: band centres flatten, transitions
 * sharpen through a smoothstep. Strength is deliberately subtle
 * (0.5) — judged at phone size, not from a still.
 */
fun radarContourDbz(dbz: Float): Float {
    if (dbz < 0f) return dbz
    val scaled = dbz / 5f
    val base = floor(scaled.toDouble()).toFloat()
    val f = scaled - base
    val s = smoothstep(0.30f, 0.70f, f)
    return (base + lerp(f, s, 0.5f)) * 5f
}

/**
 * Run the chain over one radar image.
 *
 * [pixels] are premultiplied ARGB at [width] x [height]. With
 * [smoothing] on and a small input (tiles), the output is 2x;
 * large inputs (MRMS viewport images, 512 tiles) process at native
 * size so the pass stays inside a frame budget off the main thread.
 * With smoothing off the output is native size, palette only.
 * [isCancelled] is polled between stages so stale tile work stops.
 */
fun processRadarImage(
    pixels: IntArray,
    width: Int,
    height: Int,
    palette: RadarSourcePalette,
    dark: Boolean,
    smoothing: Boolean,
    isCancelled: () -> Boolean = { false },
    sourceCellPx: Float = 4f
): RadarProcessedImage {
    require(pixels.size >= width * height) { "pixel buffer smaller than dimensions" }
    // Decode with a per-image colour cache: exact ramp colours hit
    // the map, resampled colours resolve once per distinct colour.
    val cache = HashMap<Int, RadarDecoded>()
    var field = FloatArray(width * height)
    var snowMask = FloatArray(width * height)
    for (i in 0 until width * height) {
        val argb = pixels[i]
        val decoded = cache.getOrPut(argb) { decodeRadarPixel(argb, palette) }
        field[i] = if (decoded.dbz.isNaN()) RADAR_NO_ECHO_DBZ else decoded.dbz
        snowMask[i] = if (decoded.snow) 1f else 0f
    }
    var w = width
    var h = height
    if (smoothing) {
        if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
        // Edge-preserving smoothing with a kernel spanning the
        // source grid cell (the blocks are one cell wide; a 3x3
        // kernel cannot remove them). Work at a reduced
        // resolution where the cell is about 4 px: the field is
        // piecewise-constant per cell, so nothing real is lost,
        // and the bilateral passes stay cheap at deep zooms.
        var downFactor = 1
        while (downFactor < 4 && sourceCellPx / downFactor > 4f &&
            w % (downFactor * 2) == 0 && h % (downFactor * 2) == 0
        ) {
            downFactor *= 2
        }
        if (downFactor > 1) {
            field = downsampleBox(field, w, h, downFactor)
            snowMask = downsampleBox(snowMask, w, h, downFactor)
            w /= downFactor
            h /= downFactor
        }
        val workCell = sourceCellPx / downFactor
        val radius = (workCell / 2f).roundToInt().coerceIn(1, 3)
        field = bilateral(field, w, h, radius)
        if (radius >= 2) {
            if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
            field = bilateral(field, w, h, radius)
        }
        if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
        // Back up: tiles render at 2x native, large images native.
        val targetW = if (max(width, height) <= 256) width * 2 else width
        while (w < targetW) {
            field = upsample2x(field, w, h)
            snowMask = upsample2x(snowMask, w, h)
            w *= 2
            h *= 2
            if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
        }
        if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
        val smoothed = field
        val blur = boxBlur3(smoothed, w, h)
        // Gentle unsharp: restore edge definition the bilateral
        // pass softened, clamped so it cannot ring.
        for (i in smoothed.indices) {
            val boost = (0.30f * (smoothed[i] - blur[i])).coerceIn(-1.5f, 1.5f)
            smoothed[i] = radarContourDbz(smoothed[i] + boost)
        }
        field = smoothed
    }
    if (isCancelled()) return RadarProcessedImage(IntArray(0), 0, 0)
    // Palette through a 0.25 dBZ lookup table, snow variant included.
    val lutSize = 401 // -10..90 dBZ
    val lut = IntArray(lutSize) { i -> radarPaletteArgb(-10f + i * 0.25f, dark, snow = false) }
    val lutSnow = IntArray(lutSize) { i -> radarPaletteArgb(-10f + i * 0.25f, dark, snow = true) }
    val out = IntArray(w * h)
    for (i in out.indices) {
        val dbz = field[i]
        if (dbz <= -5f) {
            out[i] = 0
            continue
        }
        val idx = ((dbz + 10f) * 4f).roundToInt().coerceIn(0, lutSize - 1)
        out[i] = if (snowMask[i] > 0.5f) lutSnow[idx] else lut[idx]
    }
    return RadarProcessedImage(out, w, h)
}

// ---------------------------------------------------------------------------
// Published source ramp tables (decode keys, not display colours).
// IEM composite ramp: 255 entries, -32 dBZ first, 0.5 dBZ steps
// (IEM raster lookup table for composite_n0q; HRRR REFD tiles use
// the same ramp, verified on live tiles). Universal Blue: 128
// entries each, -32 dBZ first, 1 dBZ steps, RRGGBBAA (RainViewer
// colour-scheme table; LibreWXR serves scheme 2).
// ---------------------------------------------------------------------------

private val IEM_RAMP_HEX: Array<String> = arrayOf(
    "85718F", "85728F", "86738D", "87758B", "87768B", "887789",
    "897987", "897A87", "8A7B85", "8B7D84", "8B7E84", "8C7F82",
    "8D8180", "8D8280", "8E837E", "8F847C", "8F857C", "90877B",
    "918879", "918979", "928B77", "938D75", "969153", "989457",
    "9B975B", "9D9A60", "A09D64", "A3A068", "A5A36D", "A8A671",
    "AAA976", "ADAC7A", "B0AF7E", "B2B283", "B7B88C", "BABB90",
    "BDBE94", "BFC199", "C2C49D", "C4C7A2", "C7CAA6", "CACDAA",
    "CCD0AF", "D2D4B4", "CFD2B4", "C9CCB4", "C6C9B4", "C3C7B4",
    "C0C4B4", "BDC1B4", "B9BEB4", "B6BBB4", "B3B9B4", "B0B6B4",
    "ADB3B4", "AAB0B4", "A4ABB4", "A0A8B4", "9DA5B4", "9AA2B4",
    "97A0B4", "949DB4", "919AB4", "949BB5", "9098B4", "8C95B3",
    "8892B2", "808CB0", "7C89AF", "7886AE", "7483AC", "7080AB",
    "6C7DAA", "6779A9", "6376A8", "5F73A7", "5B70A6", "576DA4",
    "4F67A2", "4B64A1", "4761A0", "435E9F", "415B9E", "4361A2",
    "4568A6", "486FAA", "4A76AE", "4D7DB2", "4F84B6", "518BBB",
    "5699C3", "599FC7", "5BA6CB", "5EADCF", "60B4D4", "62BBD8",
    "65C2DC", "67C9E0", "6AD0E4", "6FD6E8", "68D6D7", "59D6B3",
    "52D6A2", "4BD690", "43D67E", "3CD66D", "35D65B", "11D518",
    "11D117", "10CD17", "10C816", "10C416", "0FBC15", "0FB714",
    "0EB314", "0EAF13", "0EAB13", "0DA612", "0DA212", "0D9E11",
    "0C9911", "0C9510", "0C9110", "0B880F", "0B840E", "0A800E",
    "0A7C0D", "0A770D", "09730C", "096F0C", "096B0B", "08660B",
    "08620A", "095E09", "327308", "467D08", "5B8807", "6F9207",
    "849D06", "98A806", "ADB205", "C1BD05", "D6C704", "EAD204",
    "FFE200", "FFD800", "FFD300", "FFCE00", "FFC900", "FFC400",
    "FFC000", "FFBB00", "FFB600", "FFB100", "FFAC00", "FFA700",
    "FFA200", "FF9900", "FF9400", "FF8F00", "FF8A00", "FF8500",
    "FF8000", "FF0000", "F80000", "F10000", "EA0000", "E30000",
    "D50000", "CD0000", "C60000", "BF0000", "B80000", "B10000",
    "AA0000", "A30000", "9B0000", "940000", "8D0000", "7F0000",
    "780000", "710000", "FFFFFF", "FFF5FF", "FFEAFF", "FFDFFF",
    "FFD4FF", "FFC9FF", "FFBEFF", "FFB3FF", "FF9DFF", "FF92FF",
    "FF75FF", "FC6BFD", "F960FA", "F656F7", "F34BF4", "F040F1",
    "ED36EF", "EA2BEC", "E720E9", "E10BE3", "B200FF", "AC00FC",
    "A400F7", "9B00F4", "9300EF", "8800EA", "8300E8", "7900E2",
    "7200DD", "6900DB", "05ECF0", "05EBF0", "05EAF0", "05DDE0",
    "05DCE0", "05DBE0", "05CDD0", "05CCD0", "04BDC0", "04BCC0",
    "04BBC0", "04AEB0", "04ADB0", "049EA0", "049DA0", "049CA0",
    "038E90", "038D90", "038C90", "037E80", "037D80", "036F70",
    "036E70", "036D70", "025F60", "025E60", "024F50", "024E50",
    "024D50", "023F40", "023E40", "023D40", "013030", "012F30",
    "012020", "011F20", "011E20", "3A67B5", "3A66B5", "3A65B5",
    "3A64B5", "3A63B5", "3A62B5",
)

private val UNIVERSAL_BLUE_RAIN_HEX: Array<String> = arrayOf(
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "63615914", "66635A19",
    "69665C1E", "6C685D24", "6F6B5F29", "726E612E", "75706234", "78736439",
    "7C75653E", "7F786744", "827B6949", "857D6A4E", "88806C54", "8B826D59",
    "8E856F5E", "92887164", "9E93756E", "AA9E7978", "B6A97E82", "C2B4828C",
    "CEC08796", "D2C48BA0", "D6C88FAA", "DACC93B4", "DED097BE", "88DDEEFF",
    "6CD1EBFF", "51C5E8FF", "36BAE5FF", "1BAEE2FF", "00A3E0FF", "009AD5FF",
    "0091CAFF", "0088BFFF", "007FB4FF", "0077AAFF", "0070A3FF", "00699CFF",
    "006295FF", "005B8EFF", "005588FF", "005180FF", "004E78FF", "004A70FF",
    "004768FF", "FFEE00FF", "FFE000FF", "FFD200FF", "FFC500FF", "FFB700FF",
    "FFAA00FF", "FF9F00FF", "FF9500FF", "FF8B00FF", "FF8100FF", "FF4400FF",
    "F23600FF", "E62800FF", "D91B00FF", "CD0D00FF", "C10000FF", "A80000FF",
    "8F0000FF", "760000FF", "5D0000FF", "FFAAFFFF", "FF9FFFFF", "FF95FFFF",
    "FF8BFFFF", "FF81FFFF", "FF77FFFF", "FF6CFFFF", "FF62FFFF", "FF58FFFF",
    "FF4EFFFF", "FFFFFFFF", "FFFFFFFF", "FFFFFFFF", "FFFFFFFF", "FFFFFFFF",
    "FFFFFFFF", "FFFFFFFF", "FFFFFFFF", "FFFFFFFF", "FFFFFFFF", "00FF00FF",
    "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF",
    "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF",
    "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF", "00FF00FF",
    "00FF00FF", "00FF00FF",
)

private val UNIVERSAL_BLUE_SNOW_HEX: Array<String> = arrayOf(
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "00000000", "00000000",
    "00000000", "00000000", "00000000", "00000000", "CFFFFF00", "CEFFFF0C",
    "CDFFFF19", "CCFFFF26", "CBFFFF33", "CBFFFF3F", "CAFFFF4C", "C9FFFF59",
    "C8FFFF66", "C7FFFF72", "C7FFFF7F", "C6FFFF8C", "C5FFFF99", "C4FFFFA5",
    "C3FFFFB2", "C3FFFFBF", "C2FFFFCC", "C1FFFFD8", "C0FFFFE5", "BFFFFFF2",
    "BFFFFFFF", "B8F8FFFF", "B2F2FFFF", "ABEBFFFF", "A5E5FFFF", "9FDFFFFF",
    "98D8FFFF", "92D2FFFF", "8BCBFFFF", "85C5FFFF", "7FBFFFFF", "78B8FFFF",
    "72B2FFFF", "6BABFFFF", "65A5FFFF", "5F9FFFFF", "5B9BFFFF", "5898FFFF",
    "5595FFFF", "5292FFFF", "4F8FFFFF", "4B8BFFFF", "4888FFFF", "4585FFFF",
    "4282FFFF", "3F7FFFFF", "3B7BFFFF", "3878FFFF", "3575FFFF", "3272FFFF",
    "2F6FFFFF", "2B6BFFFF", "2868FFFF", "2565FFFF", "2262FFFF", "1F5FFFFF",
    "1B5BFFFF", "1858FFFF", "1555FFFF", "1252FFFF", "0F4FFFFF", "0C4BFFFF",
    "0948FFFF", "0645FFFF", "0242FFFF", "003FFFFF", "003BFFFF", "0038FFFF",
    "0035FFFF", "0032FFFF", "002FFFFF", "002BFFFF", "0028FFFF", "0025FFFF",
    "0022FFFF", "001FFFFF", "001BFFFF", "0018FFFF", "0015FFFF", "0012FFFF",
    "000FFFFF", "000CFFFF", "0009FFFF", "0006FFFF", "0002FFFF", "0000FFFF",
    "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF",
    "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF",
    "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF", "0000FFFF",
    "0000FFFF", "0000FFFF",
)
