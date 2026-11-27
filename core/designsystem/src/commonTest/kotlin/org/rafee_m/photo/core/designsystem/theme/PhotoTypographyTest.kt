package org.rafee_m.photo.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.test.Test
import kotlin.test.assertEquals

/** The app's three type voices; everything else stays Material's default (owner's choice, 2026-11-26). */
class PhotoTypographyTest {
    private val material = Typography()

    @Test
    fun headingsAreSemiboldAndTrackedIn() {
        assertEquals(FontWeight.SemiBold, PhotoTypography.titleLarge.fontWeight)
        assertEquals((-0.15).sp, PhotoTypography.titleLarge.letterSpacing)
        assertEquals(FontWeight.SemiBold, PhotoTypography.headlineSmall.fontWeight)
        assertEquals((-0.25).sp, PhotoTypography.headlineSmall.letterSpacing)
        // Material's sizes stay.
        assertEquals(material.titleLarge.fontSize, PhotoTypography.titleLarge.fontSize)
        assertEquals(material.headlineSmall.fontSize, PhotoTypography.headlineSmall.fontSize)
    }

    @Test
    fun namesAreSemibold() {
        assertEquals(FontWeight.SemiBold, PhotoTypography.titleMedium.fontWeight)
        assertEquals(material.titleMedium.letterSpacing, PhotoTypography.titleMedium.letterSpacing)
    }

    @Test
    fun smallLabelsHaveTabularFigures() {
        listOf(
            PhotoTypography.labelLarge,
            PhotoTypography.labelMedium,
            PhotoTypography.labelSmall,
            PhotoTypography.bodySmall,
        ).forEach { assertEquals("tnum", it.fontFeatureSettings) }
    }

    @Test
    fun everythingElseIsMaterialsDefault() {
        with(PhotoTypography) {
            assertEquals(material.displayLarge, displayLarge)
            assertEquals(material.displayMedium, displayMedium)
            assertEquals(material.displaySmall, displaySmall)
            assertEquals(material.headlineLarge, headlineLarge)
            assertEquals(material.headlineMedium, headlineMedium)
            assertEquals(material.titleSmall, titleSmall)
            assertEquals(material.bodyLarge, bodyLarge)
            assertEquals(material.bodyMedium, bodyMedium)
        }
    }
}
