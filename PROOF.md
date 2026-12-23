# Frontglass Weather proof

Version 1.2.0, versionCode 7, package `app.frontglass.weather`.

## Stack mapping

| HIGdroid requirement | Frontglass implementation |
| --- | --- |
| Semantic light/dark tokens | `FgTokens` grouped background, panel, separator, label, secondary label, systemBlue accent |
| Opaque content | `FgCard` white / #2C2C2E cards, 20dp radius, hairline separator, subtle shadow |
| Liquid Glass chrome | Kyant0 backdrop 2.0.2 on header, tab capsule, and rail |
| Solid-frost fallback | API below 33, Reduce Transparency, or no backdrop |
| Type | Inter variable, HIG scale and tracking, sentence case, tabular numerals |
| Glyphs | Phosphor MIT paths where used, plus original SF-style stroke glyphs |
| Switches | 51x31dp iOS switches, systemGreen on, gray fill off, white thumb |
| Segmented controls | 38dp gray track, raised white selected thumb with shadow |
| Accessibility | Reduce Motion, Reduce Transparency, Increase Contrast, haptics toggle |
| Diagnostics | Settings, Diagnostics, Run all tests |
| Widgets | RemoteViews with semantic light/dark colors and simulated glass |
| Release guards | Unit tests, Robolectric MainActivity startup gate, DEX register guard |
| Designs (1.2.0) | Four skins over one structure, picker order HIGdroid / Depthform / HIGform / Retro; HIGdroid and HIGform token values unchanged from 1.1.0 |
| Depthform | Layered lit ground, raised matte-paper cards, sky-lit hero, steel-sky accent; dark is the OLED variant (true black, edge separation) |
| Retro | Flat navy broadcast palette pinned in light and dark, 1dp borders, 4/6/8dp radii, glass off, condensed OFL type, outlined icons with shimmer, rotating fact bar in the reserved ticker slot |
| CRT radar (Retro) | Aura radar tuning ported (scanlines, grille, tint, vignette, grain, fringe, 0.5dp softness, thresholded bloom), final stage over the 1.0.2 smoothing/palette chain, below chrome |
| Music sets | Smooth Jazz (Shane Ivers, CC BY 4.0, default; new set in 1.2.0, loudness-matched, 160 kbps) or Retro (ws4kp AI-generated tracks, MIT project), independent of skin |

## Named deviations and ceilings

- INTERNET permission is required. Network weather is the core job, so
  the local-only default does not apply to data fetching. There is no
  account, sync, or telemetry.
- Inter is not SF Pro. No Apple font files are bundled.
- Glyphs are not SF Symbols artwork. No Apple assets are bundled.
- Radar re-rendering (1.0.2) is a CPU shader chain in MapLibre's
  HTTP client plus the MRMS bitmap path: decode published source
  palettes to dBZ, edge-preserving smoothing, 5 dBZ contour
  banding, iOS system-colour palette. Ceilings: it cannot add
  detail beyond the source grid, per-tile processing can leave a
  faint seam at tile edges, and processed tiles cost CPU on first
  view (cached after; Diagnostics reports measured tile times).
- Condition glyphs are static in 1.0.3. Icon motion remains an open
  decision; static is the flagged default.
- Header, tab capsule, and rail use real backdrop glass.
  Radar and Air Quality segmented controls sit inside the recorded
  content layer, so they use solid frost with the same shape and
  metrics instead of sampling the same backdrop recursively.
- Widget glass is simulated. RemoteViews cannot refract the launcher
  wallpaper.
- Glass lens refraction needs API 33 or later. Below that, chrome uses
  solid frost.
- HIGdroid names a design language. It is not an Apple product, and
  the name needs a trademark check before broader commercial use.
- Immersive chrome (1.0.3) hides the Android status/navigation bars
  — a named deviation from HIGdroid's "Android owns status/nav
  bars" rule, ordered by Robert. Swipe reveals them temporarily;
  multi-window keeps them. The header battery indicator replaces
  the hidden system readout.
- Retro palette pinning (1.2.0): the broadcast palette ignores the
  light/dark appearance choice while Retro is active; the stored
  appearance is untouched and returns on leaving the skin. The
  radar basemap follows the pinned dark. Body copy stays sentence
  case (structure and copy are identical in every skin); headings,
  tab labels, and the ticker bar uppercase. The radar palette
  remains the 1.0.2 Apple palette in Retro, with the CRT as the
  final stage — no separate era palette.
- CRT filter (1.2.0) defaults on in Retro, is visible only there,
  and is held off by Reduce Transparency; grain stills under
  Reduce Motion. The pixel pass (two full-screen GPU blurs) needs
  API 31+ and re-renders when the map changes; below that only the
  mask draws. Chrome and legend sit above the filter and stay
  crisp, which is the label-legibility guard.
- Depthform deviations (1.2.0), named: immersive hidden system
  bars with header battery/music (owner direction), corner ticker
  pill behaviour, INTERNET core job, Inter type shared with the
  HIG skins (no per-app face yet), no Material You option, settings
  as one grouped scroll instead of a hub, widgets keep semantic
  colors in every skin. Depthform dark is the OLED variant; there
  is no separate OLED toggle. Shadows are Compose elevation from
  the one top light — an approximation of ray-traced light, not
  the thing itself.
- Music set independence (1.2.0): the Retro skin does not switch
  the music, and the Retro track set plays in any skin. The header
  toggle tint is the skin accent while playing (blue in HIGdroid,
  yellow in Retro), secondary when off.
- Ground-truth pollen stations (1.0.3) publish their own counts for
  public/media dissemination but carry no explicit open-data
  license; that ceiling is stated in the README. Coverage is two
  stations (St. Louis County MO, Canton OH); no station serves
  northern Kentucky, and the app says so instead of dressing a
  distant or modelled number as local.

## Parity kept

Five tabs in order: Forecast, Radar, Alerts with badge, Air Quality,
Settings. Forecast order, hero metrics, three widgets,
data sources, alerts, radar ranges, air quality, Sun & Moon, settings,
and in-app update check are carried over. The ticker
returned in 1.0.3 as a floating glass pill at Robert's direction
(superseding its 1.0.1 removal; the main widget still has no
ticker) and became a small bottom-right corner pill in 1.0.4,
popping one fact in at a time. The header battery follows the iOS
reference (label-colour fill, red at or below 20 percent, yellow
in Low Power — mapped to Android Battery Saver — and a cyan
charging sweep); the music toggle is present on every tab, Sun & Moon is a pushed screen, and the radar/regional
basemaps follow appearance. Map label type remains Esri's baked raster
reference type (see README ceilings).
