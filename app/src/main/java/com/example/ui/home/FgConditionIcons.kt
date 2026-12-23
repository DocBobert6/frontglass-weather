package com.example.ui.home

import android.os.SystemClock
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.domain.model.WeatherCondition
import com.example.ui.designsystem.FgTokens
import kotlinx.coroutines.delay

/**
 * Flat condition glyphs in the iOS system palette (systemYellow sun,
 * systemGray cloud, systemBlue rain), drawn as original vectors.
 * Static by default — the icon-motion decision is still open, and
 * static is the flagged default for 1.0.0. Colors are baked into the
 * vectors, so call sites draw them with tint = Color.Unspecified.
 */

// Sun yellow, moon cream, cloud grey, cloud shade, rain blue,
// snowflake pale blue, wind pale slate, highlight pale yellow.
// HIGform (1.1.0): true subject color, no black anywhere — sun
// plainly yellow-orange, cloud soft white/gray, rain blue-gray.
// HIGdroid values are the 1.0.4 iOS system palette, unchanged.
// Getters, resolved when each glyph is built for the active skin.
// Retro (1.2.0): Aura's illustrated palette with the black outline.
// Depthform: lifelike subject color on the matte foundation — sun
// plainly yellow-orange, cloud matte paper white with a shaded
// underside, rain steel blue. HIGform/HIGdroid values unchanged.
private val FgSunYellow: Color get() = when {
    FgTokens.retro -> Color(0xFFFFC81E)
    FgTokens.depthform -> Color(0xFFF5A623)
    FgTokens.higform -> Color(0xFFFFC93C)
    else -> Color(0xFFFFCC00)
}
private val FgSunHighlight: Color get() = when {
    FgTokens.retro -> Color(0xFFFFE98A)
    FgTokens.depthform -> Color(0xFFFFE9B8)
    FgTokens.higform -> Color(0xFFFFF3B0)
    else -> Color(0xFFFFE680)
}
private val FgBoltYellow: Color get() = when {
    FgTokens.retro -> Color(0xFFFFD21F)
    FgTokens.depthform -> Color(0xFFF2B705)
    FgTokens.higform -> Color(0xFFF5A623)
    else -> Color(0xFFFFCC00)
}
private val FgMoonCream: Color get() = when {
    FgTokens.retro -> Color(0xFFFFF6C9)
    FgTokens.depthform -> Color(0xFFF0E3BC)
    FgTokens.higform -> Color(0xFFF2D98C)
    else -> Color(0xFFF2F2F7)
}
private val FgMoonCrater: Color get() = when {
    FgTokens.retro -> Color(0xFFD9C98A)
    FgTokens.depthform -> Color(0xFFD8C491)
    FgTokens.higform -> Color(0xFFDFB95E)
    else -> Color(0xFFC7C7CC)
}
private val FgCloudGrey: Color get() = when {
    FgTokens.retro -> Color(0xFFD7D7D7)
    FgTokens.depthform -> Color(0xFFF4F3EF)
    FgTokens.higform -> Color(0xFFF4F6F7)
    else -> Color(0xFF9DB2C8)
}
private val FgCloudShade: Color get() = when {
    FgTokens.retro -> Color(0xFFA9A9A9)
    FgTokens.depthform -> Color(0xFFB9C0C4)
    FgTokens.higform -> Color(0xFFC9D4D8)
    else -> Color(0xFF7E93AC)
}
private val FgRainBlue: Color get() = when {
    FgTokens.retro -> Color(0xFF2E7DE9)
    FgTokens.depthform -> Color(0xFF2E7FB8)
    FgTokens.higform -> Color(0xFF3F9FD8)
    else -> Color(0xFF007AFF)
}
private val FgSnowBlue: Color get() = when {
    FgTokens.retro -> Color(0xFFD6ECFF)
    FgTokens.depthform -> Color(0xFF9CC8E4)
    FgTokens.higform -> Color(0xFF7FC4E8)
    else -> Color(0xFF5AC8FA)
}
private val FgFogLine: Color get() = when {
    FgTokens.retro -> Color(0xFFC7D6E2)
    FgTokens.depthform -> Color(0xFF9AA6AB)
    FgTokens.higform -> Color(0xFF9FB2B5)
    else -> Color(0xFF8E8E93)
}
private val FgWindLine: Color get() = when {
    FgTokens.retro -> Color(0xFFB9CBD9)
    FgTokens.depthform -> Color(0xFF7E97A3)
    FgTokens.higform -> Color(0xFF7FA8B5)
    else -> Color(0xFF8E8E93)
}
/** Black outline in Retro only; transparent in every other skin. */
private val FgOutline: Color get() = if (FgTokens.retro) Color.Black else Color.Transparent

