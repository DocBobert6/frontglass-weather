package com.example.ui.radar.engine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.mapper.RadarFrame
import com.example.ui.designsystem.FgBars
import com.example.ui.designsystem.FgColors
import com.example.ui.designsystem.FgIcons
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgTokens
import com.example.ui.designsystem.GlassIconButton
import com.example.ui.designsystem.PillSegmentedControl
import com.example.ui.designsystem.glassSurface
import org.maplibre.android.maps.MapView

/**
 * Radar screen chrome (1.0.1 consolidation): the map gets the screen.
 * One top glass row — the layer segmented control plus a small Live /
 * Forecast chip — and one bottom glass scrubber card holding the range
 * choices, transport, legend, and source as quiet footnotes. The old
 * Composite/Live-now pills, second top segmented row, legend pill,
 * clear-air pill, source/cost pill ("First load 8.2 MB then cached"
 * dev copy), and the ticker are gone. The engine lives in
 * [RadarEngineController]; this file is chrome only.
 *
 * The slider pauses the loop while the user drags it (`onScrubStart`
 * on the first drag move, `onScrubEnd` when the drag finishes) and
 * resumes from the scrubbed frame on release. Status and unavailable
 * states say so in plain words inside the scrubber card, never a
 * silent freeze. Satellite is a single image: no legend, no transport,
 * just its status/source footnote card.
 */

/**
 * Compact bottom-card metrics (1.0.4, Robert: "the bottom radar
 * track bar can be more compact, covering less radar"). Pure
 * numbers so the card height and legend fit are unit-tested.
 * Before: 12dp vertical padding, 38dp segmented, 10dp row gaps,
 * and a legend that overflowed and stacked "Snow" vertically on
 * device, for roughly 204dp as photographed (166dp nominal).
 * After: about 138dp, every control still reachable — the pause
 * disc keeps its 44dp touch target.
 */
internal object RadarCardMetrics {
    const val verticalPaddingDp: Float = 8f
    const val horizontalPaddingDp: Float = 12f
    const val segmentedHeightDp: Float = 32f
    const val transportRowDp: Float = 44f
    const val legendRowDp: Float = 14f
    const val footnoteRowDp: Float = 14f
    const val rowGapDp: Float = 6f

    /** Estimated card height with segmented, transport, legend, footnote. */
    fun estimatedHeightDp(): Float =
        2 * verticalPaddingDp + segmentedHeightDp + transportRowDp +
            legendRowDp + footnoteRowDp + 3 * rowGapDp
}

/** Legend labels, ranges only; must match FgColors.RadarLegend. */
internal val RADAR_LEGEND_LABELS: List<String> =
    listOf("5\u201320", "20\u201335", "35\u201350", "50\u201365", "Snow")

/**
 * Estimated one-line legend width in dp: the "dBZ" caption plus
 * each chip (7dp) and label at a conservative 6.2dp per character
 * for 10sp Inter, 3dp chip-to-label gaps, and at least 6dp
 * between items.
 */
internal fun radarLegendEstimatedWidthDp(): Float {
    val charDp = 6.2f
    val captionDp = "dBZ".length * charDp
    val itemsDp = RADAR_LEGEND_LABELS.sumOf { label ->
        (7f + 3f + label.length * charDp).toDouble()
    }.toFloat()
    val gapsDp = RADAR_LEGEND_LABELS.size * 6f
    return captionDp + itemsDp + gapsDp
}

/** Legend row width available inside the card at [screenWidthDp]. */
internal fun radarLegendAvailableWidthDp(screenWidthDp: Float): Float =
    screenWidthDp - 32f - 2 * RadarCardMetrics.horizontalPaddingDp

/**
 * Layers the engine screen offers.
 */
enum class EngineLayer {
    Radar,
    SatelliteVis,
    SatelliteIr
}

/** Ranges the engine screen offers. */
enum class EngineRange {
    Live,
    Future6h,
    Future24h,
    Future48h
}

