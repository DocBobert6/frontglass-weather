package com.example

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.music.MusicSet
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgSkin
import com.example.ui.designsystem.FgTokens
import com.example.ui.designsystem.RETRO_TICKER_PERIOD_MS
import com.example.ui.designsystem.TickerForm
import com.example.ui.designsystem.headerShowsBattery
import com.example.ui.designsystem.headerShowsMusicForSkin
import com.example.ui.designsystem.skinDiagnosticsLine
import com.example.ui.designsystem.tickerForm
import com.example.ui.home.RetroIconShimmer
import com.example.ui.radar.engine.CrtFilter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Four-skin tests (1.2.0): picker order and labels, per-skin
 * tokens, CRT gating, music sets, header/ticker matrix. Every test
 * resets the shared token state afterwards so order cannot leak.
 */
class FrontglassSkinsTest {

    @After
    fun resetTokens() {
        FgTokens.skin = FgSkin.HIGDROID
        FgTokens.dark = false
        FgTokens.increaseContrast = false
        FgTokens.reduceTransparency = false
        FgTokens.reduceMotion = false
        FgTokens.crtEnabled = true
    }

    @Test
    fun pickerOrderAndLabels_areRobertsOrder() {
        assertEquals(
            listOf("higdroid", "depthform", "higform", "retro"),
            FgSkin.ORDERED
        )
        assertEquals(
            listOf("HIGdroid", "Depthform", "HIGform", "Retro"),
            FgSkin.LABELS
        )
        // The fourth skin is named Retro, never anything longer.
        assertEquals("Retro", FgSkin.labelFor("retro"))
        assertEquals(3, FgSkin.indexOf("retro"))
        assertEquals(1, FgSkin.indexOf("depthform"))
    }

    @Test
    fun skinSelection_migrationPreservesAndNormalizes() {
        // 1.1.0 stored selections survive the upgrade.
        assertEquals("higdroid", FgSkin.normalize("higdroid"))
        assertEquals("higform", FgSkin.normalize("higform"))
        // No stored value (pre-skin upgrader) and unknown values
        // read as the default.
        assertEquals("higdroid", FgSkin.normalize(null))
        assertEquals("higdroid", FgSkin.normalize(""))
        assertEquals("higdroid", FgSkin.normalize("future-skin"))
    }

    @Test
    fun retroTokens_exactBroadcastPalette() {
        FgTokens.skin = FgSkin.RETRO
        FgTokens.dark = true
        assertEquals(Color(0xFF0A1E5C), FgTokens.Background)
        assertEquals(Color(0xFF14307E), FgTokens.Panel)
        assertEquals(Color(0xFF1E3F9E), FgTokens.PanelLight)
        assertEquals(Color(0xFF4A6AC9), FgTokens.Border)
        assertEquals(Color(0xFFFFD600), FgTokens.Accent)
        assertEquals(Color(0xFF0A1E5C), FgTokens.OnAccent)
        assertEquals(Color(0xFFFFFFFF), FgTokens.Label)
        assertEquals(Color(0xFF0D2B7A), FgTokens.TickerBlue)
        assertEquals(Color(0xFFFFD600), FgTokens.HeroInk)
        // Radii 4/6/8, pills squared.
        assertEquals(CornerSize(4.dp), FgShapes.small.topStart)
        assertEquals(CornerSize(6.dp), FgShapes.medium.topStart)
        assertEquals(CornerSize(8.dp), FgShapes.large.topStart)
        assertEquals(CornerSize(6.dp), FgShapes.pill.topStart)
        // Palette pinned: light appearance does not move it.
        FgTokens.dark = false
        assertEquals(Color(0xFF0A1E5C), FgTokens.Background)
        assertEquals(Color(0xFF14307E), FgTokens.Panel)
        assertEquals(Color(0xFFFFD600), FgTokens.Accent)
        assertEquals(Color(0xFFFFFFFF), FgTokens.Label)
    }