/**
 * Clear day: yellow disc with eight triangular rays and a pale
 * highlight ellipse — the emulator's sun. Rays are drawn first so the
 * disc covers their inner base chords; the highlight sits on top.
 */
val FgSunIcon: ImageVector get() = ImageVector.Builder(
    name = "FgSun",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgSunYellow),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.0f,
        strokeLineJoin = StrokeJoin.Round
    ) {
        // Eight triangular rays: inner radius 5.0 (inside the disc, so
        // the disc covers the base chords), tip radius 9.6.
        moveTo(17f, 10.5f)
        lineTo(21.6f, 12f)
        lineTo(17f, 13.5f)
        close()
        moveTo(16.6f, 9.52f)
        lineTo(18.79f, 5.21f)
        lineTo(14.48f, 7.4f)
        close()
        moveTo(13.5f, 7f)
        lineTo(12f, 2.4f)
        lineTo(10.5f, 7f)
        close()
        moveTo(9.52f, 7.4f)
        lineTo(5.21f, 5.21f)
        lineTo(7.4f, 9.52f)
        close()
        moveTo(7f, 13.5f)
        lineTo(2.4f, 12f)
        lineTo(7f, 10.5f)
        close()
        moveTo(7.4f, 14.48f)
        lineTo(5.21f, 18.79f)
        lineTo(9.52f, 16.6f)
        close()
        moveTo(10.5f, 17f)
        lineTo(12f, 21.6f)
        lineTo(13.5f, 17f)
        close()
        moveTo(14.48f, 16.6f)
        lineTo(18.79f, 18.79f)
        lineTo(16.6f, 14.48f)
        close()
    }
    path(
        fill = SolidColor(FgSunYellow),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.2f
    ) {
        // Sun disc, centre (12, 12), r 5.2.
        moveTo(12f, 6.8f)
        arcTo(5.2f, 5.2f, 0f, true, true, 12f, 17.2f)
        arcTo(5.2f, 5.2f, 0f, true, true, 12f, 6.8f)
        close()
    }
    path(fill = SolidColor(FgSunHighlight)) {
        // Pale highlight ellipse, top-left of the disc.
        moveTo(9.9f, 8.6f)
        arcTo(2.0f, 1.3f, 0f, true, true, 9.9f, 11.2f)
        arcTo(2.0f, 1.3f, 0f, true, true, 9.9f, 8.6f)
        close()
    }
}.build()

/**
 * Clear night: a full shaded moon disc with crater detail and three
 * small stars — never a bare crescent (the plan's device-gate line:
 * night shows moon + stars). The moon is a disc, not a crescent, so
 * clear night can never read as partly night.
 */
