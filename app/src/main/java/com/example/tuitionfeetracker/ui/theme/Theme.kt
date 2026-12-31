package com.example.tuitionfeetracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class TuitionSemanticColors(
    val paidText: Color,
    val paidContainer: Color,
    val paidButtonContainer: Color,
    val paidButtonContent: Color,
    val unpaidText: Color,
    val unpaidContainer: Color,
    val inactiveText: Color,
    val inactiveContainer: Color,
    val cardBorder: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color
)

private val LightSemanticColors = TuitionSemanticColors(
    paidText = PaidGreenLight,
    paidContainer = PaidGreenContainerLight,
    paidButtonContainer = PaidButtonBgLight,
    paidButtonContent = PaidButtonContentLight,
    unpaidText = UnpaidRedLight,
    unpaidContainer = UnpaidRedContainerLight,
    inactiveText = InactiveSlateLight,
    inactiveContainer = InactiveSlateContainerLight,
    cardBorder = LightOutlineVariant,
    heroGradientStart = Color(0xFF0D47A1),
    heroGradientEnd = Color(0xFF1565C0)
)

private val DarkSemanticColors = TuitionSemanticColors(
    paidText = PaidGreenDark,
    paidContainer = PaidGreenContainerDark,
    paidButtonContainer = PaidButtonBgDark,
    paidButtonContent = PaidButtonContentDark,
    unpaidText = UnpaidRedDark,
    unpaidContainer = UnpaidRedContainerDark,
    inactiveText = InactiveSlateDark,
    inactiveContainer = InactiveSlateContainerDark,
    cardBorder = DarkOutlineVariant,
    heroGradientStart = Color(0xFF0A326E),
    heroGradientEnd = Color(0xFF124A94)
)

private val LocalTuitionColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueContainer,
    onPrimaryContainer = BrandOnBlueContainer,
    secondary = BrandSkySecondary,
    onSecondary = Color.White,
    secondaryContainer = BrandSkyContainer,
    onSecondaryContainer = BrandOnSkyContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = UnpaidRedLight,
    onError = Color.White,
    errorContainer = UnpaidRedContainerLight,
    onErrorContainer = UnpaidRedLight
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = UnpaidRedDark,
    onError = Color(0xFF3E140B),
    errorContainer = UnpaidRedContainerDark,
    onErrorContainer = UnpaidRedDark
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

object TuitionTheme {
    val semanticColors: TuitionSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTuitionColors.current
}

@Composable
fun TuitionFeeTrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalTuitionColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content
        )
    }
}
