package com.example.ui.radar.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import okhttp3.Dispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.maplibre.android.module.http.HttpRequestUtil

/**
 * Radar shader chain wiring (1.0.2): MapLibre fetches radar tiles
 * itself, so the chain sits in MapLibre's own HTTP client as an
 * OkHttp interceptor (HttpRequestUtil.setOkHttpClient, verified in
 * the 13.7.1 SDK). Radar tile responses (IEM NEXRAD/HRRR,
 * LibreWXR) are decoded to a dBZ field, smoothed/contoured when
 * the Radar smoothing setting is on, recoloured with the Apple
 * palette, and handed back as PNG. Every other request (basemap,
 * reference labels, satellite) passes through untouched, and any
 * processing failure returns the original tile bytes — the radar
 * never blanks because the shader chain hiccuped.
 *
 * MRMS is a single viewport image, not tiles: the controller runs
 * the same chain on its bitmap before setImage
 * ([processRadarBitmap]).
 *
 * Route choice: CPU re-render. MapLibre Native has no custom
 * raster shader hook on Android, and an AGSL pass would need the
 * map surface composited through a RenderEffect, which would
 * shader the basemap and labels too. The CPU chain works on every
 * supported API level (minSdk 24) with no fallback path to keep in
 * sync; processed tiles are cached and stale work is cancelled
 * with the OkHttp call.
 */

/** Live render settings + measured stats, read by Diagnostics. */
object RadarRenderState {
    /** Settings toggle "Radar smoothing", default on. */
    @Volatile var smoothingEnabled: Boolean = true

    /** Current appearance, kept in sync by the radar tab. */
    @Volatile var darkAppearance: Boolean = false

    @Volatile var processedCount: Int = 0
        private set
    @Volatile var lastProcessMs: Long = -1L
        private set
    @Volatile var totalProcessMs: Long = 0L
        private set
    @Volatile var cacheHits: Int = 0
        private set

    internal fun recordProcess(ms: Long) {
        processedCount++
        lastProcessMs = ms
        totalProcessMs += ms
    }

    internal fun recordCacheHit() {
        cacheHits++
    }

    fun averageProcessMs(): Long =
        if (processedCount == 0) -1L else totalProcessMs / processedCount

    /** One honest diagnostics line: state is read, never guessed. */
    fun diagnosticsLine(): String {
        val avg = averageProcessMs()
        val timing = if (lastProcessMs < 0L) {
            "no tile processed yet this session"
        } else {
            "last tile ${lastProcessMs} ms, average $avg ms over $processedCount tiles"
        }
        return "Radar render: smoothing ${if (smoothingEnabled) "on" else "off"}, " +
            "CPU shader chain, palette v$RADAR_PALETTE_VERSION " +
            "(${if (darkAppearance) "dark" else "light"}), $timing, " +
            "cache ${RadarTileCache.entryCount()} tiles / ${RadarTileCache.byteCount() / 1024} KB, " +
            "$cacheHits cache hits"
    }
}

/** Processed-tile cache, keyed by frame/tile/appearance/smoothing. */
internal object RadarTileCache {
    private const val MAX_ENTRIES: Int = 96
    private const val MAX_BYTES: Long = 24L * 1024L * 1024L

    private val entries = object : LinkedHashMap<String, ByteArray>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>): Boolean =
            size > MAX_ENTRIES
    }
    private var bytes: Long = 0L

    @Synchronized
    fun get(key: String): ByteArray? = entries[key]

    @Synchronized
    fun put(key: String, value: ByteArray) {
        entries.remove(key)?.let { bytes -= it.size }
        entries[key] = value
        bytes += value.size
        val it = entries.entries.iterator()
        while (bytes > MAX_BYTES && it.hasNext()) {
            val eldest = it.next()
            bytes -= eldest.value.size
            it.remove()
        }
    }

    @Synchronized
    fun entryCount(): Int = entries.size

    @Synchronized
    fun byteCount(): Long = bytes
}

/** Which source palette a tile URL carries, or null to pass through. */
internal fun radarPaletteForUrl(host: String, encodedPath: String): RadarSourcePalette? = when {
    host == "mesonet.agron.iastate.edu" &&
        (encodedPath.contains("nexrad-n0q") || encodedPath.contains("REFD")) ->
        RadarSourcePalette.IEM_RAMP
    host == "api.librewxr.net" && encodedPath.contains("/radar/") ->
        RadarSourcePalette.UNIVERSAL_BLUE
    else -> null
}

/**
 * Source grid cell size in tile pixels at the URL's zoom: the
 * HRRR/NEXRAD cell is about 4 px in a 256 tile at zoom 7 and
 * doubles each zoom level. The smoothing kernel spans the cell,
 * which is what removes the blockiness. Clamped so deep zooms
 * stay inside the process budget.
 */
