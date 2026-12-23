package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.ui.designsystem.FgShapes
import com.example.ui.designsystem.FgSkin
import com.example.ui.designsystem.FgTokens

/** Appearance setting values (Settings -> Appearance). */
object Appearance {
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
}

/** Design skin values (Settings -> Appearance -> Design). See FgSkin. */
object DesignSkin {
    const val HIGDROID = FgSkin.HIGDROID
    const val DEPTHFORM = FgSkin.DEPTHFORM
    const val HIGFORM = FgSkin.HIGFORM
    const val RETRO = FgSkin.RETRO
}

/**
 * HIGdroid theme: semantic light/dark tokens (FgTokens), Inter type,
 * concentric radii. Material 3 is plumbing only — no M3 identity leaks:
 * primary is systemBlue, surfaces are the grouped backgrounds.
 */
@Composable
fun FrontglassTheme(
    appearance: String = Appearance.SYSTEM,
    design: String = DesignSkin.HIGDROID,
    increaseContrast: Boolean = false,
    reduceTransparency: Boolean = false,
    reduceMotion: Boolean = false,
    hapticsEnabled: Boolean = true,
    crtEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val skin = FgSkin.normalize(design)
    // Retro pins the broadcast palette: dark is forced while the
    // skin is active (dark basemap, light status icons). The stored
    // Appearance setting is untouched and applies again on leaving.
    val dark = skin == FgSkin.RETRO || when (appearance) {
        Appearance.LIGHT -> false
        Appearance.DARK -> true
        else -> systemDark
    }
    FgTokens.dark = dark
    FgTokens.skin = skin
    FgTokens.crtEnabled = crtEnabled
    FgTokens.increaseContrast = increaseContrast
    FgTokens.reduceTransparency = reduceTransparency
    FgTokens.reduceMotion = reduceMotion
    FgTokens.hapticsEnabled = hapticsEnabled

    val scheme = if (dark) {
        darkColorScheme(
            primary = FgTokens.Accent, onPrimary = FgTokens.OnAccent,
            primaryContainer = FgTokens.PanelLight, onPrimaryContainer = FgTokens.Label,
            secondary = FgTokens.SystemOrange, onSecondary = Color.White,
            background = FgTokens.Background, onBackground = FgTokens.Label,
            surface = FgTokens.Panel, onSurface = FgTokens.Label,
            surfaceVariant = FgTokens.PanelLight, onSurfaceVariant = FgTokens.SecondaryLabel,
            surfaceContainer = FgTokens.Panel, surfaceContainerHigh = FgTokens.PanelLight,
            outline = FgTokens.Border, outlineVariant = FgTokens.Border,
            error = FgTokens.SystemRed, onError = Color.White,
            errorContainer = FgTokens.SystemRed, onErrorContainer = Color.White,
        )
    } else {
        lightColorScheme(
            primary = FgTokens.Accent, onPrimary = FgTokens.OnAccent,
            primaryContainer = FgTokens.PanelLight, onPrimaryContainer = FgTokens.Label,
            secondary = FgTokens.SystemOrange, onSecondary = Color.White,
            background = FgTokens.Background, onBackground = FgTokens.Label,
            surface = FgTokens.Panel, onSurface = FgTokens.Label,
            surfaceVariant = FgTokens.PanelLight, onSurfaceVariant = FgTokens.SecondaryLabel,
            surfaceContainer = FgTokens.Panel, surfaceContainerHigh = FgTokens.PanelLight,
            outline = FgTokens.Border, outlineVariant = FgTokens.Border,
            error = FgTokens.SystemRed, onError = Color.White,
            errorContainer = FgTokens.SystemRed, onErrorContainer = Color.White,
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = FgShapes.materialShapes(),
        typography = if (skin == FgSkin.RETRO) RetroTypography else Typography,
        content = content
    )
}
