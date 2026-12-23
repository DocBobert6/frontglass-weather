package com.example.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Design skins (Settings -> Appearance -> Design). Picker order is
 * Robert's, 2026-12-23: HIGdroid, Depthform, HIGform, Retro. The
 * stored values are stable strings; an unknown or missing value
 * (an upgrader from before skins, or a future value read by this
 * build) normalizes to HIGdroid, and a stored HIGdroid/HIGform
 * selection from 1.1.0 is preserved exactly.
 */
object FgSkin {
    const val HIGDROID = "higdroid"
    const val DEPTHFORM = "depthform"
    const val HIGFORM = "higform"
    const val RETRO = "retro"

    /** Picker order, exactly as Robert named it. */
    val ORDERED: List<String> = listOf(HIGDROID, DEPTHFORM, HIGFORM, RETRO)

    /** Picker labels, in [ORDERED] order. The fourth skin is "Retro". */
    val LABELS: List<String> = listOf("HIGdroid", "Depthform", "HIGform", "Retro")

    fun normalize(stored: String?): String =
        if (stored in ORDERED) stored!! else HIGDROID

    fun labelFor(stored: String?): String =
        LABELS[ORDERED.indexOf(normalize(stored))]

    fun indexOf(stored: String?): Int = ORDERED.indexOf(normalize(stored))
}

/**
 * Frontglass semantic tokens. Every color is a skin x light/dark
 * resolution driven by [skin] and [dark], which the theme sets from
 * Settings -> Appearance. HIGdroid values are the 1.0.4 semantic
 * pairs, unchanged; HIGform values are the 1.1.0 pairs, unchanged.
 *
 * Retro (1.2.0) pins the Aura broadcast palette regardless of the
 * Appearance light/dark choice — a broadcast graphic has one look.
 * The theme forces [dark] true while Retro is active (dark basemap,
 * light status icons, white battery fill) and restores the stored
 * appearance on leaving the skin; the stored setting is never
 * rewritten. Depthform (1.2.0) is layered depth on a matte paper
 * foundation: real light mode, and its dark mode is the OLED
 * variant — true black ground, near-black stepped surfaces,
 * separation by edges.
 *
 * 1.2.1 palette split (Robert's screenshots: HIGform and
 * Depthform read as the same cream-and-teal design). HIGform is
 * the warm design — warm ivory ground, warm paper cards, teal
 * accent, warm hero. Depthform is the cool design — a deeper
 * cool steel-grey layered ground, neutral cool paper cards with
 * stronger shadow and edge, steel-blue accent, steel-sky hero.
 * Both documents prescribe matte paper white (neutral, never
 * cream) as the foundation, so the split is carried by ground
 * temperature and depth, accent hue, card material, and hero,
 * not by tinting the paper itself. HIGdroid and Retro values
 * are unchanged.
 */
object FgTokens {
    var dark: Boolean by mutableStateOf(false)

    /** Active skin value; see [FgSkin]. Set by the theme. */
    var skin: String by mutableStateOf(FgSkin.HIGDROID)

    val retro: Boolean get() = skin == FgSkin.RETRO
    val depthform: Boolean get() = skin == FgSkin.DEPTHFORM

    /**
     * HIGform flag, kept for the 1.1.0 call sites and tests. Reading
     * it reads [skin], so composition still tracks skin changes.
     */
    var higform: Boolean
        get() = skin == FgSkin.HIGFORM
        set(value) {
            skin = when {
                value -> FgSkin.HIGFORM
                skin == FgSkin.HIGFORM -> FgSkin.HIGDROID
                else -> skin
            }
        }

    var increaseContrast: Boolean by mutableStateOf(false)
    var reduceTransparency: Boolean by mutableStateOf(false)
    var reduceMotion: Boolean by mutableStateOf(false)
    var hapticsEnabled: Boolean by mutableStateOf(true)

    /** Radar CRT setting (Retro only in the UI; default on). */
    var crtEnabled: Boolean by mutableStateOf(true)

    val Background: Color
        get() = when {
            retro -> Color(0xFF0A1E5C)
            depthform && dark -> Color(0xFF000000)
            depthform -> Color(0xFFD9DEE2)
            higform && dark -> Color(0xFF171512)
            higform -> Color(0xFFF2EDE3)
            dark -> Color(0xFF1C1C1E)
            else -> Color(0xFFF2F2F7)
        }

    /** Lit top of the Depthform layered background; Background elsewhere. */
    val BackgroundTop: Color
        get() = when {
            depthform && dark -> Color(0xFF0B1014)
            depthform -> Color(0xFFEEF1F3)
            else -> Background
        }

    val Panel: Color
        get() = when {
            retro -> Color(0xFF14307E)
            depthform && dark -> Color(0xFF10161B)
            depthform -> Color(0xFFF4F6F7)
            higform && dark -> Color(0xFF24211C)
            higform -> Color(0xFFFDFBF6)
            dark -> Color(0xFF2C2C2E)
            else -> Color(0xFFFFFFFF)
        }