val FgMoonIcon: ImageVector get() = ImageVector.Builder(
    name = "FgMoon",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgMoonCream),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.2f
    ) {
        // Moon disc, centre (12, 12), r 6.3.
        moveTo(12f, 5.7f)
        arcTo(6.3f, 6.3f, 0f, true, true, 12f, 18.3f)
        arcTo(6.3f, 6.3f, 0f, true, true, 12f, 5.7f)
        close()
    }
    path(fill = SolidColor(FgMoonCrater)) {
        // Crater dots on the disc.
        moveTo(10f, 8.9f)
        arcTo(1.1f, 1.1f, 0f, true, true, 10f, 11.1f)
        arcTo(1.1f, 1.1f, 0f, true, true, 10f, 8.9f)
        close()
        moveTo(14.5f, 12.1f)
        arcTo(1.4f, 1.4f, 0f, true, true, 14.5f, 14.9f)
        arcTo(1.4f, 1.4f, 0f, true, true, 14.5f, 12.1f)
        close()
        moveTo(11f, 14.9f)
        arcTo(0.9f, 0.9f, 0f, true, true, 11f, 16.7f)
        arcTo(0.9f, 0.9f, 0f, true, true, 11f, 14.9f)
        close()
    }
    path(fill = SolidColor(FgSunHighlight)) {
        // Three four-point stars around the disc.
        moveTo(4.6f, 3.1f)
        lineTo(5.12f, 4.48f)
        lineTo(6.5f, 5.0f)
        lineTo(5.12f, 5.52f)
        lineTo(4.6f, 6.9f)
        lineTo(4.08f, 5.52f)
        lineTo(2.7f, 5.0f)
        lineTo(4.08f, 4.48f)
        close()
        moveTo(19.3f, 4.7f)
        lineTo(19.71f, 5.79f)
        lineTo(20.8f, 6.2f)
        lineTo(19.71f, 6.61f)
        lineTo(19.3f, 7.7f)
        lineTo(18.89f, 6.61f)
        lineTo(17.8f, 6.2f)
        lineTo(18.89f, 5.79f)
        close()
        moveTo(20f, 15.7f)
        lineTo(20.36f, 16.64f)
        lineTo(21.3f, 17f)
        lineTo(20.36f, 17.36f)
        lineTo(20f, 18.3f)
        lineTo(19.64f, 17.36f)
        lineTo(18.7f, 17f)
        lineTo(19.64f, 16.64f)
        close()
    }
}.build()

/**
 * Unknown at night: crescent + one large star — distinct from the plain
 * moon disc, so a missing condition never reads as a clear night (the
 * 0.4.3 distinction: the app's Unknown at night was NightsStay, and the
 * widget still is). The crescent is one EvenOdd path: the moon disc
 * with an offset disc cut out of its right side, so the inner curve is
 * a real outlined edge, not a painted-over hole.
 */
val FgNightsStayIcon: ImageVector get() = ImageVector.Builder(
    name = "FgNightsStay",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgMoonCream),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.2f,
        pathFillType = PathFillType.EvenOdd
    ) {
        // Outer disc, centre (11, 12), r 6.3 — same disc as the moon.
        moveTo(11f, 5.7f)
        arcTo(6.3f, 6.3f, 0f, true, true, 11f, 18.3f)
        arcTo(6.3f, 6.3f, 0f, true, true, 11f, 5.7f)
        close()
        // Cut-out disc, centre (16, 12), r 6.3 — carves the right side
        // out; the circles meet at (13.5, 6.2) and (13.5, 17.8), the
        // crescent's tips.
        moveTo(16f, 5.7f)
        arcTo(6.3f, 6.3f, 0f, true, true, 16f, 18.3f)
        arcTo(6.3f, 6.3f, 0f, true, true, 16f, 5.7f)
        close()
    }
    path(fill = SolidColor(FgSunHighlight)) {
        // One large four-point star, top-right.
        moveTo(19f, 2.8f)
        lineTo(19.6f, 4.9f)
        lineTo(21.7f, 5.5f)
        lineTo(19.6f, 6.1f)
        lineTo(19f, 8.2f)
        lineTo(18.4f, 6.1f)
        lineTo(16.3f, 5.5f)
        lineTo(18.4f, 4.9f)
        close()
    }
}.build()

/**
 * Partly cloudy, day: small rayed sun top-left + grey cloud
 * bottom-right. The sun is small but keeps its triangular rays, so the
 * glyph still reads as sun-behind-cloud, never as clear.
 */
