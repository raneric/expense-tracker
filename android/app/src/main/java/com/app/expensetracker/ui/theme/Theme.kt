package com.app.expensetracker.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// The website's palette (src/ui/Theming/Colors.ts).
val Tint50 = Color(0xFFE1F5FE)
val Tint100 = Color(0xFFB3E5FC)
val Tint600 = Color(0xFF039BE5)
val Tint800 = Color(0xFF0277BD)
val Tint900 = Color(0xFF01579B)
val Lime100 = Color(0xFFCCFF90)
val LimeDark = Color(0xFF163404)

// The website's main blue (tint 400) is too pale for text on white, so the
// phone app uses a darker shade of it as the primary colour.
private val LightColors = lightColorScheme(
    primary = Tint800,
    onPrimary = Color.White,
    primaryContainer = Tint100,
    onPrimaryContainer = Tint900,
    secondary = Tint900,
    onSecondary = Color.White,
    secondaryContainer = Tint100,
    onSecondaryContainer = Tint900,
    tertiary = LimeDark,
    onTertiary = Color.White,
    tertiaryContainer = Lime100,
    onTertiaryContainer = LimeDark,
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF212121),
    surface = Color.White,
    onSurface = Color(0xFF212121),
    onSurfaceVariant = Color(0xFF5F6368),
    surfaceContainer = Tint50,
    error = Color(0xFFD32F2F),
    onError = Color.White,
)

@Composable
fun ExpenseTrackerTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, content = content)
}

/** Marks forecasts. A darker shade of the website's warning colour, readable as text. */
val ForecastOrange = Color(0xFFC25700)

/** Marks forecasts on the dark blue gradient, where [ForecastOrange] is too dark to read. */
val ForecastOnDark = Color(0xFFFFB74D)

/** An amount that went up. */
val TrendGreen = Color(0xFF2E7D32)
