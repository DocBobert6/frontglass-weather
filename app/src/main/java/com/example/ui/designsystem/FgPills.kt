package com.example.ui.designsystem

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.ui.unit.dp
import com.example.domain.model.AlertSeverity

/**
 * Floating-chrome metrics (mockup v5): header pill 52dp, ticker pill
 * 40dp sitting 12dp above the 56dp tab capsule, 16dp screen margins.
 */
object FgBars {
    val barHeight: Dp = 56.dp
    val headerHeight: Dp = 52.dp
    val tickerHeight: Dp = 40.dp
    val railWidth: Dp = 76.dp

    /** Bottom clearance so scrolling content ends above the floating chrome. */
    @Composable
    fun contentBottomPadding(tickerVisible: Boolean = false): Dp {
        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        return barHeight + 12.dp + (if (tickerVisible) tickerHeight + 12.dp else 0.dp) + bottomInset
    }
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
                        .background(color = FgTokens.PanelLight, shape = FgShapes.pill)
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
            text = label,
            style = MaterialTheme.typography.labelSmall,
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
            .size(44.dp)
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
 * iOS segmented control in glass (radar layers, Air Quality / Sun & Moon):
 * 38dp track, raised selected thumb, 13sp Medium labels.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .height(38.dp)
            .glassSurface(shape = FgShapes.pill)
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
                    .clip(FgShapes.pill)
                    .background(if (selected) FgTokens.Panel else Color.Transparent, FgShapes.pill)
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
                    color = if (selected) FgTokens.Label else FgTokens.SecondaryLabel,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

/** iOS switch: 51x31 capsule, systemGreen on, gray fill off, white thumb. */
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
            .clip(FgShapes.pill)
            .background(if (checked) FgTokens.SystemGreen else FgTokens.SystemFill)
            .toggleable(value = checked, role = Role.Switch) {
                if (FgTokens.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(it)
            }
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 2.dp)
                .size(27.dp)
                .shadow(elevation = 2.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

/** Grouped-list section header: 13sp secondary, sentence case. */
@Composable
fun FgSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = FgTokens.SecondaryLabel,
        modifier = modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp)
    )
}