internal fun radarSourceCellPx(encodedPath: String): Float {
    val segments = encodedPath.split('/').filter { it.isNotEmpty() }
    // IEM: .../{z}/{x}/{y}.png ; LibreWXR: .../{size}/{z}/{x}/{y}/...
    val zoom = segments.getOrNull(segments.size - 3)?.toIntOrNull()
        ?: segments.firstOrNull { it.toIntOrNull() != null }?.toIntOrNull()
        ?: return 4f
    val cell = Math.pow(2.0, (zoom - 5).toDouble()).toFloat()
    return cell.coerceIn(1f, 16f)
}

private const val TAG: String = "RadarShader"

private var interceptorInstalled: Boolean = false

/**
 * Install the chain into MapLibre's HTTP client. Call once, before
 * the first MapView renders (the radar tab does this beside
 * MapLibre.getInstance). The dispatcher keeps MapLibre's tile
 * parallelism: OkHttp's default per-host cap of 5 would throttle
 * a 77-tile frame.
 */
fun installRadarTileInterceptor() {
    if (interceptorInstalled) return
    interceptorInstalled = true
    val dispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 32
    }
    val client = OkHttpClient.Builder()
        .dispatcher(dispatcher)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(RadarTileInterceptor())
        .build()
    HttpRequestUtil.setOkHttpClient(client)
    Log.i(TAG, "radar shader chain installed in MapLibre HTTP client")
}

internal class RadarTileInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val palette = radarPaletteForUrl(request.url.host, request.url.encodedPath)
            ?: return chain.proceed(request)
        val smoothing = RadarRenderState.smoothingEnabled
        val dark = RadarRenderState.darkAppearance
        val cacheKey = "${request.url}|dark=$dark|smooth=$smoothing|palette=$RADAR_PALETTE_VERSION"
        RadarTileCache.get(cacheKey)?.let { cached ->
            RadarRenderState.recordCacheHit()
            return pngResponse(request, cached)
        }
        val response = chain.proceed(request)
        if (!response.isSuccessful) return response
        val body = response.body ?: return response
        val original = try {
            body.bytes()
        } catch (e: Exception) {
            Log.w(TAG, "radar tile body read failed: ${e.javaClass.simpleName}")
            return response
        }
        val processed = try {
            processRadarPngBytes(
                original, palette, dark, smoothing,
                sourceCellPx = radarSourceCellPx(request.url.encodedPath)
            ) {
                chain.call().isCanceled()
            }
        } catch (e: Exception) {
            Log.w(TAG, "radar tile processing failed, serving original: ${e.javaClass.simpleName}")
            null
        }
        if (processed == null) {
            return response.newBuilder()
                .body(original.toResponseBody(body.contentType()))
                .build()
        }
        RadarTileCache.put(cacheKey, processed)
        return response.newBuilder()
            .body(processed.toResponseBody("image/png".toMediaType()))
            .removeHeader("Content-Encoding")
            .build()
    }

    private fun pngResponse(request: okhttp3.Request, bytes: ByteArray): Response =
        Response.Builder()
            .request(request)
            .protocol(okhttp3.Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(bytes.toResponseBody("image/png".toMediaType()))
            .build()
}

/**
 * Decode PNG bytes, run the chain, re-encode PNG. Null when the
 * bytes are not a decodable image or the work was cancelled.
 * Records the measured process time for Diagnostics.
 */
internal fun processRadarPngBytes(
    bytes: ByteArray,
    palette: RadarSourcePalette,
    dark: Boolean,
    smoothing: Boolean,
    sourceCellPx: Float = 4f,
    isCancelled: () -> Boolean = { false }
): ByteArray? {
    val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val started = System.nanoTime()
    val processed = processRadarBitmap(bitmap, palette, dark, smoothing, isCancelled, recordStats = false, sourceCellPx = sourceCellPx)
    bitmap.recycle()
    if (processed == null) return null
    val out = ByteArrayOutputStream()
    val ok = processed.compress(Bitmap.CompressFormat.PNG, 100, out)
    processed.recycle()
    if (!ok) return null
    RadarRenderState.recordProcess((System.nanoTime() - started) / 1_000_000L)
    return out.toByteArray()
}

/**
 * Run the chain on a decoded radar bitmap (the MRMS path). Returns
 * a new bitmap, or null when cancelled. The caller owns both
 * bitmaps. Records the measured process time for Diagnostics.
 */
fun processRadarBitmap(
    bitmap: Bitmap,
    palette: RadarSourcePalette,
    dark: Boolean,
    smoothing: Boolean,
    isCancelled: () -> Boolean = { false },
    recordStats: Boolean = true,
    sourceCellPx: Float = 2f
): Bitmap? {
    val started = System.nanoTime()
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    val result = processRadarImage(pixels, w, h, palette, dark, smoothing, isCancelled, sourceCellPx)
    if (result.width == 0) return null
    val out = Bitmap.createBitmap(result.width, result.height, Bitmap.Config.ARGB_8888)
    out.setPixels(result.pixels, 0, result.width, 0, 0, result.width, result.height)
    if (recordStats) {
        RadarRenderState.recordProcess((System.nanoTime() - started) / 1_000_000L)
    }
    return out
}
