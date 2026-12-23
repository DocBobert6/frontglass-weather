package com.example

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertSeverity
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgSkin
import com.example.ui.designsystem.FgTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Semantic HIGdroid token tests (CI only; Compose is not on the pure classpath). */
class FrontglassTokensTest {

    @Test
    fun severityScale_oneColourAndLabelPerLevel() {
        FgTokens.skin = FgSkin.HIGDROID
        FgTokens.dark = false
        val expected = mapOf(
            AlertSeverity.Extreme to (Color(0xFFFF3B30) to "Extreme"),
            AlertSeverity.Severe to (Color(0xFFFF9500) to "Severe"),
            AlertSeverity.Moderate to (Color(0xFFFFCC00) to "Moderate"),
            AlertSeverity.Minor to (Color(0xFF007AFF) to "Advisory"),
            AlertSeverity.Unknown to (Color(0xFF5856D6) to "Statement")
        )
        val colours = mutableSetOf<Color>()
        for ((severity, want) in expected) {
            val got = FgColors.severityStyle(severity)
            assertEquals(want, got)
            assertTrue(colours.add(got.first))
        }
        assertEquals(5, colours.size)
    }

    @Test
    fun aqiScale_bandsMatchAirScreen() {
        FgTokens.skin = FgSkin.HIGDROID
        FgTokens.dark = false
        FgTokens.increaseContrast = false
        assertEquals(Color(0x993C3C43), FgColors.aqiColor(null))
        assertEquals(Color(0xFF34C759), FgColors.aqiColor(30))
        assertEquals(Color(0xFFFFCC00), FgColors.aqiColor(75))
        assertEquals(Color(0xFFFF9500), FgColors.aqiColor(125))
        assertEquals(Color(0xFFFF3B30), FgColors.aqiColor(175))
        assertEquals(Color(0xFFAF52DE), FgColors.aqiColor(250))
        assertEquals(Color(0xFF8E8E93), FgColors.aqiColor(400))
    }

    @Test
    fun shapes_concentricRadii() {
        FgTokens.skin = FgSkin.HIGDROID
        assertEquals(CornerSize(12.dp), FgShapes.small.topStart)
        assertEquals(CornerSize(20.dp), FgShapes.medium.topStart)
        assertEquals(CornerSize(20.dp), FgShapes.large.topStart)
        assertEquals(CornerSize(50), FgShapes.pill.topStart)
    }

    @Test
    fun semanticTokens_lightAndDark() {
        FgTokens.increaseContrast = false
        FgTokens.skin = FgSkin.HIGDROID
        FgTokens.dark = false
        assertEquals(Color(0xFFF2F2F7), FgTokens.Background)
        assertEquals(Color(0xFFFFFFFF), FgTokens.Panel)
        assertEquals(Color(0xFFE5E5EA), FgTokens.PanelLight)
        assertEquals(Color(0x493C3C43), FgTokens.Border)
        assertEquals(Color(0xFF000000), FgTokens.Label)
        assertEquals(Color(0xFF007AFF), FgTokens.Accent)
        assertEquals(Color(0xFF34C759), FgTokens.SystemGreen)
        assertEquals(Color(0xE6FFFFFF), FgTokens.GlassSurface)

        FgTokens.dark = true
        assertEquals(Color(0xFF1C1C1E), FgTokens.Background)
        assertEquals(Color(0xFF2C2C2E), FgTokens.Panel)
        assertEquals(Color(0xFF3A3A3C), FgTokens.PanelLight)
        assertEquals(Color(0x99545458), FgTokens.Border)
        assertEquals(Color(0xFFFFFFFF), FgTokens.Label)
        assertEquals(Color(0xFF0A84FF), FgTokens.Accent)
        assertEquals(Color(0xFF30D158), FgTokens.SystemGreen)
        assertEquals(Color(0xE62C2C2E), FgTokens.GlassSurface)
        FgTokens.dark = false
    }

    private fun luminance(c: Color): Double {
        fun lin(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }

    /** HIGform skin (warm palette 1.2.1): light is light, ink softened, accent teal. */
    @Test
    fun higformTokens_lightIsLightAndInkSoftened() {
        FgTokens.increaseContrast = false
        FgTokens.skin = FgSkin.HIGFORM
        FgTokens.dark = false
        assertEquals(Color(0xFFF2EDE3), FgTokens.Background)
        assertEquals(Color(0xFFFDFBF6), FgTokens.Panel)
        assertEquals(Color(0xFF33302A), FgTokens.Label)
        assertEquals(Color(0xFF0A7C74), FgTokens.Accent)
        assertEquals(Color(0xFF4A4033), FgTokens.HeroInk)
        // v1.1 lightness floors: raised >= ~0.75, ground >= ~0.65.
        assertTrue("raised surface must read light", luminance(FgTokens.Panel) >= 0.75)
        assertTrue("ground must read light", luminance(FgTokens.Background) >= 0.65)
        // v1.2: ink is softened, never deep black, still AA on panel.
        assertTrue(FgTokens.Label != Color.Black)
        assertTrue(FgTokens.HeroInk != Color.Black)
        val contrast = (luminance(FgTokens.Panel) + 0.05) / (luminance(FgTokens.Label) + 0.05)
        assertTrue("label contrast $contrast below AA", contrast >= 4.5)
        val heroContrast = (luminance(FgTokens.HeroGradient[1]) + 0.05) /
            (luminance(FgTokens.HeroInk) + 0.05)
        assertTrue("hero ink contrast $heroContrast below AA", heroContrast >= 4.5)

        FgTokens.dark = true
        assertEquals(Color(0xFF171512), FgTokens.Background)
        assertEquals(Color(0xFF24211C), FgTokens.Panel)
        assertEquals(Color(0xFF2FBFA9), FgTokens.Accent)
        assertEquals(Color(0xFFF4ECD9), FgTokens.HeroInk)
        FgTokens.dark = false
        FgTokens.skin = FgSkin.HIGDROID
    }
}