    /** Shaded foot of a Depthform raised surface; Panel elsewhere. */
    val PanelShade: Color
        get() = when {
            depthform && dark -> Color(0xFF080C0F)
            depthform -> Color(0xFFDDE3E7)
            else -> Panel
        }

    val PanelLight: Color
        get() = when {
            retro -> Color(0xFF1E3F9E)
            depthform && dark -> Color(0xFF1C262E)
            depthform -> Color(0xFFC9D3DA)
            higform && dark -> Color(0xFF332E26)
            higform -> Color(0xFFE8DFCE)
            dark -> Color(0xFF3A3A3C)
            else -> Color(0xFFE5E5EA)
        }

    val SystemFill: Color
        get() = when {
            retro -> Color(0xFF1E3F9E)
            dark -> Color(0x5C787880)
            else -> Color(0x33787880)
        }
    val SecondaryFill: Color
        get() = when {
            retro -> Color(0xFF1E3F9E)
            dark -> Color(0x52787880)
            else -> Color(0x29787880)
        }

    val Border: Color
        get() = when {
            retro -> Color(0xFF4A6AC9)
            increaseContrast -> Color(0xFF8E8E93)
            depthform && dark -> Color(0x40FFFFFF)
            depthform -> Color(0x38141C22)
            higform && dark -> Color(0x2EF2EDE3)
            higform -> Color(0x24332E26)
            dark -> Color(0x99545458)
            else -> Color(0x493C3C43)
        }

    /** Softened subject-tinted ink in HIGform; never deep black there. */
    val Label: Color
        get() = when {
            retro -> Color(0xFFFFFFFF)
            depthform && dark -> Color(0xFFF0F3F5)
            depthform -> Color(0xFF16191C)
            higform && dark -> Color(0xFFF2EEE6)
            higform -> Color(0xFF33302A)
            dark -> Color(0xFFFFFFFF)
            else -> Color(0xFF000000)
        }
    val SecondaryLabel: Color
        get() = when {
            retro -> Color.White.copy(alpha = 0.7f)
            increaseContrast && dark -> Color(0xFFEBEBF5)
            increaseContrast -> Color(0xFF3C3C43)
            depthform && dark -> Color(0xFFA5B2BA)
            depthform -> Color(0xFF4A545C)
            higform && dark -> Color(0xFFB4AB9C)
            higform -> Color(0xFF5F5A4E)
            dark -> Color(0x99EBEBF5)
            else -> Color(0x993C3C43)
        }
    val TertiaryLabel: Color
        get() = when {
            retro -> Color.White.copy(alpha = 0.5f)
            depthform && dark -> Color(0xFF6E7C85)
            depthform -> Color(0xFF7C8891)
            higform && dark -> Color(0xFF857C6E)
            higform -> Color(0xFF8A8272)
            dark -> Color(0x4DEBEBF5)
            else -> Color(0x4D3C3C43)
        }

    /**
     * The one accent doing active work: system blue (HIGdroid),
     * sky-teal (HIGform), steel sky (Depthform), broadcast yellow
     * (Retro).
     */
    val Accent: Color
        get() = when {
            retro -> Color(0xFFFFD600)
            depthform && dark -> Color(0xFF4FA8D8)
            depthform -> Color(0xFF0F5E8C)
            higform && dark -> Color(0xFF2FBFA9)
            higform -> Color(0xFF0A7C74)
            dark -> Color(0xFF0A84FF)
            else -> Color(0xFF007AFF)
        }

    /** Text/icon color on an [Accent] fill: navy on Retro yellow. */
    val OnAccent: Color
        get() = if (retro) Color(0xFF0A1E5C) else Color.White

    /** Retro ticker-bar blue; the ticker pill color elsewhere. */
    val TickerBlue: Color = Color(0xFF0D2B7A)

