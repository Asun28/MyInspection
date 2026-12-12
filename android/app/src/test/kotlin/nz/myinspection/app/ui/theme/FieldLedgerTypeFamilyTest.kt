package nz.myinspection.app.ui.theme

import androidx.compose.ui.text.font.FontFamily
import kotlin.test.Test
import kotlin.test.assertEquals

class FieldLedgerTypeFamilyTest {
    @Test
    fun `every typography style and the data style use the one system sans family`() {
        val styles = with(fieldLedgerTypography) {
            listOf(
                displayLarge, displayMedium, displaySmall,
                headlineLarge, headlineMedium, headlineSmall,
                titleLarge, titleMedium, titleSmall,
                bodyLarge, bodyMedium, bodySmall,
                labelLarge, labelMedium, labelSmall,
            )
        } + fieldLedgerDataLargeTextStyle
        assertEquals(16, styles.size)
        assertEquals(setOf<FontFamily?>(FontFamily.SansSerif), styles.map { it.fontFamily }.toSet())
    }

    @Test
    fun `the data style uses tabular figures`() {
        assertEquals("tnum", fieldLedgerDataLargeTextStyle.fontFeatureSettings)
    }
}
