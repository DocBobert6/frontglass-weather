package com.example.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Frontglass semantic tokens (HIGdroid v1 section 4). Every color is a
 * light/dark pair driven by [dark], which the theme sets from the
 * Appearance setting (System/Light/Dark). Dark is HIG dark with the
 * approved mockup grouping: background #1C1C1E, cards #2C2C2E — not
 * pure black. Content is opaque; glass lives only on floating chrome
 * (see Glass.kt).
 */
object FgTokens {
    var dark: Boolean by mutableStateOf(false)

    /**
     * Design skin (1.1.0): false = HIGdroid (default, renders exactly
     * as 1.0.4), true = HIGform v1.2 — HIG grammar, subject identity:
     * genuinely light light mode, softened subject-tinted ink, sky-teal
     * accent doing all active work, matte paper raised surfaces, one
     * material hero. Set by the theme from Settings -> Appearance ->
     * Design, beside [dark].
     */
    var higform: Boolean by mutableStateOf(false)
    var increaseContrast: Boolean by mutableStateOf(false)
    var reduceTransparency: Boolean by mutableStateOf(false)
    var reduceMotion: Boolean by mutableStateOf(false)
    var hapticsEnabled: Boolean by mutableStateOf(true)

    val Background: Color
        get() = when {
            higform && dark -> Color(0xFF0D1417)
            higform -> Color(0xFFE7EFEA)
            dark -> Color(0xFF1C1C1E)
            else -> Color(0xFFF2F2F7)
        }
    val Panel: Color
        get() = when {
            higform && dark -> Color(0xFF1A2429)
            higform -> Color(0xFFFCFAF5)
            dark -> Color(0xFF2C2C2E)
            else -> Color(0xFFFFFFFF)
        }
    val PanelLight: Color
        get() = when {
            higform && dark -> Color(0xFF243139)
            higform -> Color(0xFFDCE9E6)
            dark -> Color(0xFF3A3A3C)
            else -> Color(0xFFE5E5EA)
        }
    val SystemFill: Color get() = if (dark) Color(0x5C787880) else Color(0x33787880)
    val SecondaryFill: Color get() = if (dark) Color(0x52787880) else Color(0x29787880)
    val Border: Color
        get() = when {
            increaseContrast -> Color(0xFF8E8E93)
            higform && dark -> Color(0x2EE8EFEA)
            higform -> Color(0x241C2A2E)
            dark -> Color(0x99545458)
            else -> Color(0x493C3C43)
        }

    /** Softened subject-tinted ink in HIGform; never deep black. */
    val Label: Color
        get() = when {
            higform && dark -> Color(0xFFEEF2EE)
            higform -> Color(0xFF2E3A3C)
            dark -> Color(0xFFFFFFFF)
            else -> Color(0xFF000000)
        }
    val SecondaryLabel: Color
        get() = when {
            increaseContrast && dark -> Color(0xFFEBEBF5)
            increaseContrast -> Color(0xFF3C3C43)
            higform && dark -> Color(0xFFA7B4B6)
            higform -> Color(0xFF526468)
            dark -> Color(0x99EBEBF5)
            else -> Color(0x993C3C43)
        }
    val TertiaryLabel: Color
        get() = when {
            higform && dark -> Color(0xFF728287)
            higform -> Color(0xFF7E8F92)
            dark -> Color(0x4DEBEBF5)
            else -> Color(0x4D3C3C43)
        }

    /** Subject sky-teal in HIGform: all active work, switch included. */
    val Accent: Color
        get() = when {
            higform && dark -> Color(0xFF3FB6D9)
            higform -> Color(0xFF0E6E8C)
            dark -> Color(0xFF0A84FF)
            else -> Color(0xFF007AFF)
        }
    val SystemGreen: Color get() = if (dark) Color(0xFF30D158) else Color(0xFF34C759)
    val SystemRed: Color get() = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val SystemOrange: Color get() = if (dark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
    val SystemYellow: Color get() = if (dark) Color(0xFFFFD60A) else Color(0xFFFFCC00)
    val SystemTeal: Color get() = if (dark) Color(0xFF64D2FF) else Color(0xFF5AC8FA)
    /** Matte frost in HIGform; Liquid Glass tint in HIGdroid. */
    val GlassSurface: Color
        get() = when {
            higform && dark -> Color(0xD91A2429)
            higform -> Color(0xD9FCFAF5)
            dark -> Color(0xE62C2C2E)
            else -> Color(0xE6FFFFFF)
        }
    val Shadow: Color = Color(0xFF000000)

    // HIGform hero: the one material hero per screen (warm lit panel,
    // softened warm ink). Unused in the HIGdroid skin.
    val HeroGradient: List<Color>
        get() = if (dark) {
            listOf(Color(0xFF2A2F3A), Color(0xFF1D2733), Color(0xFF141D28))
        } else {
            listOf(Color(0xFFFFF9E8), Color(0xFFF9E7BA), Color(0xFFF0D69C))
        }
    val HeroInk: Color get() = if (dark) Color(0xFFF4ECD9) else Color(0xFF4A4033)
    val HeroSecondaryInk: Color get() = if (dark) Color(0xFFC4BBA6) else Color(0xFF6E6250)
}

/** Concentric radii: 12 inner, 16 grouped, 20 cards (mockup v5). */
object FgShapes {
    val small: RoundedCornerShape = RoundedCornerShape(12.dp)
    val medium: RoundedCornerShape = RoundedCornerShape(20.dp)
    val large: RoundedCornerShape = RoundedCornerShape(20.dp)
    val pill: RoundedCornerShape = RoundedCornerShape(percent = 50)

    fun materialShapes(): Shapes = Shapes(
        extraSmall = small,
        small = RoundedCornerShape(16.dp),
        medium = medium,
        large = large,
        extraLarge = medium
    )
}

/**
 * Opaque content card: secondary grouped background, hairline separator
 * border, subtle shadow. Never glass — glass is the control layer only.
 */
@Composable
fun FgCard(
    shape: Shape = FgShapes.medium,
    modifier: Modifier = Modifier,
    color: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = color ?: FgTokens.Panel,
        tonalElevation = 0.dp,
        shadowElevation = 0.5.dp,
        border = BorderStroke(0.5.dp, FgTokens.Border)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
