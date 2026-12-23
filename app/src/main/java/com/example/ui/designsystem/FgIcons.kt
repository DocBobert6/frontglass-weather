package com.example.ui.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Frontglass glyphs: Phosphor (MIT, licenses/Phosphor-LICENSE.txt) where
 * its shape matches, otherwise original stroke paths drawn to SF-style
 * geometry (24-unit grid, ~1.8 stroke, round caps). No Material identity,
 * no unicode glyphs, no Apple assets. Phosphor/custom glyphs are not SF
 * Symbols artwork — see PROOF.md.
 */
private fun strokeIcon(name: String, vararg paths: Pair<String, Float>): ImageVector {
    val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    for ((pathData, width) in paths) {
        builder.addPath(
            pathData = PathParser().parsePathString(pathData).toNodes(),
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

private fun phosphorIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 256f, 256f)
        .addPath(PathParser().parsePathString(pathData).toNodes(), fill = SolidColor(Color.Black))
        .build()

object FgIcons {
    val Sun: ImageVector by lazy { strokeIcon("sun", "M12 8.2a3.8 3.8 0 1 0 0 7.6a3.8 3.8 0 1 0 0-7.6" to 1.8f, "M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M18.5 5.5l-1.7 1.7M7.2 16.8l-1.7 1.7" to 1.8f) }
    val Map: ImageVector by lazy { strokeIcon("map", "M9 4L3.5 6v14L9 18l6 2 5.5-2V4L15 6 9 4Z" to 1.7f, "M9 4v14M15 6v14" to 1.7f) }
    val Warning: ImageVector by lazy { strokeIcon("warning", "M12 4L2.8 20h18.4L12 4Z" to 1.7f, "M12 10v4.2M12 17.2h.01" to 2.0f) }
    val Air: ImageVector by lazy { strokeIcon("wind", "M3 8h9.5a2.8 2.8 0 1 0-2.8-2.8M2.5 12.5h14a2.8 2.8 0 1 1-2.8 2.8M3 17h6" to 1.8f) }
    val Settings: ImageVector by lazy { phosphorIcon("gear-six-regular", "M128,80a48,48,0,1,0,48,48A48.05,48.05,0,0,0,128,80Zm0,80a32,32,0,1,1,32-32A32,32,0,0,1,128,160Zm109.94-52.79a8,8,0,0,0-3.89-5.4l-29.83-17-.12-33.62a8,8,0,0,0-2.83-6.08,111.91,111.91,0,0,0-36.72-20.67,8,8,0,0,0-6.46.59L128,41.85,97.88,25a8,8,0,0,0-6.47-.6A112.1,112.1,0,0,0,54.73,45.15a8,8,0,0,0-2.83,6.07l-.15,33.65-29.83,17a8,8,0,0,0-3.89,5.4,106.47,106.47,0,0,0,0,41.56,8,8,0,0,0,3.89,5.4l29.83,17,.12,33.62a8,8,0,0,0,2.83,6.08,111.91,111.91,0,0,0,36.72,20.67,8,8,0,0,0,6.46-.59L128,214.15,158.12,231a7.91,7.91,0,0,0,3.9,1,8.09,8.09,0,0,0,2.57-.42,112.1,112.1,0,0,0,36.68-20.73,8,8,0,0,0,2.83-6.07l.15-33.65,29.83-17a8,8,0,0,0,3.89-5.4A106.47,106.47,0,0,0,237.94,107.21Zm-15,34.91-28.57,16.25a8,8,0,0,0-3,3c-.58,1-1.19,2.06-1.81,3.06a7.94,7.94,0,0,0-1.22,4.21l-.15,32.25a95.89,95.89,0,0,1-25.37,14.3L134,199.13a8,8,0,0,0-3.91-1h-.19c-1.21,0-2.43,0-3.64,0a8.08,8.08,0,0,0-4.1,1l-28.84,16.1A96,96,0,0,1,67.88,201l-.11-32.2a8,8,0,0,0-1.22-4.22c-.62-1-1.23-2-1.8-3.06a8.09,8.09,0,0,0-3-3.06l-28.6-16.29a90.49,90.49,0,0,1,0-28.26L61.67,97.63a8,8,0,0,0,3-3c.58-1,1.19-2.06,1.81-3.06a7.94,7.94,0,0,0,1.22-4.21l.15-32.25a95.89,95.89,0,0,1,25.37-14.3L122,56.87a8,8,0,0,0,4.1,1c1.21,0,2.43,0,3.64,0a8.08,8.08,0,0,0,4.1-1l28.84-16.1A96,96,0,0,1,188.12,55l.11,32.2a8,8,0,0,0,1.22,4.22c.62,1,1.23,2,1.8,3.06a8.09,8.09,0,0,0,3,3.06l28.6,16.29A90.49,90.49,0,0,1,222.9,142.12Z") }
    val MusicNote: ImageVector by lazy { strokeIcon("music-note", "M9 18.5V6l10-2v11.5" to 1.8f, "M6.2 15.7a2.8 2.8 0 1 0 0 5.6a2.8 2.8 0 1 0 0-5.6M16.2 12.7a2.8 2.8 0 1 0 0 5.6a2.8 2.8 0 1 0 0-5.6" to 1.8f) }
    val MusicOff: ImageVector by lazy { strokeIcon("music-off", "M9 18.5V6l10-2v11.5" to 1.8f, "M6.2 15.7a2.8 2.8 0 1 0 0 5.6a2.8 2.8 0 1 0 0-5.6" to 1.8f, "M4 4l16 16" to 1.8f) }
    val Bolt: ImageVector by lazy { strokeIcon("bolt", "M13 2.5L4.5 13.5H11L9.8 21.5L19 10h-6.5L13 2.5Z" to 1.7f) }
    val Add: ImageVector by lazy { strokeIcon("plus", "M12 5v14M5 12h14" to 1.9f) }
    val Remove: ImageVector by lazy { strokeIcon("minus", "M5 12h14" to 1.9f) }
    val Check: ImageVector by lazy { strokeIcon("check", "M4.5 12.5l5 5L19.5 6.5" to 2.0f) }
    val CheckCircle: ImageVector by lazy { phosphorIcon("check-circle-regular", "M173.66,98.34a8,8,0,0,1,0,11.32l-56,56a8,8,0,0,1-11.32,0l-24-24a8,8,0,0,1,11.32-11.32L112,148.69l50.34-50.35A8,8,0,0,1,173.66,98.34ZM232,128A104,104,0,1,1,128,24,104.11,104.11,0,0,1,232,128Zm-16,0a88,88,0,1,0-88,88A88.1,88.1,0,0,0,216,128Z") }
    val ChevronDown: ImageVector by lazy { strokeIcon("chevron-down", "M4.2 9.2L12 16.4l7.8-7.2" to 2.0f) }
    val ChevronUp: ImageVector by lazy { strokeIcon("chevron-up", "M4.2 14.8L12 7.6l7.8 7.2" to 2.0f) }
    val ChevronRight: ImageVector by lazy { strokeIcon("chevron-right", "M9.2 4.2L16.4 12l-7.2 7.8" to 2.0f) }
    val ChevronLeft: ImageVector by lazy { strokeIcon("chevron-left", "M14.8 4.2L7.6 12l7.2 7.8" to 2.0f) }
    val Clock: ImageVector by lazy { strokeIcon("clock", "M12 3.2a8.8 8.8 0 1 0 0 17.6a8.8 8.8 0 1 0 0-17.6" to 1.7f, "M12 7.5V12l3 2" to 1.8f) }
    val ArrowDropDown: ImageVector get() = ChevronDown
    val ArrowUpward: ImageVector by lazy { strokeIcon("arrow-up", "M12 19V5M5.5 11.5L12 5l6.5 6.5" to 1.9f) }
    val Cloud: ImageVector by lazy { strokeIcon("cloud", "M7 18.5h10.2a4 4 0 0 0 .8-7.9A6 6 0 0 0 6.4 12 3.6 3.6 0 0 0 7 18.5Z" to 1.7f) }
    val Compress: ImageVector by lazy { strokeIcon("compress", "M9 4v5H4M15 4v5h5M9 20v-5H4M15 20v-5h5" to 1.8f) }
    val Delete: ImageVector by lazy { phosphorIcon("trash-regular", "M216,48H176V40a24,24,0,0,0-24-24H104A24,24,0,0,0,80,40v8H40a8,8,0,0,0,0,16h8V208a16,16,0,0,0,16,16H192a16,16,0,0,0,16-16V64h8a8,8,0,0,0,0-16ZM96,40a8,8,0,0,1,8-8h48a8,8,0,0,1,8,8v8H96Zm96,168H64V64H192ZM112,104v64a8,8,0,0,1-16,0V104a8,8,0,0,1,16,0Zm48,0v64a8,8,0,0,1-16,0V104a8,8,0,0,1,16,0Z") }
    val Info: ImageVector by lazy { strokeIcon("info", "M3.2 12a8.8 8.8 0 1 0 17.6 0a8.8 8.8 0 1 0-17.6 0" to 1.6f, "M12 11v5.2M12 7.8h.01" to 2.0f) }
    val Key: ImageVector by lazy { strokeIcon("key", "M14.5 5.5a5 5 0 1 0 5 5" to 1.8f, "M13 11L4 20M7.5 16.5l3 3M10.5 13.5l2.5 2.5" to 1.8f) }
    val Location: ImageVector by lazy { strokeIcon("location", "M12 21s-6.5-5.4-6.5-10.4a6.5 6.5 0 1 1 13 0C18.5 15.6 12 21 12 21Z" to 1.7f, "M12 8.2a2.4 2.4 0 1 0 0 4.8a2.4 2.4 0 1 0 0-4.8" to 1.7f) }
    val MyLocation: ImageVector by lazy { strokeIcon("my-location", "M12 8.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7" to 1.8f, "M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3" to 1.8f, "M12 11.2h.01" to 2.6f) }
    val Moon: ImageVector by lazy { strokeIcon("moon", "M20 14.5A8.5 8.5 0 1 1 9.5 4a7 7 0 0 0 10.5 10.5Z" to 1.7f) }
    val Drop: ImageVector by lazy { strokeIcon("drop", "M12 3.5s6 6.8 6 11a6 6 0 1 1-12 0c0-4.2 6-11 6-11Z" to 1.7f) }
    val Pause: ImageVector by lazy { strokeIcon("pause", "M8.5 5v14M15.5 5v14" to 2.4f) }
    val Play: ImageVector by lazy { strokeIcon("play", "M8 5.5v13l11-6.5-11-6.5Z" to 1.8f) }
    val Refresh: ImageVector by lazy { strokeIcon("refresh", "M20 12a8 8 0 1 1-2.3-5.7M20 3.8v4.4h-4.4" to 1.8f) }
    val Ruler: ImageVector by lazy { strokeIcon("ruler", "M3.5 16.5L16.5 3.5l4 4L7.5 20.5l-4-4Z" to 1.7f, "M8 16l1.8 1.8M11 13l1.8 1.8M14 10l1.8 1.8" to 1.7f) }
    val Update: ImageVector by lazy { strokeIcon("update", "M12 4a8 8 0 1 1-7.4 5M4.5 4.5v4.6h4.6" to 1.8f, "M12 8.5V12l2.5 1.8" to 1.8f) }
    val Eye: ImageVector by lazy { strokeIcon("eye", "M2.5 12S6 5.8 12 5.8 21.5 12 21.5 12 18 18.2 12 18.2 2.5 12 2.5 12Z" to 1.7f, "M12 9.2a2.8 2.8 0 1 0 0 5.6a2.8 2.8 0 1 0 0-5.6" to 1.7f) }
    val EyeOff: ImageVector by lazy { strokeIcon("eye-off", "M4 4l16 16" to 1.8f, "M9.9 6.2A9.6 9.6 0 0 1 12 5.8c6 0 9.5 6.2 9.5 6.2a17 17 0 0 1-3.2 3.6M6.1 8.4A16.4 16.4 0 0 0 2.5 12S6 18.2 12 18.2c1.2 0 2.3-.3 3.3-.7" to 1.7f) }
    val Battery: ImageVector by lazy { strokeIcon("battery", "M3 8.5h15a2 2 0 0 1 2 2v3a2 2 0 0 1-2 2H3v-7Z" to 1.7f, "M22 11v2M6.5 11v2M10 11v2" to 1.9f) }
    val Twilight: ImageVector by lazy { strokeIcon("twilight", "M6 16a6 6 0 0 1 12 0" to 1.8f, "M12 5V3M4.9 8.2L3.5 6.8M19.1 8.2l1.4-1.4M2.5 20h19M6 16.8h12" to 1.8f) }
    val Gauge: ImageVector by lazy { strokeIcon("gauge", "M4 18a9 9 0 1 1 16 0" to 1.7f, "M12 15l4-5M12 15h.01" to 2.0f) }
}
