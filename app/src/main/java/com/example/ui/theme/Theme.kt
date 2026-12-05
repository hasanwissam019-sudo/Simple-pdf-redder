package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NoirFolioColorScheme = darkColorScheme(
  primary = MoonlightAmber,
  onPrimary = OnMoonlightAmber,
  primaryContainer = MoonlightAmberSoft,
  onPrimaryContainer = MoonlightAmber,
  secondary = PewterText,
  onSecondary = ObsidianBackground,
  secondaryContainer = ObsidianSurfaceElevated,
  onSecondaryContainer = AlabasterText,
  background = ObsidianBackground,
  onBackground = AlabasterText,
  surface = ObsidianSurface,
  onSurface = AlabasterText,
  surfaceVariant = ObsidianSurfaceElevated,
  onSurfaceVariant = PewterText,
  outline = ObsidianOutline,
  outlineVariant = ObsidianOutlineSubtle,
  error = ErrorRose,
  onError = OnErrorRose,
)

private val NoirFolioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun NoirFolioTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = NoirFolioColorScheme,
    typography = NoirFolioTypography,
    shapes = NoirFolioShapes,
    content = content,
  )
}
