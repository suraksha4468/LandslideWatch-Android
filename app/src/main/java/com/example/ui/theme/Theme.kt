package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldDarkPrimary,
  onPrimary = EmeraldDarkOnPrimary,
  primaryContainer = EmeraldDarkPrimaryContainer,
  onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
  secondary = EmeraldDarkSecondary,
  onSecondary = EmeraldDarkOnSecondary,
  secondaryContainer = EmeraldDarkSecondaryContainer,
  onSecondaryContainer = EmeraldDarkOnSecondaryContainer,
  tertiary = EmeraldDarkTertiary,
  onTertiary = EmeraldDarkOnTertiary,
  tertiaryContainer = EmeraldDarkTertiaryContainer,
  onTertiaryContainer = EmeraldDarkOnTertiaryContainer,
  error = EmeraldDarkError,
  onError = EmeraldDarkOnError,
  errorContainer = EmeraldDarkErrorContainer,
  onErrorContainer = EmeraldDarkOnErrorContainer,
  background = EmeraldDarkBackground,
  onBackground = EmeraldDarkOnBackground,
  surface = EmeraldDarkSurface,
  onSurface = EmeraldDarkOnSurface,
  surfaceVariant = EmeraldDarkSurfaceVariant,
  onSurfaceVariant = EmeraldDarkOnSurfaceVariant,
  outline = EmeraldDarkOutline,
  outlineVariant = EmeraldDarkOutlineVariant,
)

private val LightColorScheme = lightColorScheme(
  primary = EmeraldPrimary,
  onPrimary = EmeraldOnPrimary,
  primaryContainer = EmeraldPrimaryContainer,
  onPrimaryContainer = EmeraldOnPrimaryContainer,
  secondary = EmeraldSecondary,
  onSecondary = EmeraldOnSecondary,
  secondaryContainer = EmeraldSecondaryContainer,
  onSecondaryContainer = EmeraldOnSecondaryContainer,
  tertiary = EmeraldTertiary,
  onTertiary = EmeraldOnTertiary,
  tertiaryContainer = EmeraldTertiaryContainer,
  onTertiaryContainer = EmeraldOnTertiaryContainer,
  error = EmeraldError,
  onError = EmeraldOnError,
  errorContainer = EmeraldErrorContainer,
  onErrorContainer = EmeraldOnErrorContainer,
  background = EmeraldBackground,
  onBackground = EmeraldOnBackground,
  surface = EmeraldSurface,
  onSurface = EmeraldOnSurface,
  surfaceVariant = EmeraldSurfaceVariant,
  onSurfaceVariant = EmeraldOnSurfaceVariant,
  outline = EmeraldOutline,
  outlineVariant = EmeraldOutlineVariant,
)

@Composable
fun LandslideWatchTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content,
  )
}
