package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Inter variable (OFL 1.1, unmodified; licenses/Inter-LICENSE.txt), tuned
 * to SF Pro metrics: tight headline tracking, tabular numerals for
 * times/counts/temperatures. Inter is not SF Pro — see PROOF.md.
 */
private fun interFont(weight: Int, opticalSize: Float): Font = Font(
    resId = R.font.inter_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.Setting("wght", weight.toFloat()),
        FontVariation.Setting("opsz", opticalSize.coerceIn(14f, 32f)),
    ),
)

val InterFamily: FontFamily = FontFamily(
    interFont(400, 17f),
    interFont(500, 17f),
    interFont(600, 20f),
    interFont(700, 28f),
    interFont(800, 32f),
)

private fun style(size: Int, weight: FontWeight, line: Int, tracking: Double = 0.0) = TextStyle(
    fontFamily = InterFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
    fontFeatureSettings = "tnum",
)

val Typography = Typography(
    displayLarge = style(34, FontWeight.Bold, 41, -0.4),
    displayMedium = style(28, FontWeight.Bold, 34, -0.3),
    headlineLarge = style(28, FontWeight.Bold, 34, -0.3),
    headlineMedium = style(22, FontWeight.Bold, 28, -0.25),
    headlineSmall = style(20, FontWeight.SemiBold, 25, -0.2),
    titleLarge = style(20, FontWeight.SemiBold, 25, -0.2),
    titleMedium = style(17, FontWeight.SemiBold, 22, -0.1),
    titleSmall = style(15, FontWeight.SemiBold, 20, -0.05),
    bodyLarge = style(17, FontWeight.Normal, 22, -0.1),
    bodyMedium = style(15, FontWeight.Normal, 20, -0.05),
    bodySmall = style(13, FontWeight.Normal, 18),
    labelLarge = style(15, FontWeight.SemiBold, 20, -0.05),
    labelMedium = style(13, FontWeight.Medium, 18),
    labelSmall = style(11, FontWeight.Medium, 13),
)