    val SystemGreen: Color get() = if (dark) Color(0xFF30D158) else Color(0xFF34C759)
    val SystemRed: Color get() = if (dark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    val SystemOrange: Color get() = if (dark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
    val SystemYellow: Color
        get() = when {
            retro -> Color(0xFFFFD600)
            dark -> Color(0xFFFFD60A)
            else -> Color(0xFFFFCC00)
        }
    val SystemTeal: Color get() = if (dark) Color(0xFF64D2FF) else Color(0xFF5AC8FA)

    /** Matte frost in HIGform/Depthform; Liquid Glass tint in HIGdroid. */
    val GlassSurface: Color
        get() = when {
            retro -> Color(0xFF14307E)
            depthform && dark -> Color(0xE610161B)
            depthform -> Color(0xE6F4F6F7)
            higform && dark -> Color(0xD924211C)
            higform -> Color(0xD9FDFBF6)
            dark -> Color(0xE62C2C2E)
            else -> Color(0xE6FFFFFF)
        }
    val Shadow: Color = Color(0xFF000000)

    // Material hero per skin: HIGform warm lit panel (1.1.0),
    // Depthform sky-lit paper over the layered ground. Retro's hero
    // is the flat panel with a yellow temperature; HIGdroid's is the
    // flat opaque card. Neither uses this gradient.
    val HeroGradient: List<Color>
        get() = when {
            depthform && dark -> listOf(
                Color(0xFF22333F), Color(0xFF16222B), Color(0xFF0C141A)
            )
            depthform -> listOf(
                Color(0xFFEAF2F7), Color(0xFFC9DCE8), Color(0xFFA9C6DA)
            )
            higform && dark -> listOf(
                Color(0xFF2E2A22), Color(0xFF24211C), Color(0xFF1A1712)
            )
            higform -> listOf(
                Color(0xFFFFF9E8), Color(0xFFF9E7BA), Color(0xFFF0D69C)
            )
            dark -> listOf(Color(0xFF2A2F3A), Color(0xFF1D2733), Color(0xFF141D28))
            else -> listOf(Color(0xFFFFF9E8), Color(0xFFF9E7BA), Color(0xFFF0D69C))
        }
    val HeroInk: Color
        get() = when {
            retro -> Color(0xFFFFD600)
            depthform && dark -> Color(0xFFEAF2F7)
            depthform -> Color(0xFF1E2E3A)
            dark -> Color(0xFFF4ECD9)
            else -> Color(0xFF4A4033)
        }
    val HeroSecondaryInk: Color
        get() = when {
            retro -> Color.White.copy(alpha = 0.7f)
            depthform && dark -> Color(0xFFA9BCC7)
            depthform -> Color(0xFF47606F)
            dark -> Color(0xFFC4BBA6)
            else -> Color(0xFF6E6250)
        }
}

/**
 * Radii per skin. HIGdroid/HIGform: concentric 12 inner, 16 grouped,
 * 20 cards. Retro: the broadcast 4/6/8dp set, pills squared to 6dp.
 * Depthform: rounded forms, 12/18/24.
 */
object FgShapes {
    val small: RoundedCornerShape
        get() = when {
            FgTokens.retro -> RoundedCornerShape(4.dp)
            else -> RoundedCornerShape(12.dp)
        }
    val medium: RoundedCornerShape
        get() = when {
            FgTokens.retro -> RoundedCornerShape(6.dp)
            FgTokens.depthform -> RoundedCornerShape(18.dp)
            else -> RoundedCornerShape(20.dp)
        }
    val large: RoundedCornerShape
        get() = when {
            FgTokens.retro -> RoundedCornerShape(8.dp)
            FgTokens.depthform -> RoundedCornerShape(24.dp)
            else -> RoundedCornerShape(20.dp)
        }
    val pill: RoundedCornerShape
        get() = if (FgTokens.retro) {
            RoundedCornerShape(6.dp)
        } else {
            RoundedCornerShape(percent = 50)
        }

    /**
     * Switch track and thumb (1.2.1): a true capsule with a round
     * white thumb in every skin, Retro included. Retro's squared
     * pill shape stays on bars, cards, and segmented controls; a
     * toggle reads as a toggle, not a broadcast panel.
     */
    val switchTrack: RoundedCornerShape = RoundedCornerShape(percent = 50)
    val switchThumb: RoundedCornerShape = RoundedCornerShape(percent = 50)

    fun materialShapes(): Shapes = Shapes(
        extraSmall = small,
        small = if (FgTokens.retro) medium else RoundedCornerShape(16.dp),
        medium = medium,
        large = large,
        extraLarge = medium
    )
}

/**
 * Opaque content card. Never glass — glass is the control layer
 * only. Retro: flat panel, 1dp border, no elevation or shadow.
 * Depthform: raised material — lit-to-shaded gradient, hairline
 * edge, soft shadow from the one top light. HIGdroid/HIGform:
 * secondary grouped background, hairline separator, subtle shadow,
 * exactly as 1.1.0.
 */
@Composable
fun FgCard(
    shape: Shape = FgShapes.medium,
    modifier: Modifier = Modifier,
    color: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    when {
        FgTokens.retro -> Surface(
            modifier = modifier,
            shape = shape,
            color = color ?: FgTokens.Panel,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, FgTokens.Border)
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
        FgTokens.depthform && color == null -> Box(
            modifier = modifier
                .shadow(elevation = 7.dp, shape = shape, clip = false)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(FgTokens.Panel, FgTokens.PanelShade)
                    )
                )
                .border(1.dp, FgTokens.Border, shape),
            contentAlignment = Alignment.Center
        ) { content() }
        else -> Surface(
            modifier = modifier,
            shape = shape,
            color = color ?: FgTokens.Panel,
            tonalElevation = 0.dp,
            shadowElevation = if (FgTokens.depthform) 7.dp else 0.5.dp,
            border = BorderStroke(
                if (FgTokens.depthform) 1.dp else 0.5.dp,
                FgTokens.Border
            )
        ) {
            Box(contentAlignment = Alignment.Center) { content() }
        }
    }
}
