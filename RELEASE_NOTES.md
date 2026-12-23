# Frontglass Weather 1.0.2

## Improvements

- Radar echoes are re-rendered on the device: the app recovers reflectivity from the source colours, smooths it with an edge-preserving filter sized to the source grid, and contours it in soft 5 dBZ bands, so forecast and live radar look smooth and sharp instead of blocky.
- New radar palette in iOS system colours — cyan and mint for the lightest echoes, then green, yellow, orange, red, pink, and purple for the strongest — in light and dark variants that match the basemap. The lightest echoes fade into the map instead of ending in a hard gray-blue edge, and snow-flagged echoes are pale blue-white. The legend chips show the exact rendered colours.
- Settings gains a Radar smoothing toggle (on by default) so the smoothing can be compared on the same frame; the new palette applies either way. Diagnostics now reports the radar render state and measured tile processing times.

## Bug fixes

- Various bug fixes and stability improvements.

## Maintenance

- General maintenance.
