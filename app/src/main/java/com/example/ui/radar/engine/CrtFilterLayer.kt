package com.example.ui.radar.engine

import android.graphics.BlendMode
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.ceil

/**
 * CRT mask overlay for the Retro radar (1.2.0), ported from Aura:
 * soft sinusoidal scanlines, aperture grille, warm phosphor tint,
 * vignette, edge fringing, and slow-drifting grain, drawn in screen
 * space above the map and below the chrome. It intercepts no touch
 * (draw modifiers only), holds no bitmap, and reads no pixels; the
 * static stages are cached per size/strength. The grain is the only
 * animated stage (one frame per 250 ms) and freezes under Reduce
 * Motion. The pixel pass (softness + bloom) lives on the map's own
 * layer in [Modifier.crtTubeSoftness] — an overlay sibling cannot
 * blur the content below it.
 *
 * Cost: the mask is a handful of cached full-screen gradient fills.
 * The pixel pass is two full-screen GPU blurs re-rendered when the
 * map changes (pan, loop frame); below API 31 it is a no-op and
 * only the mask draws. When the toggle is off the caller composes
 * nothing here, so the cost is zero.
 */
@Composable
fun CrtFilterLayer(
    modifier: Modifier = Modifier,
    strength: CrtFilter.CrtStrength = CrtFilter.RADAR_STRENGTH,
    grainFrame: Int = 0
) {
    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val density = this.density
                    val scanPitch = CrtFilter.scanlineSpacingPx(density)
                    val grillePitch = CrtFilter.grilleSpacingPx(density)
                    val tintColor = Color(CrtFilter.PHOSPHOR_TINT_ARGB)
                        .copy(alpha = strength.tintAlpha)
                    val scanBrush = Brush.verticalGradient(
                        colorStops = CrtFilter.scanlineGradientStops(strength)
                            .map { (fraction, alpha) ->
                                fraction to Color.Black.copy(alpha = alpha)
                            }.toTypedArray(),
                        startY = 0f,
                        endY = scanPitch,
                        tileMode = TileMode.Repeated
                    )
                    val grilleBrush = Brush.horizontalGradient(
                        colorStops = CrtFilter.grilleGradientStops(strength)
                            .map { (fraction, alpha) ->
                                fraction to Color.Black.copy(alpha = alpha)
                            }.toTypedArray(),
                        startX = 0f,
                        endX = grillePitch,
                        tileMode = TileMode.Repeated
                    )
                    val layerCenter = Offset(size.width / 2f, size.height / 2f)
                    val vignetteBrush = Brush.radialGradient(
                        colorStops = CrtFilter.vignetteStops(strength)
                            .map { (fraction, alpha) ->
                                fraction to Color.Black.copy(alpha = alpha)
                            }.toTypedArray(),
                        center = layerCenter,
                        radius = CrtFilter.cornerDistancePx(size.width, size.height)
                    )
                    val fringePx = CrtFilter.fringeOffsetPx(1f, density, strength)
                    val fringeRed = Color.Red.copy(alpha = strength.fringeAlpha)
                    val fringeBlue = Color.Blue.copy(alpha = strength.fringeAlpha)
                    onDrawBehind {
                        drawRect(tintColor)
                        drawRect(brush = scanBrush)
                        if (strength.grilleAlpha > 0f) {
                            drawRect(brush = grilleBrush)
                        }
                        if (fringePx > 0f) {
                            drawRect(
                                color = fringeRed,
                                topLeft = Offset(0f, 0f),
                                size = Size(fringePx, size.height)
                            )
                            drawRect(
                                color = fringeBlue,
                                topLeft = Offset(size.width - fringePx, 0f),
                                size = Size(fringePx, size.height)
                            )
                            drawRect(
                                color = fringeRed,
                                topLeft = Offset(0f, 0f),
                                size = Size(size.width, fringePx)
                            )
                            drawRect(
                                color = fringeBlue,
                                topLeft = Offset(0f, size.height - fringePx),
                                size = Size(size.width, fringePx)
                            )
                        }
                        drawRect(brush = vignetteBrush)
                    }
                }
        )
        // Animated grain: sparse speckles only (noise value above
        // 0.85), its own draw pass so the cached static stages are
        // never rebuilt for it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val density = this.density
                    val cellPx = CrtFilter.grainCellSizePx(density)
                    if (cellPx <= 0f || strength.grainAlpha <= 0f) return@drawBehind
                    val cols = ceil(size.width / cellPx).toInt()
                    val rows = ceil(size.height / cellPx).toInt()
                    val dot = cellPx * 0.35f
                    var cy = 0
                    while (cy < rows) {
                        var cx = 0
                        while (cx < cols) {
                            val value = CrtFilter.grainValue(cx, cy, grainFrame)
                            if (value > 0.85f) {
                                val alpha = strength.grainAlpha * ((value - 0.85f) / 0.15f)
                                val speckle = if ((cx + cy + grainFrame) % 2 == 0) {
                                    Color.White.copy(alpha = alpha)
                                } else {
                                    Color.Black.copy(alpha = alpha)
                                }
                                drawRect(
                                    color = speckle,
                                    topLeft = Offset(cx * cellPx, cy * cellPx),
                                    size = Size(dot, dot)
                                )
                            }
                            cx++
                        }
                        cy++
                    }
                }
        )
    }
}

