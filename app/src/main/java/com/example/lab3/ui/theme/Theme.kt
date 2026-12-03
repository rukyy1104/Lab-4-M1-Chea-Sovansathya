package com.example.lab3.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = PureBlack,
    primaryContainer = SlateDark,
    onPrimaryContainer = PureWhite,
    secondary = SoftGray,
    onSecondary = PureBlack,
    secondaryContainer = CharcoalDark,
    onSecondaryContainer = OffWhite,
    tertiary = BorderGray,
    onTertiary = PureBlack,
    background = OffBlack,
    onBackground = PureWhite,
    surface = OffBlack,
    onSurface = PureWhite,
    surfaceVariant = CharcoalDark,
    onSurfaceVariant = SoftGray,
    outline = MediumGray
)

private val LightColorScheme = lightColorScheme(
    primary = PureBlack,
    onPrimary = PureWhite,
    primaryContainer = SoftGray,
    onPrimaryContainer = PureBlack,
    secondary = CharcoalDark,
    onSecondary = PureWhite,
    secondaryContainer = OffWhite,
    onSecondaryContainer = PureBlack,
    tertiary = MediumGray,
    onTertiary = PureWhite,
    background = PureWhite,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = OffWhite,
    onSurfaceVariant = CharcoalDark,
    outline = BorderGray
)

@Composable
fun LabExpenseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}