package nz.myinspection.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FieldLedgerThemeContractTest {
    @Test
    fun `light scheme matches the approved field ledger palette`() {
        with(fieldLedgerLightColorScheme) {
            assertEquals(Color(0xFF0B5D52), primary)
            assertEquals(Color.White, onPrimary)
            assertEquals(Color(0xFFC9ECE5), primaryContainer)
            assertEquals(Color(0xFF073B35), onPrimaryContainer)
            assertEquals(Color(0xFF3E5B67), secondary)
            assertEquals(Color.White, onSecondary)
            assertEquals(Color(0xFFD9EAF1), secondaryContainer)
            assertEquals(Color(0xFF183842), onSecondaryContainer)
            assertEquals(Color(0xFF8B5C00), tertiary)
            assertEquals(Color.White, onTertiary)
            assertEquals(Color(0xFFFFDEA8), tertiaryContainer)
            assertEquals(Color(0xFF352000), onTertiaryContainer)
            assertEquals(Color(0xFFF7F9F7), background)
            assertEquals(Color(0xFF17201D), onBackground)
            assertEquals(Color(0xFFF7F9F7), surface)
            assertEquals(Color(0xFFFFFFFF), surfaceContainerLow)
            assertEquals(Color(0xFFEEF2EF), surfaceContainer)
            assertEquals(Color(0xFFE2E8E4), surfaceContainerHigh)
            assertEquals(Color(0xFF17201D), onSurface)
            assertEquals(Color(0xFF44504B), onSurfaceVariant)
            assertEquals(Color(0xFF6F7C76), outline)
            assertEquals(Color(0xFFC3CCC7), outlineVariant)
            assertEquals(Color(0xFFB3261E), error)
            assertEquals(Color.White, onError)
            assertEquals(Color(0xFFFFDAD5), errorContainer)
            assertEquals(Color(0xFF410002), onErrorContainer)
        }
    }

    @Test
    fun `dark scheme fixes stable semantic pairs with AA contrast`() {
        with(fieldLedgerDarkColorScheme) {
            assertEquals(Color(0xFF94D7CA), primary)
            assertEquals(Color(0xFF003730), onPrimary)
            assertEquals(Color(0xFF0B5D52), primaryContainer)
            assertEquals(Color(0xFFC9ECE5), onPrimaryContainer)
            assertEquals(Color(0xFFB8CBD4), secondary)
            assertEquals(Color(0xFF233E49), onSecondary)
            assertEquals(Color(0xFF314E59), secondaryContainer)
            assertEquals(Color(0xFFD9EAF1), onSecondaryContainer)
            assertEquals(Color(0xFFF1BD68), tertiary)
            assertEquals(Color(0xFF4A3300), onTertiary)
            assertEquals(Color(0xFF5E4100), tertiaryContainer)
            assertEquals(Color(0xFFFFDEA8), onTertiaryContainer)
            assertEquals(Color(0xFF0F1513), background)
            assertEquals(Color(0xFFE0E8E4), onBackground)
            assertEquals(Color(0xFF0F1513), surface)
            assertEquals(Color(0xFF151D1A), surfaceContainerLow)
            assertEquals(Color(0xFF1C2622), surfaceContainer)
            assertEquals(Color(0xFF26312D), surfaceContainerHigh)
            assertEquals(Color(0xFFE0E8E4), onSurface)
            assertEquals(Color(0xFFBEC9C3), onSurfaceVariant)
            assertEquals(Color(0xFF89968F), outline)
            assertEquals(Color(0xFF3F4B46), outlineVariant)
            assertEquals(Color(0xFFFFB4AB), error)
            assertEquals(Color(0xFF690005), onError)
            assertEquals(Color(0xFF93000A), errorContainer)
            assertEquals(Color(0xFFFFDAD5), onErrorContainer)

            listOf(
                primary to onPrimary,
                primaryContainer to onPrimaryContainer,
                secondary to onSecondary,
                secondaryContainer to onSecondaryContainer,
                tertiary to onTertiary,
                tertiaryContainer to onTertiaryContainer,
                background to onBackground,
                surface to onSurface,
                surfaceContainerLow to onSurface,
                surfaceContainer to onSurface,
                surfaceContainerHigh to onSurface,
                surfaceContainerHigh to onSurfaceVariant,
                error to onError,
                errorContainer to onErrorContainer,
            ).forEach { (background, foreground) ->
                assertTrue(contrastRatio(background, foreground) >= 4.5)
            }
        }
    }

    @Test
    fun `light scheme maps every extended material color role to field ledger tokens`() {
        with(fieldLedgerLightColorScheme) {
            assertEquals(Color(0xFFE2E8E4), surfaceVariant)
            assertEquals(Color(0xFF0F1513), inverseSurface)
            assertEquals(Color(0xFFE0E8E4), inverseOnSurface)
            assertEquals(Color(0xFF94D7CA), inversePrimary)
            assertEquals(Color(0xFFFFFFFF), surfaceBright)
            assertEquals(Color(0xFFE2E8E4), surfaceDim)
            assertEquals(Color(0xFFFFFFFF), surfaceContainerLowest)
            assertEquals(Color(0xFFE2E8E4), surfaceContainerHighest)
            assertEquals(Color(0xFFC9ECE5), primaryFixed)
            assertEquals(Color(0xFF94D7CA), primaryFixedDim)
            assertEquals(Color(0xFF073B35), onPrimaryFixed)
            assertEquals(Color(0xFF0B5D52), onPrimaryFixedVariant)
            assertEquals(Color(0xFFD9EAF1), secondaryFixed)
            assertEquals(Color(0xFFB8CBD4), secondaryFixedDim)
            assertEquals(Color(0xFF183842), onSecondaryFixed)
            assertEquals(Color(0xFF3E5B67), onSecondaryFixedVariant)
            assertEquals(Color(0xFFFFDEA8), tertiaryFixed)
            assertEquals(Color(0xFFF1BD68), tertiaryFixedDim)
            assertEquals(Color(0xFF352000), onTertiaryFixed)
            assertEquals(Color(0xFF8B5C00), onTertiaryFixedVariant)
        }
    }

    @Test
    fun `dark scheme maps every extended material color role to field ledger tokens`() {
        with(fieldLedgerDarkColorScheme) {
            assertEquals(Color(0xFF26312D), surfaceVariant)
            assertEquals(Color(0xFFF7F9F7), inverseSurface)
            assertEquals(Color(0xFF17201D), inverseOnSurface)
            assertEquals(Color(0xFF0B5D52), inversePrimary)
            assertEquals(Color(0xFF26312D), surfaceBright)
            assertEquals(Color(0xFF0F1513), surfaceDim)
            assertEquals(Color(0xFF0F1513), surfaceContainerLowest)
            assertEquals(Color(0xFF26312D), surfaceContainerHighest)
            assertEquals(Color(0xFFC9ECE5), primaryFixed)
            assertEquals(Color(0xFF94D7CA), primaryFixedDim)
            assertEquals(Color(0xFF073B35), onPrimaryFixed)
            assertEquals(Color(0xFF0B5D52), onPrimaryFixedVariant)
            assertEquals(Color(0xFFD9EAF1), secondaryFixed)
            assertEquals(Color(0xFFB8CBD4), secondaryFixedDim)
            assertEquals(Color(0xFF183842), onSecondaryFixed)
            assertEquals(Color(0xFF3E5B67), onSecondaryFixedVariant)
            assertEquals(Color(0xFFFFDEA8), tertiaryFixed)
            assertEquals(Color(0xFFF1BD68), tertiaryFixedDim)
            assertEquals(Color(0xFF352000), onTertiaryFixed)
            assertEquals(Color(0xFF8B5C00), onTertiaryFixedVariant)
        }
    }

    @Test
    fun `five semantic roles remain distinct in light and dark palettes`() {
        assertSchemeRoles(fieldLedgerLightColorScheme, fieldLedgerLightStatusColors)
        assertSchemeRoles(fieldLedgerDarkColorScheme, fieldLedgerDarkStatusColors)
        assertEquals(
            FieldLedgerStatusColor(Color(0xFFEADDFF), Color(0xFF241047), Color(0xFF60458E)),
            fieldLedgerLightStatusColors.privacy,
        )
        assertEquals(
            FieldLedgerStatusColor(Color(0xFF48306D), Color(0xFFEADDFF), Color(0xFFD1BCFF)),
            fieldLedgerDarkStatusColors.privacy,
        )
        assertTrue(fieldLedgerLightStatusColors.privacy != fieldLedgerLightStatusColors.critical)
        assertTrue(fieldLedgerDarkStatusColors.privacy != fieldLedgerDarkStatusColors.critical)
        listOf(fieldLedgerLightStatusColors, fieldLedgerDarkStatusColors)
            .flatMap { colors ->
                listOf(colors.ok, colors.attention, colors.critical, colors.notApplicable, colors.privacy)
            }
            .forEach { color ->
                assertTrue(contrastRatio(color.container, color.content) >= 4.5)
            }
    }

    @Test
    fun `privacy action text holds the on-privacy token on the privacy rail`() {
        assertEquals(Color.White, fieldLedgerLightStatusColors.onPrivacy)
        assertEquals(Color(0xFF35205A), fieldLedgerDarkStatusColors.onPrivacy)
        listOf(fieldLedgerLightStatusColors, fieldLedgerDarkStatusColors).forEach { colors ->
            assertTrue(contrastRatio(colors.privacy.rail, colors.onPrivacy) >= 4.5)
        }
    }

    @Test
    fun `typography and shapes preserve field readability tokens`() {
        val sans = FontFamily.SansSerif
        with(fieldLedgerTypography) {
            assertEquals(style(sans, FontWeight.Bold, 34.sp, 40.sp, (-0.02).em), displayMedium)
            assertEquals(style(sans, FontWeight.Bold, 28.sp, 34.sp, (-0.02).em), headlineLarge)
            assertEquals(style(sans, FontWeight.Bold, 24.sp, 30.sp), headlineMedium)
            assertEquals(style(sans, FontWeight.Bold, 20.sp, 26.sp), titleLarge)
            assertEquals(style(sans, FontWeight.SemiBold, 17.sp, 24.sp), titleMedium)
            assertEquals(style(sans, FontWeight.Normal, 18.sp, 27.sp), bodyLarge)
            assertEquals(style(sans, FontWeight.Normal, 16.sp, 24.sp), bodyMedium)
            assertEquals(style(sans, FontWeight.Normal, 14.sp, 20.sp), bodySmall)
            assertEquals(style(sans, FontWeight.SemiBold, 16.sp, 22.sp, 0.em), labelLarge)
            assertEquals(style(sans, FontWeight.SemiBold, 13.sp, 18.sp, 0.01.em), labelMedium)
            assertEquals(style(sans, FontWeight.SemiBold, 12.sp, 16.sp, 0.02.em), labelSmall)
        }
        assertEquals(
            style(sans, FontWeight.Bold, 28.sp, 32.sp, (-0.02).em).copy(fontFeatureSettings = "tnum"),
            fieldLedgerDataLargeTextStyle,
        )
        assertEquals(RoundedCornerShape(8.dp), fieldLedgerShapes.extraSmall)
        assertEquals(RoundedCornerShape(16.dp), fieldLedgerShapes.small)
        assertEquals(RoundedCornerShape(24.dp), fieldLedgerShapes.medium)
        assertEquals(RoundedCornerShape(28.dp), fieldLedgerShapes.large)
        assertEquals(RoundedCornerShape(28.dp), fieldLedgerShapes.extraLarge)
    }

    @Test
    fun `remaining material typography roles reuse the approved hierarchy`() {
        val sans = FontFamily.SansSerif
        with(fieldLedgerTypography) {
            assertEquals(style(sans, FontWeight.Bold, 34.sp, 40.sp, (-0.02).em), displayLarge)
            assertEquals(style(sans, FontWeight.Bold, 28.sp, 34.sp, (-0.02).em), displaySmall)
            assertEquals(style(sans, FontWeight.Bold, 20.sp, 26.sp), headlineSmall)
            assertEquals(style(sans, FontWeight.SemiBold, 17.sp, 24.sp), titleSmall)
        }
    }

    private fun assertSchemeRoles(
        scheme: androidx.compose.material3.ColorScheme,
        roles: FieldLedgerStatusColors,
    ) {
        assertEquals(FieldLedgerStatusColor(scheme.primaryContainer, scheme.onPrimaryContainer, scheme.primary), roles.ok)
        assertEquals(FieldLedgerStatusColor(scheme.tertiaryContainer, scheme.onTertiaryContainer, scheme.tertiary), roles.attention)
        assertEquals(FieldLedgerStatusColor(scheme.errorContainer, scheme.onErrorContainer, scheme.error), roles.critical)
        assertEquals(
            FieldLedgerStatusColor(scheme.surfaceContainerHigh, scheme.onSurface, scheme.outline),
            roles.notApplicable,
        )
    }

    private fun style(
        family: FontFamily,
        weight: FontWeight,
        size: androidx.compose.ui.unit.TextUnit,
        lineHeight: androidx.compose.ui.unit.TextUnit,
        letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
    ) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size,
        lineHeight = lineHeight,
        letterSpacing = letterSpacing,
    )

    private fun contrastRatio(background: Color, foreground: Color): Double {
        val backgroundLuminance = relativeLuminance(background)
        val foregroundLuminance = relativeLuminance(foreground)
        return (max(backgroundLuminance, foregroundLuminance) + 0.05) /
            (min(backgroundLuminance, foregroundLuminance) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun linear(component: Float): Double =
            if (component <= 0.04045f) component / 12.92 else
                ((component + 0.055) / 1.055).pow(2.4)

        return 0.2126 * linear(color.red) +
            0.7152 * linear(color.green) +
            0.0722 * linear(color.blue)
    }
}
