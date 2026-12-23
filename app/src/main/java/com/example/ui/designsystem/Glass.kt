package com.example.ui.designsystem

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy

/**
 * Liquid Glass for the control layer only (header pill,
 * tab capsule, radar segmented control and map buttons). Content cards
 * and rows are opaque and never get glass. Regular variant by default;
 * solid-frost fallback below API 33, when Reduce Transparency is on, or
 * when no backdrop is available. Adapted from the proven Weekbind
 * pattern (Kyant0 backdrop 2.0.2, Apache-2.0).
 */
object GlassCapability {
    val blurSupported: Boolean get() = Build.VERSION.SDK_INT >= 31
    val lensSupported: Boolean get() = Build.VERSION.SDK_INT >= 33
    fun describe(): String =
        "API ${Build.VERSION.SDK_INT}; blur (API 31+) ${if (blurSupported) "available" else "unavailable"}; " +
            "lens refraction (API 33+) ${if (lensSupported) "available" else "unavailable, solid-frost fallback"}"
}

val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

@Composable
fun Modifier.glassSurface(
    shape: Shape = RoundedCornerShape(percent = 50),
    tint: Color? = null,
): Modifier {
    // Retro: glass is off. Flat panel, 1dp border, no elevation,
    // no blur, no shadow — the broadcast chrome is a solid bar.
    if (FgTokens.retro) {
        return this
            .clip(shape)
            .background(tint ?: FgTokens.Panel)
            .border(width = 1.dp, color = FgTokens.Border, shape = shape)
    }
    val backdrop = LocalBackdrop.current
    val useGlass = backdrop != null && !FgTokens.reduceTransparency && GlassCapability.blurSupported
    val edge = when {
        FgTokens.increaseContrast -> FgTokens.Border
        // HIGform/Depthform: rim light only — a hairline of light
        // on the lit edge, from the one top light.
        (FgTokens.higform || FgTokens.depthform) && FgTokens.dark -> Color(0x47FFFFFF)
        FgTokens.higform || FgTokens.depthform -> Color(0x99FFFFFF)
        FgTokens.dark -> Color(0x4DFFFFFF)
        else -> Color(0x33000000)
    }
    return if (useGlass) {
        val surface = tint ?: FgTokens.GlassSurface
        this
            .shadow(elevation = 10.dp, shape = shape, clip = false)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    vibrancy()
                    blur(18.dp.toPx())
                    // HIGform/Depthform glass is matte frost: no lens
                    // refraction, rim light only. HIGdroid keeps full
                    // Liquid Glass.
                    if (!FgTokens.higform && !FgTokens.depthform &&
                        GlassCapability.lensSupported
                    ) {
                        lens(12.dp.toPx(), 24.dp.toPx())
                    }
                },
                onDrawSurface = { drawRect(surface) },
            )
            .border(width = 0.5.dp, color = edge, shape = shape)
    } else {
        val surface = tint ?: FgTokens.Panel.copy(alpha = 0.96f)
        this
            .shadow(elevation = 8.dp, shape = shape, clip = false)
            .clip(shape)
            .background(surface)
            .border(width = 0.5.dp, color = edge, shape = shape)
    }
}
