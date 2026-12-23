package com.example

import com.example.ui.home.dailyDayLabel
import com.example.ui.home.freshnessLabel
import com.example.ui.sunmoon.daylightSummary
import com.example.ui.sunmoon.orderedPhaseCells
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** 1.0.1 UI-fix helpers: human wording and chronological ordering. */
class Frontglass101UiTest {

    @Test
    fun daylightReadsInPlainWords() {
        assertEquals(
            "Daylight: 9 hr 26 min · same as yesterday",
            daylightSummary(9 * 60 + 26, 0)
        )
        assertEquals(
            "Daylight: 9 hr 27 min · 1 min longer than yesterday",
            daylightSummary(9 * 60 + 27, 1)
        )
        assertEquals(
            "Daylight: 9 hr 25 min · 1 min shorter than yesterday",
            daylightSummary(9 * 60 + 25, -1)
        )
        assertEquals(
            "Daylight: 10 hr 2 min · 3 min longer than yesterday",
            daylightSummary(10 * 60 + 2, 3)
        )
        assertEquals("Daylight: --", daylightSummary(null, 0))
    }

    @Test
    fun phasesRunChronologicallyFromToday() {
        // The reported case: Dec 23, Full Dec 24 first, then Last,
        // New, First — not the old fixed First/Full/Last/New order.
        val cells = orderedPhaseCells(
            firstQuarter = LocalDate.of(2027, 1, 15),
            full = LocalDate.of(2026, 12, 24),
            lastQuarter = LocalDate.of(2026, 12, 31),
            new = LocalDate.of(2027, 1, 7)
        )
        assertEquals(
            listOf("Full", "Last quarter", "New", "First quarter"),
            cells.map { it.label }
        )
        assertEquals(
            listOf(
                LocalDate.of(2026, 12, 24),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 7),
                LocalDate.of(2027, 1, 15)
            ),
            cells.map { it.date }
        )
    }

    @Test
    fun freshnessUsesWords() {
        assertEquals("Updated just now", freshnessLabel(0))
        assertEquals("Updated 16 min ago", freshnessLabel(16))
        assertEquals("Updated 1 hr ago", freshnessLabel(75))
        assertEquals("Updated 3 hr ago", freshnessLabel(190))
    }

    @Test
    fun dailyDayLabelHasSpaceAndNeverWraps() {
        // 2026-12-25 is a Friday; the label is weekday, space, day.
        assertEquals("Today", dailyDayLabel(0, LocalDate.of(2026, 12, 24)))
        assertEquals("Fri 25", dailyDayLabel(1, LocalDate.of(2026, 12, 25)))
        assertEquals("Thu 31", dailyDayLabel(7, LocalDate.of(2026, 12, 31)))
    }
}
