package com.example.data.pollen

/**
 * Registry of local ground-truth pollen + mold counting stations
 * (1.0.3, researched 2026-12-23).
 *
 * Inclusion rule: a public agency publishing its OWN measured
 * counts expressly for public/media dissemination, no prohibition
 * on reuse found, fetched at most once per cache TTL on-device,
 * always attributed, never archived or mirrored. No station here
 * carries an explicit open-data license; that ceiling is stated in
 * the README. The AAAAI National Allergy Bureau is deliberately
 * absent: it prohibits reuse without prior written consent.
 *
 * Researched and NOT included (2026-12-23): Houston Health
 * Department and Forsyth County NC publish real counts, but the
 * daily values sit in page elements that could not be verified as
 * parseable (Houston daily pages extract without the count table;
 * Forsyth's report is an image and pollen-only/seasonal).
 * Springfield-Greene County MO (automated-retrieval terms clause),
 * NC DEQ Raleigh (Power BI only), UT Tyler (PDF-only), Nebraska
 * Wesleyan and Children's Mercy Kansas City (written-permission
 * terms), Alaska AAIC/UAF (NAB-routed) are excluded until their
 * blockers clear. No live public station serves Cincinnati,
 * northern Kentucky, Louisville, Lexington, Indianapolis, or
 * Dayton (Dayton's agency stopped daily counting) — the nearest
 * registry station to Dry Ridge, KY is Canton, OH, about 225 mi.
 */
object PollenStations {
    val all: List<PollenStation> = listOf(
        PollenStation(
            id = "st-louis-county-mo",
            name = "St. Louis County Pollen and Mold Center",
            operator = "Saint Louis County Department of Public Health, Environmental Health Laboratories",
            cityState = "St. Louis, MO",
            lat = 38.63,
            lon = -90.20,
            sourceUrl = "https://pollenandmold.stlouisco.com/",
            kind = PollenSourceKind.ST_LOUIS_COUNTY,
            cadence = "Weekdays, updated by 11 a.m. Central",
            attribution = "Saint Louis County Pollen and Mold Center, Saint Louis County Department of Public Health",
            termsBasis = "County publishes the official area readings for other agencies and the media; no reuse prohibition found (checked 2026-12-23)."
        ),
        PollenStation(
            id = "canton-oh",
            name = "Canton City Public Health",
            operator = "Canton City Public Health, Laboratory/Air Quality Division",
            cityState = "Canton, OH",
            lat = 40.80,
            lon = -81.38,
            sourceUrl = "https://www.cantonohio.gov/2295/Daily-Spore-and-Pollen-Counts",
            kind = PollenSourceKind.CANTON_OHIO,
            cadence = "Weekday mornings in season (previous 24 hours)",
            attribution = "Canton City Public Health, Canton, Ohio",
            termsBasis = "City states counts are available through local media and allergists; dissemination is the stated purpose, no reuse prohibition found (checked 2026-12-23)."
        )
    )
}