    @Test
    fun depthformTokens_matteLightAndOledDark() {
        FgTokens.skin = FgSkin.DEPTHFORM
        FgTokens.dark = false
        assertEquals(Color(0xFFE7E7E3), FgTokens.Background)
        assertEquals(Color(0xFFF7F6F3), FgTokens.Panel)
        assertEquals(Color(0xFF1A1D1F), FgTokens.Label)
        assertEquals(Color(0xFF146C94), FgTokens.Accent)
        assertEquals(CornerSize(18.dp), FgShapes.medium.topStart)
        assertEquals(CornerSize(24.dp), FgShapes.large.topStart)
        // Light is genuinely light (matte paper, not a dimmer).
        assertTrue(luminance(FgTokens.Panel) >= 0.75)
        assertTrue(luminance(FgTokens.Background) >= 0.65)
        val contrast = (luminance(FgTokens.Panel) + 0.05) /
            (luminance(FgTokens.Label) + 0.05)
        assertTrue("label contrast $contrast below AA", contrast >= 4.5)

        FgTokens.dark = true
        // Dark is the OLED variant: true black, stepped surfaces.
        assertEquals(Color(0xFF000000), FgTokens.Background)
        assertEquals(Color(0xFF121518), FgTokens.Panel)
        assertEquals(Color(0xFF1E2328), FgTokens.PanelLight)
        assertEquals(Color(0xFFF2F2EF), FgTokens.Label)
        assertEquals(Color(0xFF57B8DE), FgTokens.Accent)
    }

    @Test
    fun higdroidAndHigformTokens_unchangedFrom110() {
        FgTokens.skin = FgSkin.HIGDROID
        FgTokens.dark = false
        assertEquals(Color(0xFFF2F2F7), FgTokens.Background)
        assertEquals(Color(0xFFFFFFFF), FgTokens.Panel)
        assertEquals(Color(0xFF007AFF), FgTokens.Accent)
        assertEquals(Color.White, FgTokens.OnAccent)
        assertEquals(CornerSize(20.dp), FgShapes.medium.topStart)
        assertEquals(CornerSize(50), FgShapes.pill.topStart)
        FgTokens.dark = true
        assertEquals(Color(0xFF1C1C1E), FgTokens.Background)
        assertEquals(Color(0xFF0A84FF), FgTokens.Accent)

        FgTokens.skin = FgSkin.HIGFORM
        FgTokens.dark = false
        assertEquals(Color(0xFFE7EFEA), FgTokens.Background)
        assertEquals(Color(0xFF0E6E8C), FgTokens.Accent)
        FgTokens.dark = true
        assertEquals(Color(0xFF0D1417), FgTokens.Background)
        assertEquals(Color(0xFF3FB6D9), FgTokens.Accent)
    }

    @Test
    fun crtGating_retroOnlyDefaultOn() {
        assertTrue(CrtFilter.DEFAULT_ENABLED)
        assertTrue(CrtFilter.isActive("retro", settingEnabled = true, reduceTransparency = false))
        assertFalse(CrtFilter.isActive("retro", settingEnabled = false, reduceTransparency = false))
        assertFalse(CrtFilter.isActive("retro", settingEnabled = true, reduceTransparency = true))
        for (skin in listOf("higdroid", "depthform", "higform")) {
            assertFalse(
                "$skin radar must stay the 1.1.0 radar",
                CrtFilter.isActive(skin, settingEnabled = true, reduceTransparency = false)
            )
        }
        // Aura's radar tuning, pinned.
        val r = CrtFilter.RADAR_STRENGTH
        assertEquals(0.10f, r.scanlineAlpha, 0.0001f)
        assertEquals(0.03f, r.grilleAlpha, 0.0001f)
        assertEquals(0.03f, r.tintAlpha, 0.0001f)
        assertEquals(0.28f, r.vignetteEdgeAlpha, 0.0001f)
        assertEquals(0.5f, r.blurRadiusDp, 0.0001f)
        assertEquals(0.10f, r.glowAlpha, 0.0001f)
        assertTrue(CrtFilter.isValid())
        // Bloom never touches dark navy; white halos softly.
        assertEquals(0f, CrtFilter.bloomContribution(0.08f), 0.0001f)
        assertTrue(CrtFilter.bloomContribution(1f) in 0.10f..0.16f)
        assertFalse(CrtFilter.softnessAvailable(30))
        assertTrue(CrtFilter.softnessAvailable(31))
    }

