package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val QalamLightColorScheme = lightColorScheme(
    primary = InkNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE4F5),
    onPrimaryContainer = InkNavy,
    secondary = MarkerAmber,
    onSecondary = Color.White,
    secondaryContainer = MarkerAmberContainer,
    onSecondaryContainer = Color(0xFF78350F),
    tertiary = StudioTeal,
    onTertiary = Color.White,
    tertiaryContainer = StudioTealContainer,
    onTertiaryContainer = Color(0xFF0B4F4A),
    background = PaperCream,
    onBackground = TextPrimaryLight,
    surface = PaperCream,
    onSurface = TextPrimaryLight,
    surfaceVariant = PaperWarm,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = PaperCard,
    surfaceContainerLow = Color(0xFFFDFBF6),
    surfaceContainer = PaperWarm,
    surfaceContainerHigh = Color(0xFFEDE6D6),
    surfaceContainerHighest = Color(0xFFE4DAC6),
    outline = PaperBorderStrong,
    outlineVariant = PaperBorder,
    error = CoralAccent,
    onError = Color.White,
)

private val QalamDarkColorScheme = darkColorScheme(
    primary = AmberDarkPrimary,
    onPrimary = Color(0xFF14213D),
    primaryContainer = Color(0xFF3E2D0A),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = TealDarkTertiary,
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF134E4A),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = DarkBg,
    onBackground = TextPrimaryDark,
    surface = DarkBg,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = Color(0xFF0B101B),
    surfaceContainerLow = DarkSurface,
    surfaceContainer = Color(0xFF1C273D),
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF283856),
    outline = Color(0xFF475569),
    outlineVariant = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun QalamScribeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) QalamDarkColorScheme else QalamLightColorScheme

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
