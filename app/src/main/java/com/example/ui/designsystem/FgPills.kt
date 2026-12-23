package com.example.ui.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertSeverity

/**
 * Floating-chrome metrics (mockup v6): header pill 52dp, 56dp tab
 * capsule, 16dp screen margins. The ticker returns in 1.0.3 as a
 * floating glass pill above the tab capsule (Robert's direction,
 * superseding the 1.0.1 removal); its space is always reserved in
 * the bottom content padding so no content row can hide under it —
 * the 1.0.0 ticker hid the hourly precip row, and that must not
 * repeat. System bars are hidden (immersive, 1.0.3), so no
 * navigation-bar inset is added. 1.2.1 (Robert's screenshots):
 * the capsule sits 14dp off the bottom edge in every skin, so
 * it floats clear of the screen corners — Retro's squared bar
 * most of all — and the header sits 2dp under the camera
 * cutout (8dp from the top edge on a device with no cutout).
 */
object FgBars {
    val barHeight: Dp = 56.dp
    val headerHeight: Dp = 52.dp
    val railWidth: Dp = 76.dp
    val tickerHeight: Dp = 36.dp
    val tickerGap: Dp = 8.dp
    val capsuleBottomMargin: Dp = 14.dp
    val headerTopMargin: Dp = 2.dp
    val headerTopMarginNoCutout: Dp = 8.dp

    /** Bottom clearance: capsule + gap + ticker pill + breathing room. */
    @Composable
    fun contentBottomPadding(): Dp =
        capsuleBottomMargin + barHeight + tickerGap + tickerHeight + 12.dp
}

/** One tab-capsule destination: 24dp glyph, 10sp label, selected glass pill + blue glyph. */
@Composable
fun NavPillItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    badgeCount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = FgMotion.spec { press },
        label = "navPress"
    )
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = FgMotion.spec { selection },
        label = "navIndicatorAlpha"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .selectable(
                selected = selected,
                onClick = {
                    if (FgTokens.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null
            )
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
    ) {
        val indicator = @Composable {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(width = 52.dp, height = 32.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 32.dp)
                        .graphicsLayer { alpha = indicatorAlpha }
                        .shadow(
                            elevation = if (FgTokens.retro) 0.dp else 3.dp,
                            shape = FgShapes.pill,
                            clip = false
                        )
                        .background(
                            color = when {
                                FgTokens.retro -> FgTokens.PanelLight
                                FgTokens.depthform -> FgTokens.Panel
                                FgTokens.dark -> FgTokens.PanelLight
                                FgTokens.higform -> FgTokens.Panel
                                else -> Color.White
                            },
                            shape = FgShapes.pill
                        )
                        .border(
                            if (FgTokens.retro) 1.dp else 0.5.dp,
                            FgTokens.Border,
                            FgShapes.pill
                        )
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) FgTokens.Accent else FgTokens.SecondaryLabel,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (badgeCount != null) {
            BadgedBox(
                badge = {
                    Badge(containerColor = FgColors.severityColor(AlertSeverity.Extreme)) {
                        Text("$badgeCount", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            ) { indicator() }
        } else {
            indicator()
        }
        Spacer(modifier = Modifier.height(1.dp))
        Text(
            text = if (FgTokens.retro) label.uppercase() else label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = if (selected) FgTokens.Accent else FgTokens.SecondaryLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Circular glass button (map buttons, place-row controls): 44dp visual, spring press. */
@Composable
fun GlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    size: Dp = 44.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = FgMotion.spec { press },
        label = "glassButtonPress"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .glassSurface(shape = CircleShape, tint = containerColor)
            .clip(CircleShape)
            .clickable(
                enabled = enabled,
                onClick = onClick,
                role = Role.Button,
                interactionSource = interactionSource,
                indication = null
            )
    ) { content() }
}

/**
 * iOS segmented control: grey track, raised white selected thumb with
 * shadow (dark: raised panel-light thumb), 13sp Medium labels. The
 * track keeps a glass fill so it stays legible over the radar map.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 38.dp
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .height(height)
            .glassSurface(
                shape = FgShapes.pill,
                tint = when {
                    FgTokens.retro -> FgTokens.Background
                    FgTokens.depthform && FgTokens.dark -> Color(0xD91C262E)
                    FgTokens.depthform -> Color(0xD9C9D3DA)
                    FgTokens.higform && FgTokens.dark -> Color(0xD9332E26)
                    FgTokens.higform -> Color(0xD9E8DFCE)
                    FgTokens.dark -> Color(0xD93A3A3C)
                    else -> Color(0xD9E5E5EA)
                }
            )
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .shadow(
                        elevation = if (selected && !FgTokens.retro) 3.dp else 0.dp,
                        shape = FgShapes.pill,
                        clip = false
                    )
                    .clip(FgShapes.pill)
                    .background(
                        if (selected) {
                            when {
                                FgTokens.retro -> FgTokens.Accent
                                FgTokens.depthform -> FgTokens.Panel
                                FgTokens.higform && FgTokens.dark -> FgTokens.PanelLight
                                FgTokens.higform -> FgTokens.Panel
                                FgTokens.dark -> Color(0xFF636366)
                                else -> Color.White
                            }
                        } else {
                            Color.Transparent
                        },
                        FgShapes.pill
                    )
                    .selectable(
                        selected = selected,
                        onClick = {
                            if (FgTokens.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(index)
                        },
                        role = Role.Tab,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    )
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = when {
                        selected && FgTokens.retro -> FgTokens.OnAccent
                        selected -> FgTokens.Label
                        else -> FgTokens.SecondaryLabel
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/** iOS switch: 51x31 capsule, gray fill off, round white thumb
 * in every skin (Retro included, 1.2.1). On is systemGreen in
 * HIGdroid; in HIGform, Depthform, and Retro the skin accent
 * does all active work, switch included. */
@Composable
fun IosSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = if (FgTokens.reduceMotion) spring(stiffness = 10000f) else spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "switchThumb"
    )
    Box(
        modifier = modifier
            .size(width = 51.dp, height = 31.dp)
            .clip(FgShapes.switchTrack)
            .background(
                when {
                    !checked -> FgTokens.SystemFill
                    FgTokens.higform || FgTokens.depthform || FgTokens.retro ->
                        FgTokens.Accent
                    else -> FgTokens.SystemGreen
                }
            )
            .toggleable(value = checked, role = Role.Switch) {
                if (FgTokens.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 2.dp)
                .size(27.dp)
                .shadow(elevation = 2.dp, shape = FgShapes.switchThumb, clip = false)
                .clip(FgShapes.switchThumb)
                .background(Color.White)
        )
    }
}

/**
 * The one section-title style (1.0.1): 13sp semibold uppercase
 * secondary, with an optional glyph. Grouped-list headers and in-card
 * titles both use it, so every section reads the same way.
 */
@Composable
fun FgSectionTitle(
    text: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FgTokens.SecondaryLabel,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp),
            fontWeight = FontWeight.SemiBold,
            color = when {
                FgTokens.retro -> FgTokens.Accent
                FgTokens.depthform -> FgTokens.Label
                else -> FgTokens.SecondaryLabel
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** Grouped-list section header, in the one section-title style. */
@Composable
fun FgSectionHeader(text: String, modifier: Modifier = Modifier) {
    FgSectionTitle(
        text = text,
        modifier = modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
    )
}
