# Frontglass Weather

Frontglass Weather 1.1.0 (versionCode 6, package `app.frontglass.weather`)
is an Android weather app with five tabs — Forecast, Radar, Alerts, Air
Quality, and Settings — three home-screen widgets, and light and dark
appearance. The release APK is arm64-only.

The design language is HIGdroid: Apple Human Interface Guidelines
implemented on Android. Content sits on opaque grouped cards; Liquid
Glass is reserved for floating chrome — the header pill, tab capsule,
wide-screen rail, radar segmented control, and map
buttons. Type is Inter variable with tabular numerals. Condition
glyphs are static flat artwork in the iOS system palette.

## Forecast

The Forecast tab keeps one order: place row, alert banner, hero,
Minute-Cast, 48-hour forecast, 14-day outlook, regional map, six detail
cards (Wind, Humidity, Pressure, Visibility, UV, Cloud), air-quality
summary, and Sun & Moon summary leading to detail. The hero is a flat
card with a centered 68dp condition glyph, 72sp temperature, condition,
feels-like and high/low, and freshness. A missing high or low stays
missing. Place chips, Current Location, + Place, and a labelled Refresh
sit above the hero. Sun & Moon opens as a pushed screen from its
summary; the Air Quality tab is air quality only.

## Data

Weather and alerts come from the National Weather Service and
Open-Meteo. Radar uses MRMS composite reflectivity, IEM NEXRAD, and
HRRR forecast reflectivity through the Iowa Environmental Mesonet
with Esri basemaps; satellite imagery uses NASA GIBS.

Radar echoes are re-rendered on the device. Each source publishes
its colours as a known reflectivity scale, so the app recovers the
reflectivity field from the tile colours, smooths it with an
edge-preserving filter sized to the source grid, contours it in
soft 5 dBZ bands, and recolours it in an iOS system-colour palette
(cyan and mint for the lightest echoes, green, yellow, orange,
red, pink, and purple for the strongest; snow-flagged echoes are
pale blue-white). The lightest echoes fade into the basemap. This
reconstructs a smooth field from the colours the source already
published; it does not add detail the source grid does not
contain, and cells are not moved. Settings, Radar smoothing turns
the smoothing and contouring off for comparison; the palette
applies either way. A Pirate Weather key supplied by the user enables true 1-minute
precipitation. The app has no account, sync, or telemetry. Internet
access is required because network weather is the core job.

## Local pollen and mold counts

The Air Quality tab shows measured pollen and mold counts from the
nearest local counting station that publishes its own data, when one
is within 75 miles of the selected place: the station name, distance,
and count date are always shown, and a weekend or holiday count is
labelled with its date, never as today's. The registry (researched
December 23, 2026) holds St. Louis County, Missouri (level words as
published) and Canton, Ohio (numeric counts with species). No live
public station serves Cincinnati, northern Kentucky, Louisville,
Lexington, Indianapolis, or Dayton — for those places the app says
no local measured count is available rather than showing a distant
or modelled number as local. Counts are fetched on the device at
most once per cache period and attributed to the operator; no
station carries an explicit open-data license, which is a stated
ceiling. The AAAAI National Allergy Bureau's counts are not used:
reuse requires its prior written consent. Modelled pollen from
Open-Meteo remains Europe-only. Settings can turn the lookup off.

## Immersive chrome and ticker

The Android status and navigation bars hide while the app is in use
(swipe from the edge reveals them temporarily); the header pill and
tab capsule use the freed space. This is a named deviation from
HIGdroid's "Android owns status/nav bars" rule, at the owner's
direction. The header carries the music toggle on every tab and a
battery indicator that replaces the hidden system readout: percent
beside an iOS-style battery whose fill is black in light mode and
white in dark, red at 20 percent or below, and yellow in Low Power
(Android Battery Saver). While charging the fill turns cyan with a
soft band of light sweeping through it; Reduce Motion keeps the
cyan fill static. A small ticker pill sits in the bottom-right
corner above the tab capsule, showing one fact at a time from the
loaded weather only (visibility, pressure, wind, dew point): it
pops in, holds, fades out, and the next fact follows. With Reduce
Motion it crossfades without the pop. Its space is always reserved
in the scroll padding, so content never hides under it. The main
widget has no ticker. The radar control card is compact so more of
the map stays visible, with a one-line dBZ legend.

## Settings and accessibility

Appearance can follow the system or stay light or dark, and the design
can be HIGdroid (the original) or HIGform, a warmer subject-colored
skin over the same screens. Settings also
include haptics, Reduce Motion, Reduce Transparency, and Increase
Contrast. Reduce Transparency turns glass chrome into solid frost.
Settings, Data sources & attribution carries the full source and
license credits, and Settings, Diagnostics runs one-tap on-device
checks without changing app data.

## Music

Four CC BY 4.0 tracks rotate at low volume while the app is open:
"Local Forecast - Elevator" and "Smooth Lovin" by Kevin MacLeod, and
"Smooth Jazz Night" and "Smooth Sailing" by Jason Shaw. Full credits
are in `licenses/MUSIC.md` and in the app.

## Widgets

Main, hourly, and radar widgets use semantic light and dark colors and
re-render to their placed size. Widget glass is simulated with frosted fill and
a hairline edge; RemoteViews cannot refract the launcher wallpaper.

## Ceilings

Inter is not SF Pro, and the glyphs are Phosphor or original artwork,
not SF Symbols. Radar and regional basemaps follow appearance (Esri
light/dark gray base and reference); map label type is baked into
Esri's raster reference tiles, so it is not Inter — a vector label
layer with glyph PBFs would need a place dataset and glyph hosting
this raster engine does not have. Glass refraction needs API 33 or later; below that, or
with Reduce Transparency on, chrome uses solid frost. Radar controls
inside the scrolling content use the same solid-frost treatment.
HIGdroid is a design-language name, not an Apple product or endorsement.

## License

The app code is MIT licensed; see `LICENSE`. Bundled font, icon, music,
and library notices are in `licenses/`. See `PROOF.md` for the stack
mapping and named deviations.
