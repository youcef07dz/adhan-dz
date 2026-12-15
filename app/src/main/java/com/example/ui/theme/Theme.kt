package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.data.model.DarkModeOption
import com.example.data.model.ThemeStyle

private val EmeraldLightScheme = lightColorScheme(
  primary = EmeraldPrimaryLight,
  onPrimary = EmeraldOnPrimaryLight,
  primaryContainer = EmeraldPrimaryContainerLight,
  onPrimaryContainer = EmeraldOnPrimaryContainerLight,
  secondary = GoldSecondaryLight,
  onSecondary = GoldOnSecondaryLight,
  secondaryContainer = GoldContainerLight,
  onSecondaryContainer = GoldOnContainerLight,
  background = ParchmentBgLight,
  onBackground = EmeraldTextLight,
  surface = ParchmentSurfaceLight,
  onSurface = EmeraldTextLight,
  surfaceVariant = ParchmentSurfaceVarLight,
  onSurfaceVariant = EmeraldMutedTextLight,
  outline = EmeraldOutlineLight,
)

private val EmeraldDarkScheme = darkColorScheme(
  primary = EmeraldPrimaryDark,
  onPrimary = EmeraldOnPrimaryDark,
  primaryContainer = EmeraldPrimaryContainerDark,
  onPrimaryContainer = EmeraldOnPrimaryContainerDark,
  secondary = GoldSecondaryDark,
  onSecondary = GoldOnSecondaryDark,
  secondaryContainer = GoldContainerDark,
  onSecondaryContainer = GoldOnContainerDark,
  background = EmeraldBgDark,
  onBackground = EmeraldTextDark,
  surface = EmeraldSurfaceDark,
  onSurface = EmeraldTextDark,
  surfaceVariant = EmeraldSurfaceVarDark,
  onSurfaceVariant = EmeraldMutedTextDark,
  outline = EmeraldOutlineDark,
)

private val MinimalLightScheme = lightColorScheme(
  primary = MinimalPrimaryLight,
  onPrimary = MinimalOnPrimaryLight,
  primaryContainer = MinimalPrimaryContainerLight,
  onPrimaryContainer = MinimalOnPrimaryContainerLight,
  secondary = MinimalSecondaryLight,
  onSecondary = MinimalOnPrimaryLight,
  secondaryContainer = MinimalSurfaceVarLight,
  onSecondaryContainer = MinimalTextLight,
  background = MinimalBgLight,
  onBackground = MinimalTextLight,
  surface = MinimalSurfaceLight,
  onSurface = MinimalTextLight,
  surfaceVariant = MinimalSurfaceVarLight,
  onSurfaceVariant = MinimalMutedTextLight,
  outline = MinimalOutlineLight,
)

private val MinimalDarkScheme = darkColorScheme(
  primary = MinimalPrimaryDark,
  onPrimary = MinimalOnPrimaryDark,
  primaryContainer = MinimalPrimaryContainerDark,
  onPrimaryContainer = MinimalOnPrimaryContainerDark,
  secondary = MinimalSecondaryDark,
  onSecondary = MinimalOnPrimaryDark,
  secondaryContainer = MinimalSurfaceVarDark,
  onSecondaryContainer = MinimalTextDark,
  background = MinimalBgDark,
  onBackground = MinimalTextDark,
  surface = MinimalSurfaceDark,
  onSurface = MinimalTextDark,
  surfaceVariant = MinimalSurfaceVarDark,
  onSurfaceVariant = MinimalMutedTextDark,
  outline = MinimalOutlineDark,
)

private val AdhanShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun resolveIsDarkTheme(darkMode: DarkModeOption): Boolean = when (darkMode) {
  DarkModeOption.SYSTEM -> isSystemInDarkTheme()
  DarkModeOption.LIGHT -> false
  DarkModeOption.DARK -> true
}

@Composable
fun AdhanAlgeriaTheme(
  themeStyle: ThemeStyle = ThemeStyle.EMERALD_GOLD,
  darkMode: DarkModeOption = DarkModeOption.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = resolveIsDarkTheme(darkMode)

  val colorScheme = when (themeStyle) {
    ThemeStyle.EMERALD_GOLD -> if (isDark) EmeraldDarkScheme else EmeraldLightScheme
    ThemeStyle.MINIMAL -> if (isDark) MinimalDarkScheme else MinimalLightScheme
  }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = AdhanTypography,
    shapes = AdhanShapes,
    content = content,
  )
}
