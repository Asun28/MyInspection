package nz.myinspection.app.ui.theme

import kotlin.test.Test
import kotlin.test.assertSame

class FieldLedgerThemeSelectionTest {
    @Test
    fun `light flag selects the light color scheme, status colors and elevation`() {
        assertSame(fieldLedgerLightColorScheme, fieldLedgerColorScheme(isDark = false))
        assertSame(fieldLedgerLightStatusColors, fieldLedgerStatusColors(isDark = false))
        assertSame(fieldLedgerLightElevation, fieldLedgerElevation(isDark = false))
    }

    @Test
    fun `dark flag selects the dark color scheme, status colors and elevation`() {
        assertSame(fieldLedgerDarkColorScheme, fieldLedgerColorScheme(isDark = true))
        assertSame(fieldLedgerDarkStatusColors, fieldLedgerStatusColors(isDark = true))
        assertSame(fieldLedgerDarkElevation, fieldLedgerElevation(isDark = true))
    }
}
