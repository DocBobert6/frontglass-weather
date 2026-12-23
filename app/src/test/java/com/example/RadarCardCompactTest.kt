package com.example

import com.example.ui.designsystem.FgColors
import com.example.ui.radar.engine.RADAR_LEGEND_LABELS
import com.example.ui.radar.engine.RadarCardMetrics
import com.example.ui.radar.engine.radarLegendAvailableWidthDp
import com.example.ui.radar.engine.radarLegendEstimatedWidthDp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Compact radar bottom card (1.0.4, Robert: "the bottom radar track
 * bar can be more compact, covering less radar"). The 1.0.3 card was
 * about 166dp nominal and roughly 204dp as photographed, because the
 * wordy legend overflowed and stacked "Snow" letter by letter. The
 * compact card estimates 138dp and the ranges-only legend fits one
 * line at 360dp and 411dp under a conservative width model.
 */
class RadarCardCompactTest {

    @Test
    fun legendLabelsAreRangesOnlyAndMatchChips() {
        assertEquals(
            listOf("5\u201320", "20\u201335", "35\u201350", "50\u201365", "Snow"),
            RADAR_LEGEND_LABELS
        )
        // The rendered chips carry exactly the tested labels.
        assertEquals(
            RADAR_LEGEND_LABELS,
            FgColors.RadarLegend.map { it.first }
        )
    }

    @Test
    fun legendFitsOneLineAt360And411() {
        val estimated = radarLegendEstimatedWidthDp()
        assertEquals(241.2f, estimated, 0.1f)
        assertEquals(304f, radarLegendAvailableWidthDp(360f), 0.01f)
        assertEquals(355f, radarLegendAvailableWidthDp(411f), 0.01f)
        assertTrue(
            "legend $estimated dp over 360dp card width",
            estimated <= radarLegendAvailableWidthDp(360f)
        )
        assertTrue(
            "legend $estimated dp over 411dp card width",
            estimated <= radarLegendAvailableWidthDp(411f)
        )
    }

    @Test
    fun cardHeightIsCompactButTouchTargetKept() {
        assertEquals(138f, RadarCardMetrics.estimatedHeightDp(), 0.01f)
        // Well under the 1.0.3 nominal 166dp (and the roughly 204dp
        // photographed with the stacked legend).
        assertTrue(RadarCardMetrics.estimatedHeightDp() < 166f)
        // The pause/play touch target stays 44dp.
        assertEquals(44f, RadarCardMetrics.transportRowDp, 0.01f)
        assertEquals(32f, RadarCardMetrics.segmentedHeightDp, 0.01f)
    }
}