val FgPartlyDayIcon: ImageVector get() = ImageVector.Builder(
    name = "FgPartlyDay",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgSunYellow),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.0f,
        strokeLineJoin = StrokeJoin.Round
    ) {
        // Small sun rays, centre (7.5, 7.5): inner r 3.6, tip r 6.0.
        moveTo(11.1f, 6.5f)
        lineTo(13.5f, 7.5f)
        lineTo(11.1f, 8.5f)
        close()
        moveTo(10.76f, 4.24f)
        lineTo(11.74f, 3.26f)
        lineTo(9.34f, 5.66f)
        close()
        moveTo(6.5f, 3.9f)
        lineTo(7.5f, 1.5f)
        lineTo(8.5f, 3.9f)
        close()
        moveTo(5.66f, 4.24f)
        lineTo(3.26f, 3.26f)
        lineTo(4.24f, 5.66f)
        close()
        moveTo(3.9f, 8.5f)
        lineTo(1.5f, 7.5f)
        lineTo(3.9f, 6.5f)
        close()
        moveTo(4.24f, 9.34f)
        lineTo(3.26f, 11.74f)
        lineTo(5.66f, 10.76f)
        close()
        moveTo(8.5f, 11.1f)
        lineTo(7.5f, 13.5f)
        lineTo(6.5f, 11.1f)
        close()
        moveTo(9.34f, 10.76f)
        lineTo(11.74f, 11.74f)
        lineTo(10.76f, 9.34f)
        close()
    }
    path(
        fill = SolidColor(FgSunYellow),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Small sun disc, centre (7.5, 7.5), r 3.0.
        moveTo(7.5f, 4.5f)
        arcTo(3f, 3f, 0f, true, true, 7.5f, 10.5f)
        arcTo(3f, 3f, 0f, true, true, 7.5f, 4.5f)
        close()
    }
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud, bottom-right: three discs + base (the widget's
        // ic_widget_partly geometry, so app and widget agree).
        moveTo(12f, 13.3f)
        arcTo(3.2f, 3.2f, 0f, true, true, 12f, 19.7f)
        arcTo(3.2f, 3.2f, 0f, true, true, 12f, 13.3f)
        close()
        moveTo(16.5f, 10.2f)
        arcTo(3.8f, 3.8f, 0f, true, true, 16.5f, 17.8f)
        arcTo(3.8f, 3.8f, 0f, true, true, 16.5f, 10.2f)
        close()
        moveTo(19.5f, 14.6f)
        arcTo(2.4f, 2.4f, 0f, true, true, 19.5f, 19.4f)
        arcTo(2.4f, 2.4f, 0f, true, true, 19.5f, 14.6f)
        close()
        moveTo(9f, 16f)
        lineTo(21f, 16f)
        lineTo(21f, 19.8f)
        lineTo(9f, 19.8f)
        close()
    }
}.build()

/**
 * Partly cloudy, night: crescent moon top-left + grey cloud
 * bottom-right, with one small star. The crescent is EvenOdd (two
 * discs), the cloud NonZero — separate paths, as before.
 */
val FgPartlyNightIcon: ImageVector get() = ImageVector.Builder(
    name = "FgPartlyNight",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(fill = SolidColor(FgMoonCream), pathFillType = PathFillType.EvenOdd) {
        // Crescent moon: outer disc (7.5, 7.5) r 4.2, cut by inner disc
        // (9.6, 6.4) r 3.6.
        moveTo(7.5f, 3.3f)
        arcTo(4.2f, 4.2f, 0f, true, true, 7.5f, 11.7f)
        arcTo(4.2f, 4.2f, 0f, true, true, 7.5f, 3.3f)
        close()
        moveTo(9.6f, 2.8f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9.6f, 10f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9.6f, 2.8f)
        close()
    }
    path(fill = SolidColor(FgSunHighlight)) {
        // One small star above the cloud.
        moveTo(13.5f, 3.1f)
        lineTo(13.87f, 4.13f)
        lineTo(14.9f, 4.5f)
        lineTo(13.87f, 4.87f)
        lineTo(13.5f, 5.9f)
        lineTo(13.13f, 4.87f)
        lineTo(12.1f, 4.5f)
        lineTo(13.13f, 4.13f)
        close()
    }
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud, bottom-right (same geometry as the day variant).
        moveTo(12f, 13.3f)
        arcTo(3.2f, 3.2f, 0f, true, true, 12f, 19.7f)
        arcTo(3.2f, 3.2f, 0f, true, true, 12f, 13.3f)
        close()
        moveTo(16.5f, 10.2f)
        arcTo(3.8f, 3.8f, 0f, true, true, 16.5f, 17.8f)
        arcTo(3.8f, 3.8f, 0f, true, true, 16.5f, 10.2f)
        close()
        moveTo(19.5f, 14.6f)
        arcTo(2.4f, 2.4f, 0f, true, true, 19.5f, 19.4f)
        arcTo(2.4f, 2.4f, 0f, true, true, 19.5f, 14.6f)
        close()
        moveTo(9f, 16f)
        lineTo(21f, 16f)
        lineTo(21f, 19.8f)
        lineTo(9f, 19.8f)
        close()
    }
}.build()

