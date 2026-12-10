package com.galib.dghsattendance.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

/**
 * Typography uses the system font on every device, so no font is downloaded at runtime.
 * Headings and titles are semibold for a clear hierarchy.
 */
private val baseline = Typography()

val AppTypography = Typography(
    displayLarge = baseline.displayLarge,
    displayMedium = baseline.displayMedium,
    displaySmall = baseline.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = baseline.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
    headlineMedium = baseline.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = baseline.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = baseline.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = baseline.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = baseline.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = baseline.bodyLarge,
    bodyMedium = baseline.bodyMedium,
    bodySmall = baseline.bodySmall,
    labelLarge = baseline.labelLarge.copy(fontWeight = FontWeight.Medium),
    labelMedium = baseline.labelMedium,
    labelSmall = baseline.labelSmall,
)
