package org.rafee_m.photo.feature.organizer

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The date shown on a card follows the current locale, even though the formatter is reused between calls. */
class FormatDateTest {
    private val original = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(original)

    @Test
    fun formatterIsRebuiltWhenTheLocaleChanges() {
        Locale.setDefault(Locale.US)
        assertEquals("Nov 14, 2023", formatDate(NOV_14_2023))
        assertEquals("Nov 14, 2023", formatDate(NOV_14_2023), "reused formatter gives the same text")
        Locale.setDefault(Locale.GERMANY)
        assertEquals("14.11.2023", formatDate(NOV_14_2023))
    }

    private companion object {
        const val NOV_14_2023 = 1_700_000_000_000L
    }
}