/**
 * Cloudy: one big grey cloud, three discs + base, with a darker shade
 * band along the bottom — the emulator's shaded cloud. The internal
 * arc strokes read as the Frontglass line shading.
 */
val FgCloudIcon: ImageVector get() = ImageVector.Builder(
    name = "FgCloud",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.2f
    ) {
        moveTo(9.5f, 11.7f)
        arcTo(3.8f, 3.8f, 0f, true, true, 9.5f, 19.3f)
        arcTo(3.8f, 3.8f, 0f, true, true, 9.5f, 11.7f)
        close()
        moveTo(14.5f, 8f)
        arcTo(4.5f, 4.5f, 0f, true, true, 14.5f, 17f)
        arcTo(4.5f, 4.5f, 0f, true, true, 14.5f, 8f)
        close()
        moveTo(18.5f, 13f)
        arcTo(3f, 3f, 0f, true, true, 18.5f, 19f)
        arcTo(3f, 3f, 0f, true, true, 18.5f, 13f)
        close()
        moveTo(6f, 15.5f)
        lineTo(21f, 15.5f)
        lineTo(21f, 19.5f)
        lineTo(6f, 19.5f)
        close()
    }
    path(fill = SolidColor(FgCloudShade)) {
        // Darker shade band along the cloud's bottom.
        moveTo(8f, 17.6f)
        quadTo(13.5f, 19.2f, 19.5f, 17.6f)
        lineTo(19.5f, 19.5f)
        lineTo(8f, 19.5f)
        close()
    }
}.build()

/**
 * Fog / haze: grey cloud shifted up + three horizontal ground lines
 * beneath — cloud + lines, never a plain overcast cloud.
 */
val FgFogIcon: ImageVector get() = ImageVector.Builder(
    name = "FgFog",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud, shifted up 3.5 from the plain cloud.
        moveTo(8f, 6.5f)
        arcTo(3.5f, 3.5f, 0f, true, true, 8f, 13.5f)
        arcTo(3.5f, 3.5f, 0f, true, true, 8f, 6.5f)
        close()
        moveTo(13.5f, 3.5f)
        arcTo(4.5f, 4.5f, 0f, true, true, 13.5f, 12.5f)
        arcTo(4.5f, 4.5f, 0f, true, true, 13.5f, 3.5f)
        close()
        moveTo(17.5f, 8f)
        arcTo(3f, 3f, 0f, true, true, 17.5f, 14f)
        arcTo(3f, 3f, 0f, true, true, 17.5f, 8f)
        close()
        moveTo(5f, 10.5f)
        lineTo(19f, 10.5f)
        lineTo(19f, 15f)
        lineTo(5f, 15f)
        close()
    }
    path(
        stroke = SolidColor(FgFogLine),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        // Three ground lines, shortening toward the bottom.
        moveTo(5f, 17.5f)
        lineTo(19f, 17.5f)
        moveTo(7f, 20f)
        lineTo(17f, 20f)
        moveTo(9f, 22.5f)
        lineTo(15f, 22.5f)
    }
}.build()

/**
 * Drizzle / rain / heavy rain: grey shaded cloud + three blue rain
 * streaks slanting down-left. One glyph for all three — the plan
 * groups them under the same artwork.
 */
val FgRainIcon: ImageVector get() = ImageVector.Builder(
    name = "FgRain",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud, shifted up so the streaks fit below.
        moveTo(9f, 10.9f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9f, 18.1f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9f, 10.9f)
        close()
        moveTo(14f, 7.7f)
        arcTo(4.3f, 4.3f, 0f, true, true, 14f, 16.3f)
        arcTo(4.3f, 4.3f, 0f, true, true, 14f, 7.7f)
        close()
        moveTo(18.5f, 12.1f)
        arcTo(2.9f, 2.9f, 0f, true, true, 18.5f, 17.9f)
        arcTo(2.9f, 2.9f, 0f, true, true, 18.5f, 12.1f)
        close()
        moveTo(5.8f, 14.5f)
        lineTo(21f, 14.5f)
        lineTo(21f, 18.3f)
        lineTo(5.8f, 18.3f)
        close()
    }
    path(fill = SolidColor(FgCloudShade)) {
        // Darker shade band along the cloud's bottom.
        moveTo(7.5f, 16.4f)
        quadTo(13.5f, 18f, 19.5f, 16.4f)
        lineTo(19.5f, 18.3f)
        lineTo(7.5f, 18.3f)
        close()
    }
    path(
        stroke = SolidColor(FgRainBlue),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        // Three blue rain streaks, slanting down-left.
        moveTo(8.5f, 19.8f)
        lineTo(7f, 22.8f)
        moveTo(12.8f, 19.8f)
        lineTo(11.3f, 22.8f)
        moveTo(17f, 19.8f)
        lineTo(15.5f, 22.8f)
    }
}.build()

