package com.example

import com.example.ui.widget.sentenceCase
import com.example.ui.widget.glyphSafe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Pure tests for the Build 5 glyph/caps rules. Coverage was verified
 * from both TTF cmaps (Inter Regular, Inter):
 * digits, degree, %, /, :, -, +, middot, parentheses, accented Latin,
 * micro sign, superscript 1/2/3, en/em dashes, ellipsis, bullet,
 * curly quotes, multiply and minus signs are present in BOTH faces
 * and pass through untouched. The one gap is subscript digits in
 * Inter, so those still fold to plain digits. Caps are
 * enforced by sentenceCase, since both faces have real lowercase.
 */
class GlyphSafeTest {

    @Test
    fun testGlyphSafe_microAndSuperscript3Survive() {
        // Both faces carry µ and ³ now; the app still writes UG/M3
        // (all-caps presentation), but nothing forces the rewrite.
        assertEquals("12.3 µg/m³", glyphSafe("12.3 µg/m³"))
    }

    @Test
    fun testGlyphSafe_superscriptsSurvive() {
        assertEquals("¹ ² ³", glyphSafe("¹ ² ³"))
    }

    @Test
    fun testGlyphSafe_subscriptsFold() {
        assertEquals("O3 Level", glyphSafe("O₃ Level"))
        assertEquals("H2O", glyphSafe("H₂O"))
        assertEquals("0123456789", glyphSafe("₀₁₂₃₄₅₆₇₈₉"))
    }

    @Test
    fun testGlyphSafe_middotSurvives() {
        assertEquals("Live now · 14:00", glyphSafe("Live now · 14:00"))
    }

    @Test
    fun testGlyphSafe_multiplyAndMinusSurvive() {
        assertEquals("2×2", glyphSafe("2×2"))
        assertEquals("5−3", glyphSafe("5−3"))
    }

    @Test
    fun testGlyphSafe_dashesAndEllipsisSurvive() {
        assertEquals("A—B–C…", glyphSafe("A—B–C…"))
    }

    @Test
    fun testGlyphSafe_noSubscriptRemains() {
        val result = glyphSafe("µg/m³ – — … · × − ¹²³ ₀₃")
        listOf('₀', '₁', '₂', '₃').forEach { ch ->
            assertFalse("U+${ch.code.toString(16).uppercase()} survived", result.contains(ch))
        }
        assertEquals("µg/m³ – — … · × − ¹²³ 03", result)
    }

    @Test
    fun testGlyphSafe_inkedCharsSurvive() {
        assertEquals("72°F", glyphSafe("72°F"))
        assertEquals("Cached • 5m ago", glyphSafe("Cached • 5m ago"))
        assertEquals("COULDN’T LOAD", glyphSafe("COULDN’T LOAD"))
        assertEquals("“QUOTED”", glyphSafe("“QUOTED”"))
        assertEquals("CAFÉ 25° 50% (1/2) +3 -2:30", glyphSafe("CAFÉ 25° 50% (1/2) +3 -2:30"))
    }

    @Test
    fun testSentenceCase_preservesCase() {
        assertEquals("Feels like 25°", sentenceCase("Feels like 25°"))
        assertEquals("Springfield, IL", sentenceCase("Springfield, IL"))
        assertEquals("12.3 µg/m³", sentenceCase("12.3 µg/m³"))
        assertEquals("", sentenceCase(""))
    }
}
