# Frontglass Weather

Frontglass Weather 1.0.1 (versionCode 2, package `app.frontglass.weather`)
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
Open-Meteo. Radar uses MRMS composite reflectivity through the Iowa
Environmental Mesonet with Esri basemaps; satellite imagery uses NASA
GIBS. A Pirate Weather key supplied by the user enables true 1-minute
precipitation. The app has no account, sync, or telemetry. Internet
access is required because network weather is the core job.

## Settings and accessibility

Appearance can follow the system or stay light or dark. Settings also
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