    @Test
    fun musicSets_defaultJazzRetroOptional() {
        assertEquals(listOf("Smooth Jazz", "Retro"), MusicSet.LABELS)
        assertEquals("smooth_jazz", MusicSet.normalize(null))
        assertEquals("smooth_jazz", MusicSet.normalize("unknown"))
        assertEquals("retro", MusicSet.normalize("retro"))
        assertEquals("Smooth Jazz", MusicSet.labelFor(null))
        assertEquals("Retro", MusicSet.labelFor("retro"))
        // Each set bundles four distinct tracks; the sets do not
        // overlap, and unknown values fall back to Smooth Jazz.
        // (Attribution for every bundled track: licenses/MUSIC.md
        // and Settings, Data sources & attribution.)
        val jazz = com.example.music.BackgroundMusicPlayer.SMOOTH_JAZZ_TRACKS
        val retro = com.example.music.BackgroundMusicPlayer.RETRO_TRACKS
        assertEquals(4, jazz.size)
        assertEquals(4, jazz.toSet().size)
        assertEquals(4, retro.size)
        assertEquals(4, retro.toSet().size)
        assertTrue(jazz.intersect(retro.toSet()).isEmpty())
        assertEquals(jazz, com.example.music.BackgroundMusicPlayer.tracksFor("smooth_jazz"))
        assertEquals(jazz, com.example.music.BackgroundMusicPlayer.tracksFor("unknown"))
        assertEquals(retro, com.example.music.BackgroundMusicPlayer.tracksFor("retro"))
    }

    @Test
    fun headerContents_everyTabEverySkin() {
        val tabs = listOf("Home", "Radar", "Alerts", "AirSky", "Settings")
        for (skin in FgSkin.ORDERED) {
            for (tab in tabs) {
                assertTrue(headerShowsMusicForSkin(tab, showSunMoon = false, skin = skin))
                assertTrue(headerShowsBattery(tab, showSunMoon = false, skin = skin))
            }
            assertTrue(headerShowsMusicForSkin("Home", showSunMoon = true, skin = skin))
            assertTrue(headerShowsBattery("Home", showSunMoon = true, skin = skin))
        }
    }

    @Test
    fun tickerForm_retroBarOthersPill() {
        assertEquals(TickerForm.RETRO_BAR, tickerForm("retro"))
        for (skin in listOf("higdroid", "depthform", "higform")) {
            assertEquals(TickerForm.CORNER_PILL, tickerForm(skin))
        }
        assertEquals(6_000L, RETRO_TICKER_PERIOD_MS)
    }

    @Test
    fun diagnosticsLine_namesSkinCrtAndMusic() {
        assertEquals(
            "Design Retro; CRT on; music Retro",
            skinDiagnosticsLine("retro", true, false, "Retro")
        )
        assertEquals(
            "Design Retro; CRT off; music Smooth Jazz",
            skinDiagnosticsLine("retro", false, false, "Smooth Jazz")
        )
        assertEquals(
            "Design Depthform; CRT n/a (Retro only); music Smooth Jazz",
            skinDiagnosticsLine("depthform", true, false, "Smooth Jazz")
        )
        assertTrue(
            skinDiagnosticsLine("retro", true, true, "Retro")
                .contains("Reduce Transparency")
        )
    }

    @Test
    fun retroShimmer_cycleShape() {
        assertEquals(2_400L, RetroIconShimmer.PERIOD_MS)
        assertEquals(RetroIconShimmer.DIM_ALPHA, RetroIconShimmer.alphaAt(0), 0.0001f)
        assertEquals(RetroIconShimmer.BRIGHT_ALPHA, RetroIconShimmer.alphaAt(1_200), 0.0001f)
        assertEquals(0f, RetroIconShimmer.rainOffsetDpAt(0), 0.0001f)
        assertEquals(
            RetroIconShimmer.RAIN_OFFSET_DP,
            RetroIconShimmer.rainOffsetDpAt(1_200),
            0.0001f
        )
        for (t in 0L..4_800L step 37) {
            val wake = RetroIconShimmer.millisUntilNextWake(t)
            assertTrue("wake $wake at $t", wake in 1..1_000)
        }
    }

    private fun luminance(c: Color): Double {
        fun lin(v: Float): Double {
            val d = v.toDouble()
            return if (d <= 0.03928) d / 12.92 else Math.pow((d + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(c.red) + 0.7152 * lin(c.green) + 0.0722 * lin(c.blue)
    }
}
