package nz.myinspection.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val fieldLedgerLightColorScheme = lightColorScheme(
    primary = Color(0xFF0B5D52),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9ECE5),
    onPrimaryContainer = Color(0xFF073B35),
    secondary = Color(0xFF3E5B67),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9EAF1),
    onSecondaryContainer = Color(0xFF183842),
    tertiary = Color(0xFF8B5C00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDEA8),
    onTertiaryContainer = Color(0xFF352000),
    inversePrimary = Color(0xFF94D7CA),
    primaryFixed = Color(0xFFC9ECE5),
    primaryFixedDim = Color(0xFF94D7CA),
    onPrimaryFixed = Color(0xFF073B35),
    onPrimaryFixedVariant = Color(0xFF0B5D52),
    secondaryFixed = Color(0xFFD9EAF1),
    secondaryFixedDim = Color(0xFFB8CBD4),
    onSecondaryFixed = Color(0xFF183842),
    onSecondaryFixedVariant = Color(0xFF3E5B67),
    tertiaryFixed = Color(0xFFFFDEA8),
    tertiaryFixedDim = Color(0xFFF1BD68),
    onTertiaryFixed = Color(0xFF352000),
    onTertiaryFixedVariant = Color(0xFF8B5C00),
    background = Color(0xFFF7F9F7),
    onBackground = Color(0xFF17201D),
    surface = Color(0xFFF7F9F7),
    surfaceVariant = Color(0xFFE2E8E4),
    inverseSurface = Color(0xFF0F1513),
    inverseOnSurface = Color(0xFFE0E8E4),
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE2E8E4),
    surfaceContainerLow = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainer = Color(0xFFEEF2EF),
    surfaceContainerHigh = Color(0xFFE2E8E4),
    surfaceContainerHighest = Color(0xFFE2E8E4),
    onSurface = Color(0xFF17201D),
    onSurfaceVariant = Color(0xFF44504B),
    outline = Color(0xFF6F7C76),
    outlineVariant = Color(0xFFC3CCC7),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF410002),
)

val fieldLedgerDarkColorScheme = darkColorScheme(
    primary = Color(0xFF94D7CA),
    onPrimary = Color(0xFF003730),
    primaryContainer = Color(0xFF0B5D52),
    onPrimaryContainer = Color(0xFFC9ECE5),
    secondary = Color(0xFFB8CBD4),
    onSecondary = Color(0xFF233E49),
    secondaryContainer = Color(0xFF314E59),
    onSecondaryContainer = Color(0xFFD9EAF1),
    tertiary = Color(0xFFF1BD68),
    onTertiary = Color(0xFF4A3300),
    tertiaryContainer = Color(0xFF5E4100),
    onTertiaryContainer = Color(0xFFFFDEA8),
    inversePrimary = Color(0xFF0B5D52),
    primaryFixed = Color(0xFFC9ECE5),
    primaryFixedDim = Color(0xFF94D7CA),
    onPrimaryFixed = Color(0xFF073B35),
    onPrimaryFixedVariant = Color(0xFF0B5D52),
    secondaryFixed = Color(0xFFD9EAF1),
    secondaryFixedDim = Color(0xFFB8CBD4),
    onSecondaryFixed = Color(0xFF183842),
    onSecondaryFixedVariant = Color(0xFF3E5B67),
    tertiaryFixed = Color(0xFFFFDEA8),
    tertiaryFixedDim = Color(0xFFF1BD68),
    onTertiaryFixed = Color(0xFF352000),
    onTertiaryFixedVariant = Color(0xFF8B5C00),
    background = Color(0xFF0F1513),
    onBackground = Color(0xFFE0E8E4),
    surface = Color(0xFF0F1513),
    surfaceVariant = Color(0xFF26312D),
    inverseSurface = Color(0xFFF7F9F7),
    inverseOnSurface = Color(0xFF17201D),
    surfaceBright = Color(0xFF26312D),
    surfaceDim = Color(0xFF0F1513),
    surfaceContainerLow = Color(0xFF151D1A),
    surfaceContainerLowest = Color(0xFF0F1513),
    surfaceContainer = Color(0xFF1C2622),
    surfaceContainerHigh = Color(0xFF26312D),
    surfaceContainerHighest = Color(0xFF26312D),
    onSurface = Color(0xFFE0E8E4),
    onSurfaceVariant = Color(0xFFBEC9C3),
    outline = Color(0xFF89968F),
    outlineVariant = Color(0xFF3F4B46),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD5),
)