/**
 * The CRT overlay with its grain driver: one frame per 250 ms over
 * a 4-second cycle. Under Reduce Motion the grain holds still at
 * frame 0 — the mask remains, the drift does not.
 */
@Composable
fun CrtRadarOverlay(
    modifier: Modifier = Modifier,
    strength: CrtFilter.CrtStrength = CrtFilter.RADAR_STRENGTH,
    reduceMotion: Boolean = false
) {
    val grainFrame = if (reduceMotion) {
        0
    } else {
        val grainTransition = rememberInfiniteTransition(label = "crt-grain")
        val grainPhase by grainTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = (CrtFilter.GRAIN_FRAME_MS *
                        CrtFilter.GRAIN_FRAMES_PER_CYCLE).toInt(),
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "crt-grain-phase"
        )
        (grainPhase * CrtFilter.GRAIN_FRAMES_PER_CYCLE)
            .toInt()
            .coerceIn(0, CrtFilter.GRAIN_FRAMES_PER_CYCLE - 1)
    }
    CrtFilterLayer(modifier = modifier, strength = strength, grainFrame = grainFrame)
}

/**
 * The pixel pass RenderEffect chain (Aura Build 4): softness blur
 * as the blend base, wide-blurred thresholded bloom Screen-blended
 * over it. The layer is clipped to its bounds in
 * [Modifier.crtTubeSoftness] so the bloom's expanded black region
 * never paints over the chrome (Aura's 0.5.5 black bar).
 */
@RequiresApi(Build.VERSION_CODES.S)
fun tubeRenderEffect(
    strength: CrtFilter.CrtStrength,
    density: Float
): RenderEffect? {
    val softPx = if (strength.blurRadiusDp > 0f) {
        CrtFilter.blurRadiusPx(density, strength)
    } else {
        0f
    }
    val base: PlatformRenderEffect = if (softPx > 0f) {
        PlatformRenderEffect.createBlurEffect(softPx, softPx, Shader.TileMode.CLAMP)
    } else {
        PlatformRenderEffect.createOffsetEffect(0f, 0f)
    }
    var effect: PlatformRenderEffect? = null
    if (strength.glowAlpha > 0f) {
        val glowPx = CrtFilter.glowBlurRadiusPx(density, strength)
        if (glowPx > 0f) {
            val scale = CrtFilter.glowMatrixScale(strength)
            // ColorMatrix offsets are 0..255 units; the pure model
            // is 0..1. This is the one conversion in the chain.
            val offset255 = CrtFilter.glowMatrixOffset(strength) * 255f
            val matrix = ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, offset255,
                    0f, scale, 0f, 0f, offset255,
                    0f, 0f, scale, 0f, offset255,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            val thresholdedBlur = PlatformRenderEffect.createChainEffect(
                PlatformRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)),
                PlatformRenderEffect.createBlurEffect(glowPx, glowPx, Shader.TileMode.CLAMP)
            )
            effect = PlatformRenderEffect.createBlendModeEffect(
                thresholdedBlur,
                base,
                BlendMode.SCREEN
            )
        }
    }
    if (effect == null && softPx > 0f) {
        effect = base
    }
    return effect?.asComposeRenderEffect()
}

/**
 * Softness + bloom on the map's own layer. Below API 31 this is a
 * no-op (mask only). Apply to the map view, never to the overlay.
 */
@Composable
fun Modifier.crtTubeSoftness(
    strength: CrtFilter.CrtStrength,
    enabled: Boolean = true
): Modifier {
    if (!enabled) return this
    if (Build.VERSION.SDK_INT < CrtFilter.RENDER_EFFECT_MIN_API) return this
    val density = LocalDensity.current.density
    val effect = remember(strength, density) { tubeRenderEffect(strength, density) }
    if (effect == null) return this
    return graphicsLayer {
        clip = true
        renderEffect = effect
    }
}