// The scrubber's custom thumb/track is an experimental Material3 API.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarEngineScreen(
    mapView: MapView,
    selectedLayer: EngineLayer,
    selectedRange: EngineRange,
    frames: List<RadarFrame>,
    currentFrameIndex: Int,
    isPlaying: Boolean,
    playEnabled: Boolean,
    statusText: String?,
    unavailableText: String?,
    sourceLabel: String?,
    endNote: String?,
    onSelectLayer: (EngineLayer) -> Unit,
    onSelectRange: (EngineRange) -> Unit,
    onPlayPause: () -> Unit,
    onRetry: () -> Unit,
    onScrubStart: () -> Unit,
    onScrubFrame: (Int) -> Unit,
    onScrubEnd: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSatellite = selectedLayer != EngineLayer.Radar
    val isForecastRange = !isSatellite && selectedRange != EngineRange.Live
    val frameCount = frames.size
    val safeFrameIndex = currentFrameIndex.coerceIn(0, (frameCount - 1).coerceAtLeast(0))
    val currentFrame = frames.getOrNull(safeFrameIndex)
    val emptyFrameLabel = when (selectedRange) {
        EngineRange.Live -> "Live now"
        EngineRange.Future6h -> "In 6h"
        EngineRange.Future24h -> "In 24h"
        EngineRange.Future48h -> "In 48h"
    }
    // The slider fires onValueChange on every drag move; the controller
    // needs exactly one start/end pair per drag.
    var scrubDragging by remember { mutableStateOf(false) }
    val sliderState = remember(frameCount) {
        SliderState(
            value = safeFrameIndex.toFloat(),
            steps = (frameCount - 2).coerceAtLeast(0),
            trackRange = 0f..(frameCount - 1).coerceAtLeast(1).toFloat()
        )
    }
    LaunchedEffect(safeFrameIndex, scrubDragging, sliderState) {
        if (!scrubDragging) {
            sliderState.value = safeFrameIndex.toFloat()
        }
    }

    // Retro CRT (1.2.0): final stage over the finished map — the
    // 1.0.2 smoothing/palette chain runs first in the tile pipeline,
    // then softness/bloom on the map layer and the mask overlay
    // above it, below the chrome so controls and legend stay crisp.
    // Active only in Retro with the setting on and Reduce
    // Transparency off; every other skin is the 1.1.0 radar.
    val crtActive = CrtFilter.isActive(
        skin = FgTokens.skin,
        settingEnabled = FgTokens.crtEnabled,
        reduceTransparency = FgTokens.reduceTransparency
    )

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxSize()
                .crtTubeSoftness(CrtFilter.RADAR_STRENGTH, crtActive)
        )
        if (crtActive) {
            CrtRadarOverlay(
                modifier = Modifier.fillMaxSize(),
                strength = CrtFilter.RADAR_STRENGTH,
                reduceMotion = FgTokens.reduceMotion
            )
        }

        // One top glass row: layer segmented + Live/Forecast chip.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PillSegmentedControl(
                options = listOf("Radar", "Visible", "Infrared"),
                selectedIndex = selectedLayer.ordinal,
                onSelect = { onSelectLayer(EngineLayer.entries[it]) },
                modifier = Modifier.weight(1f)
            )
            if (!isSatellite) {
                if (isForecastRange) {
                    GlassChip(text = "Forecast", dotColor = FgTokens.SystemOrange)
                } else {
                    GlassChip(text = "Live", dotColor = FgTokens.SystemGreen)
                }
            }
        }

        // Zoom +/-/recenter: 40dp glass circles.
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassIconButton(onClick = onZoomIn, size = 40.dp) {
                Icon(
                    FgIcons.Add,
                    contentDescription = "Zoom in",
                    tint = FgTokens.Label,
                    modifier = Modifier.size(20.dp)
                )
            }
            GlassIconButton(onClick = onZoomOut, size = 40.dp) {
                Icon(
                    FgIcons.Remove,
                    contentDescription = "Zoom out",
                    tint = FgTokens.Label,
                    modifier = Modifier.size(20.dp)
                )
            }
            GlassIconButton(onClick = onRecenter, size = 40.dp) {
                Icon(
                    FgIcons.MyLocation,
                    contentDescription = "Recenter",
                    tint = FgTokens.Label,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom glass scrubber card, clear of the tab capsule.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    // 4dp above the reserved ticker/capsule space:
                    // the corner ticker pill lives in that reserved
                    // slot below the card, never over it.
                    bottom = 4.dp + FgBars.contentBottomPadding()
                )
                .glassSurface(shape = FgShapes.medium)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (unavailableText != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = unavailableText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.SystemOrange,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .clip(FgShapes.pill)
                            .background(FgTokens.Accent, FgShapes.pill)
                            .clickable { onRetry() }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "Retry",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = FgTokens.OnAccent
                        )
                    }
                }
            }
            if (statusText != null) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = FgTokens.SecondaryLabel,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!isSatellite) {
                PillSegmentedControl(
                    options = listOf("Live", "In 6h", "In 24h", "In 48h"),
                    selectedIndex = selectedRange.ordinal,
                    onSelect = { onSelectRange(EngineRange.entries[it]) },
                    modifier = Modifier.fillMaxWidth(),
                    height = RadarCardMetrics.segmentedHeightDp.dp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 36dp visual disc inside a 44dp touch target:
                    // smaller on the map, still easy to hit.
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = playEnabled) { onPlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    if (playEnabled) {
                                        FgTokens.Accent
                                    } else {
                                        FgTokens.Accent.copy(alpha = 0.4f)
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) FgIcons.Pause else FgIcons.Play,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = FgTokens.OnAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = currentFrame?.label ?: emptyFrameLabel,
                        style = MaterialTheme.typography.bodySmall
                            .copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.Label,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(56.dp)
                    )
                    Slider(
                        state = sliderState,
                        onValueChange = {
                            sliderState.value = it
                            if (!scrubDragging) {
                                scrubDragging = true
                                onScrubStart()
                            }
                            onScrubFrame(it.toInt())
                        },
                        onValueChangeFinished = {
                            if (scrubDragging) {
                                scrubDragging = false
                                onScrubEnd()
                            }
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = FgTokens.Accent,
                            inactiveTrackColor = FgTokens.SecondaryFill
                        ),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .shadow(elevation = 3.dp, shape = CircleShape, clip = false)
                                    .background(color = Color.White, shape = CircleShape)
                                    .border(0.5.dp, FgTokens.Border, CircleShape)
                            )
                        },
                        track = { state ->
                            IosSliderTrack(
                                fraction = if (frameCount > 1) {
                                    state.value / (frameCount - 1)
                                } else {
                                    0f
                                },
                                frameCount = frameCount
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = frames.lastOrNull()?.label ?: "-",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = FgTokens.SecondaryLabel,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // dBZ legend as one quiet line inside the card.
                // Ranges only and softWrap off (1.0.4): the wordy
                // labels overflowed and stacked "Snow" letter by
                // letter on Robert's phone. Width model and labels
                // are unit-tested at 360dp and 411dp.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "dBZ",
                        style = MaterialTheme.typography.labelSmall
                            .copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = FgTokens.SecondaryLabel,
                        maxLines = 1,
                        softWrap = false
                    )
                    for ((label, color) in FgColors.RadarLegend) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = color,
                                shape = CircleShape,
                                modifier = Modifier.size(7.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = FgTokens.SecondaryLabel,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Source + note as one quiet footnote. No data-cost dev copy.
            val footnote = buildString {
                if (sourceLabel != null) append("Source: $sourceLabel")
                val note = when {
                    isSatellite -> null
                    isForecastRange -> endNote
                    else -> "Lightest echoes can be clear-air returns, not rain."
                }
                if (note != null) {
                    if (isNotEmpty()) append(" · ")
                    append(note)
                }
            }
            if (footnote.isNotEmpty()) {
                // 11sp footer; the clear-air caveat stays fully
                // readable (wraps to two lines on narrow screens
                // rather than ellipsizing away).
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall
                        .copy(fontSize = 11.sp, lineHeight = 14.sp),
                    color = FgTokens.SecondaryLabel,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Small glass status chip beside the layer segmented control. */
@Composable
private fun GlassChip(text: String, dotColor: Color) {
    Row(
        modifier = Modifier
            .height(38.dp)
            .glassSurface(shape = FgShapes.pill)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(color = dotColor, shape = CircleShape, modifier = Modifier.size(8.dp)) {}
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = FgTokens.Label,
            maxLines = 1
        )
    }
}

/**
 * iOS slider track: 4dp rounded track, accent fill to the thumb, and a
 * subtle tick at each frame position.
 */
@Composable
private fun IosSliderTrack(fraction: Float, frameCount: Int) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(FgShapes.pill)
                .background(FgTokens.SecondaryFill, FgShapes.pill)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(FgShapes.pill)
                .background(FgTokens.Accent, FgShapes.pill)
        )
        if (frameCount > 1) {
            for (i in 0 until frameCount) {
                val tickFraction = i.toFloat() / (frameCount - 1)
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth * tickFraction - 1.5.dp)
                        .size(3.dp)
                        .background(
                            FgTokens.SecondaryLabel.copy(alpha = 0.45f),
                            CircleShape
                        )
                )
            }
        }
    }
}