/**
 * Thunderstorm: grey cloud + a yellow lightning bolt with a black
 * outline, flanked by two short blue rain streaks. The bolt flashes
 * static rain streaks fall with
 * it (rain offset).
 */
val FgThunderstormIcon: ImageVector get() = ImageVector.Builder(
    name = "FgThunderstorm",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud, smaller and higher so the bolt fits below.
        moveTo(9.5f, 9.5f)
        arcTo(3.5f, 3.5f, 0f, true, true, 9.5f, 16.5f)
        arcTo(3.5f, 3.5f, 0f, true, true, 9.5f, 9.5f)
        close()
        moveTo(14f, 6.3f)
        arcTo(4.2f, 4.2f, 0f, true, true, 14f, 14.7f)
        arcTo(4.2f, 4.2f, 0f, true, true, 14f, 6.3f)
        close()
        moveTo(18f, 10.7f)
        arcTo(2.8f, 2.8f, 0f, true, true, 18f, 16.3f)
        arcTo(2.8f, 2.8f, 0f, true, true, 18f, 10.7f)
        close()
        moveTo(6.5f, 13f)
        lineTo(20.5f, 13f)
        lineTo(20.5f, 17f)
        lineTo(6.5f, 17f)
        close()
    }
    path(
        stroke = SolidColor(FgRainBlue),
        strokeLineWidth = 1.6f,
        strokeLineCap = StrokeCap.Round
    ) {
        // Two short rain streaks flanking the bolt.
        moveTo(7.5f, 18.5f)
        lineTo(6.5f, 21.5f)
        moveTo(19.5f, 18.5f)
        lineTo(18.5f, 21.5f)
    }
    path(
        fill = SolidColor(FgBoltYellow),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.0f,
        strokeLineJoin = StrokeJoin.Round
    ) {
        // Lightning bolt, emerging from under the cloud.
        moveTo(14.8f, 15.5f)
        lineTo(11.2f, 20f)
        lineTo(13.4f, 20f)
        lineTo(12f, 23f)
        lineTo(16.8f, 17.8f)
        lineTo(14.6f, 17.8f)
        close()
    }
}.build()

/**
 * Snow / sleet / freezing rain: grey shaded cloud + three six-spoke
 * snowflakes below. A snowflake, never a raindrop.
 */
val FgSnowIcon: ImageVector get() = ImageVector.Builder(
    name = "FgSnow",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        fill = SolidColor(FgCloudGrey),
        stroke = SolidColor(FgOutline),
        strokeLineWidth = 1.1f
    ) {
        // Cloud (same geometry as the rain cloud).
        moveTo(9f, 10.9f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9f, 18.1f)
        arcTo(3.6f, 3.6f, 0f, true, true, 9f, 10.9f)
        close()
        moveTo(14f, 7.7f)
        arcTo(4.3f, 4.3f, 0f, true, true, 14f, 16.3f)
        arcTo(4.3f, 4.3f, 0f, true, true, 14f, 7.7f)
        close()
        moveTo(18.5f, 12.1f)
        arcTo(2.9f, 2.9f, 0f, true, true, 18.5f, 17.9f)
        arcTo(2.9f, 2.9f, 0f, true, true, 18.5f, 12.1f)
        close()
        moveTo(5.8f, 14.5f)
        lineTo(21f, 14.5f)
        lineTo(21f, 18.3f)
        lineTo(5.8f, 18.3f)
        close()
    }
    path(fill = SolidColor(FgCloudShade)) {
        // Darker shade band along the cloud's bottom.
        moveTo(7.5f, 16.4f)
        quadTo(13.5f, 18f, 19.5f, 16.4f)
        lineTo(19.5f, 18.3f)
        lineTo(7.5f, 18.3f)
        close()
    }
    path(
        stroke = SolidColor(FgSnowBlue),
        strokeLineWidth = 1.3f,
        strokeLineCap = StrokeCap.Round
    ) {
        // Three six-spoke snowflakes (three crossed lines each).
        moveTo(6.4f, 20.8f)
        lineTo(9.6f, 20.8f)
        moveTo(7.2f, 19.41f)
        lineTo(8.8f, 22.19f)
        moveTo(7.2f, 22.19f)
        lineTo(8.8f, 19.41f)
        moveTo(10.9f, 21.3f)
        lineTo(14.1f, 21.3f)
        moveTo(11.7f, 19.91f)
        lineTo(13.3f, 22.69f)
        moveTo(11.7f, 22.69f)
        lineTo(13.3f, 19.91f)
        moveTo(15.4f, 20.8f)
        lineTo(18.6f, 20.8f)
        moveTo(16.2f, 19.41f)
        lineTo(17.8f, 22.19f)
        moveTo(16.2f, 22.19f)
        lineTo(17.8f, 19.41f)
    }
}.build()

