package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The app's type: the phone's own font, Material 3's sizes, three voices.
 * - Headings (a screen's title, the home cards, empty and finished states; one per screen): semibold, tracked in.
 * - Names (a session's name): semibold.
 * - Numbers in small labels (counts, times, percentages): tabular figures, so changing digits never shift.
 * Body text keeps Material's defaults, for reading.
 */
internal val PhotoTypography: Typography = Typography().run {
    copy(
        headlineSmall = headlineSmall.heading(letterSpacing = -0.25),
        titleLarge = titleLarge.heading(letterSpacing = -0.15),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = labelLarge.tabular(),
        labelMedium = labelMedium.tabular(),
        labelSmall = labelSmall.tabular(),
        bodySmall = bodySmall.tabular(),
    )
}

private fun TextStyle.heading(letterSpacing: Double) =
    copy(fontWeight = FontWeight.SemiBold, letterSpacing = letterSpacing.sp)

private fun TextStyle.tabular() = copy(fontFeatureSettings = "tnum")
