package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class SemanticColors(
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val positive: Color,
    val positiveContainer: Color,
    val onPositiveContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val cardBorder: Color,
    val subtleSurface: Color
)

private val LightSemanticColors = SemanticColors(
    warning = AmberWarning,
    warningContainer = AmberContainer,
    onWarningContainer = AmberOnContainer,
    positive = EmeraldPrimary,
    positiveContainer = EmeraldContainer,
    onPositiveContainer = EmeraldOnContainer,
    danger = CoralDanger,
    dangerContainer = CoralContainer,
    onDangerContainer = CoralOnContainer,
    cardBorder = LightOutline,
    subtleSurface = LightSurfaceVariant
)

private val DarkSemanticColors = SemanticColors(
    warning = DarkAmberWarning,
    warningContainer = DarkAmberContainer,
    onWarningContainer = DarkAmberWarning,
    positive = DarkEmeraldPrimary,
    positiveContainer = DarkEmeraldContainer,
    onPositiveContainer = DarkEmeraldOnContainer,
    danger = DarkCoralDanger,
    dangerContainer = DarkCoralContainer,
    onDangerContainer = DarkCoralDanger,
    cardBorder = DarkOutline,
    subtleSurface = DarkSurfaceVariant
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SlateInk,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = SlateInk,
    tertiary = TealAccent,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = SlateInk,
    surface = LightSurface,
    onSurface = SlateInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = MineralGray,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFFDFEFD),
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE9EEEB),
    outline = LightOutline,
    outlineVariant = LightOutlineStrong,
    error = CoralDanger,
    onError = Color.White,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer
)

private val DarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkOnSurface,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = DarkEmeraldPrimary,
    onTertiary = DarkEmeraldOnPrimary,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF28332E),
    outline = DarkOutline,
    outlineVariant = Color(0xFF34423B),
    error = DarkCoralDanger,
    onError = Color(0xFF450A0A),
    errorContainer = DarkCoralContainer,
    onErrorContainer = DarkCoralDanger
)

val ClairBudgetShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClairBudgetTheme(
    themeMode: String = "light",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ClairBudgetTypography,
            shapes = ClairBudgetShapes,
            content = content
        )
    }
}
