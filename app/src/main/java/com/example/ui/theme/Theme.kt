package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme =
  darkColorScheme(
    primary = SkyBlueDark,
    onPrimary = SlateDarkBg,
    primaryContainer = BlueContainerDark,
    onPrimaryContainer = SoftSkyContainer,
    secondary = CyanDark,
    onSecondary = SlateDarkBg,
    secondaryContainer = ColorTokens.DarkSecondaryContainer,
    onSecondaryContainer = LightCyanContainer,
    tertiary = AmberDark,
    onTertiary = SlateDarkBg,
    tertiaryContainer = ColorTokens.DarkTertiaryContainer,
    onTertiaryContainer = AmberSoftContainer,
    background = SlateDarkBg,
    onBackground = SlateDarkText,
    surface = SlateDarkSurface,
    onSurface = SlateDarkText,
    surfaceVariant = SlateDarkSurfaceVariant,
    onSurfaceVariant = SlateDarkMuted,
    outline = SlateDarkSurfaceVariant,
  )

private object ColorTokens {
  val DarkSecondaryContainer = androidx.compose.ui.graphics.Color(0xFF0C4A6E)
  val DarkTertiaryContainer = androidx.compose.ui.graphics.Color(0xFF78350F)
}

private val LightColorScheme =
  lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = SoftSkyContainer,
    onPrimaryContainer = DeepNavy,
    secondary = CeruleanBlue,
    onSecondary = PureWhite,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = DeepNavy,
    tertiary = AmberGold,
    onTertiary = PureWhite,
    tertiaryContainer = AmberSoftContainer,
    onTertiaryContainer = ColorTokens.DarkTertiaryContainer,
    background = SlateBg,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    outline = Slate300,
  )

private val AppShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun BaravalaSchoolTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