/**
 * Windy: three hand-drawn swoosh lines with curled ends — the
 * style-matched wind glyph (Material's Air is a set of straight
 * arrows; this one is drawn in the Frontglass line language).
 */
val FgWindIcon: ImageVector get() = ImageVector.Builder(
    name = "FgWind",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f
).apply {
    path(
        stroke = SolidColor(FgWindLine),
        strokeLineWidth = 1.7f,
        strokeLineCap = StrokeCap.Round
    ) {
        // Top line with a hook curling down at the right end.
        moveTo(3f, 8f)
        lineTo(15f, 8f)
        quadTo(20f, 8f, 20f, 11f)
        quadTo(20f, 14f, 17f, 14f)
        // Middle line, straight.
        moveTo(4f, 15.5f)
        lineTo(19f, 15.5f)
        // Bottom line with a hook curling down at the right end.
        moveTo(3f, 20f)
        lineTo(13f, 20f)
        quadTo(17f, 20f, 17f, 22.5f)
    }
}.build()

/** Static flat condition glyph for [condition]. */
@Composable
fun FgConditionIcon(
    condition: WeatherCondition,
    isDaytime: Boolean = true,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val icon = remember(condition, isDaytime, FgTokens.skin) {
        getWeatherIcon(condition, isDaytime)
    }
    // Retro shimmer (1.2.0): icon-local alpha/offset from Aura's
    // 2.4 s cycle. Other skins, and Reduce Motion, hold still.
    val shimmerActive = FgTokens.retro && !FgTokens.reduceMotion
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(shimmerActive) {
        if (shimmerActive) {
            val startMs = SystemClock.uptimeMillis()
            while (true) {
                elapsedMs = SystemClock.uptimeMillis() - startMs
                delay(RetroIconShimmer.millisUntilNextWake(elapsedMs).coerceAtLeast(1L))
            }
        } else {
            elapsedMs = 0L
        }
    }
    val density = LocalDensity.current
    val rainOffsetPx = if (shimmerActive && RetroIconShimmer.isRainFamily(condition)) {
        with(density) { RetroIconShimmer.rainOffsetDpAt(elapsedMs).dp.toPx() }
    } else {
        0f
    }
    // Optical-size normalization (1.0.3, Robert's 1.0.2 screenshot):
    // the sun's filled disc + rays fill their viewport and read much
    // larger than the cloud glyphs at the same box size, and the
    // partly glyph reads small with its sun riding high. Scale each
    // glyph inside its (unchanged) layout box so every condition sits
    // at the same optical size on a common centre line.
    val opticalScale = when (condition) {
        WeatherCondition.ClearDay, WeatherCondition.Unknown ->
            if (isDaytime) 0.84f else 0.92f
        WeatherCondition.ClearNight -> 0.92f
        WeatherCondition.PartlyCloudyDay, WeatherCondition.PartlyCloudyNight -> 1.06f
        else -> 1.0f
    }
    Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = Color.Unspecified,
        modifier = modifier.graphicsLayer {
            scaleX = opticalScale
            scaleY = opticalScale
            if (shimmerActive) {
                alpha = RetroIconShimmer.alphaAt(elapsedMs)
                translationY = rainOffsetPx
            }
        }
    )
}