data class FieldLedgerStatusColor(
    val container: Color,
    val content: Color,
    val rail: Color,
)

data class FieldLedgerStatusColors(
    val ok: FieldLedgerStatusColor,
    val attention: FieldLedgerStatusColor,
    val critical: FieldLedgerStatusColor,
    val notApplicable: FieldLedgerStatusColor,
    val privacy: FieldLedgerStatusColor,
    val onPrivacy: Color,
)

val fieldLedgerLightStatusColors = FieldLedgerStatusColors(
    ok = FieldLedgerStatusColor(Color(0xFFC9ECE5), Color(0xFF073B35), Color(0xFF0B5D52)),
    attention = FieldLedgerStatusColor(Color(0xFFFFDEA8), Color(0xFF352000), Color(0xFF8B5C00)),
    critical = FieldLedgerStatusColor(Color(0xFFFFDAD5), Color(0xFF410002), Color(0xFFB3261E)),
    notApplicable = FieldLedgerStatusColor(Color(0xFFE2E8E4), Color(0xFF17201D), Color(0xFF6F7C76)),
    privacy = FieldLedgerStatusColor(Color(0xFFEADDFF), Color(0xFF241047), Color(0xFF60458E)),
    onPrivacy = Color.White,
)

val fieldLedgerDarkStatusColors = FieldLedgerStatusColors(
    ok = FieldLedgerStatusColor(Color(0xFF0B5D52), Color(0xFFC9ECE5), Color(0xFF94D7CA)),
    attention = FieldLedgerStatusColor(Color(0xFF5E4100), Color(0xFFFFDEA8), Color(0xFFF1BD68)),
    critical = FieldLedgerStatusColor(Color(0xFF93000A), Color(0xFFFFDAD5), Color(0xFFFFB4AB)),
    notApplicable = FieldLedgerStatusColor(Color(0xFF26312D), Color(0xFFE0E8E4), Color(0xFF89968F)),
    privacy = FieldLedgerStatusColor(Color(0xFF48306D), Color(0xFFEADDFF), Color(0xFFD1BCFF)),
    onPrivacy = Color(0xFF35205A),
)

val fieldLedgerTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.02).em,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.02).em,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.02).em,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.02).em,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 27.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.em,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.01.em,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.02.em,
    ),
)

val fieldLedgerDataLargeTextStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.02).em,
    fontFeatureSettings = "tnum",
)

val fieldLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

data class FieldLedgerElevation(
    val flat: Dp,
    val raised: Dp,
    val floating: Dp,
)

val fieldLedgerLightElevation = FieldLedgerElevation(flat = 0.dp, raised = 4.dp, floating = 12.dp)

val fieldLedgerDarkElevation = FieldLedgerElevation(flat = 0.dp, raised = 0.dp, floating = 0.dp)

const val FIELD_LEDGER_PRESS_SCALE = 0.97f

fun fieldLedgerColorScheme(isDark: Boolean): ColorScheme =
    if (isDark) fieldLedgerDarkColorScheme else fieldLedgerLightColorScheme

fun fieldLedgerStatusColors(isDark: Boolean): FieldLedgerStatusColors =
    if (isDark) fieldLedgerDarkStatusColors else fieldLedgerLightStatusColors

fun fieldLedgerElevation(isDark: Boolean): FieldLedgerElevation =
    if (isDark) fieldLedgerDarkElevation else fieldLedgerLightElevation

val LocalFieldLedgerStatusColors = staticCompositionLocalOf { fieldLedgerLightStatusColors }

val LocalFieldLedgerElevation = staticCompositionLocalOf { fieldLedgerLightElevation }

@Composable
fun FieldLedgerTheme(
    isDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalFieldLedgerStatusColors provides fieldLedgerStatusColors(isDark),
        LocalFieldLedgerElevation provides fieldLedgerElevation(isDark),
    ) {
        MaterialTheme(
            colorScheme = fieldLedgerColorScheme(isDark),
            typography = fieldLedgerTypography,
            shapes = fieldLedgerShapes,
            content = content,
        )
    }
}
