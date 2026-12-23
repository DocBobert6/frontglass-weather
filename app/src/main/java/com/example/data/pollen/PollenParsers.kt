package com.example.data.pollen

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Parsers for station pages (1.0.3). Pure Kotlin over the fetched
 * HTML text; fixtures in GroundTruthPollenTest are captured from
 * the real pages (2026-12-23). A page that does not contain a
 * readable count returns null — the UI then says so honestly
 * instead of showing an invented number.
 */
object PollenParsers {

    fun parse(station: PollenStation, body: String): GroundTruthCount? =
        when (station.kind) {
            PollenSourceKind.ST_LOUIS_COUNTY -> parseStLouis(station, body)
            PollenSourceKind.CANTON_OHIO -> parseCanton(station, body)
        }

    /** Strip tags/entities so label regexes see plain text. */
    internal fun plainText(html: String): String =
        html
            .replace(Regex("(?is)<script.*?</script>"), " ")
            .replace(Regex("(?is)<style.*?</style>"), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun levelWord(word: String): CountLevel? = when (word.trim().lowercase(Locale.US)) {
        "absent", "none", "none observed" -> CountLevel.ABSENT
        "low" -> CountLevel.LOW
        "moderate", "medium" -> CountLevel.MODERATE
        "high", "heavy" -> CountLevel.HIGH
        "very high", "extremely heavy" -> CountLevel.VERY_HIGH
        else -> null
    }

    /**
     * St. Louis County homepage (verified 2026-12-23): "Report Date:
     * Wednesday, Dec 23, 2026", "Tree Count: Absent", "Grass Count:
     * Absent", "Weed Count: Absent", "Mold Count: Low". Level words
     * as published; no numeric count is invented from a level.
     */
    internal fun parseStLouis(station: PollenStation, body: String): GroundTruthCount? {
        val text = plainText(body)
        val dateMatch = Regex(
            """Report Date:\s*(?:[A-Za-z]+,\s*)?([A-Za-z]{3,9}\s+\d{1,2},\s*\d{4})"""
        ).find(text) ?: return null
        val date = parseLongDate(dateMatch.groupValues[1]) ?: return null
        fun level(label: String): CountLevel? =
            Regex("""$label Count:\s*(Very High|Absent|Low|Moderate|High)""", RegexOption.IGNORE_CASE)
                .find(text)?.let { levelWord(it.groupValues[1]) }
        val tree = level("Tree")
        val grass = level("Grass")
        val weed = level("Weed")
        val mold = level("Mold")
        if (tree == null && grass == null && weed == null && mold == null) return null
        return GroundTruthCount(
            stationId = station.id,
            countDate = date,
            treePerM3 = null,
            grassPerM3 = null,
            weedPerM3 = null,
            moldPerM3 = null,
            treeLevel = tree,
            grassLevel = grass,
            weedLevel = weed,
            moldLevel = mold
        )
    }

    /**
     * Canton City Public Health (verified 2026-10-16 report):
     * "Reporting date: 2026-10-16", "Grass - 0 | Tree - 0 | Weed - 3
     * | Mold - 5320", species present per column, mold species with
     * counts in parentheses. Counts are grains/spores per m3.
     */
    internal fun parseCanton(station: PollenStation, body: String): GroundTruthCount? {
        val text = plainText(body)
        val dateMatch = Regex("""Reporting date:\s*(\d{4}-\d{2}-\d{2})""").find(text)
            ?: return null
        val date = runCatching { LocalDate.parse(dateMatch.groupValues[1]) }.getOrNull()
            ?: return null
        fun count(label: String): Int? =
            Regex("""$label\s*-\s*([\d,]+)""").find(text)
                ?.groupValues?.get(1)?.replace(",", "")?.toIntOrNull()
        val grass = count("Grass")
        val tree = count("Tree")
        val weed = count("Weed")
        val mold = count("Mold")
        if (grass == null && tree == null && weed == null && mold == null) return null
        // Mold species with counts, e.g. "Cladosporium (1740)
        // Alternaria (10) Unidentified Molds (3570)".
        val species = Regex("""([A-Z][A-Za-z/ ]+?)\s*\(([\d,]+)\)""")
            .findAll(text)
            .map { SpeciesCount(it.groupValues[1].trim(), it.groupValues[2].replace(",", "").toInt()) }
            .filter { it.name.length in 3..40 && !it.name.contains("Species") }
            .toList()
        return GroundTruthCount(
            stationId = station.id,
            countDate = date,
            treePerM3 = tree,
            grassPerM3 = grass,
            weedPerM3 = weed,
            moldPerM3 = mold,
            species = species
        )
    }

    private fun parseLongDate(value: String): LocalDate? {
        val normalized = value.replace(Regex("\\s+"), " ").trim()
        for (pattern in listOf("MMM d, yyyy", "MMMM d, yyyy")) {
            runCatching {
                return LocalDate.parse(
                    normalized,
                    DateTimeFormatter.ofPattern(pattern, Locale.US)
                )
            }
        }
        return null
    }
}
