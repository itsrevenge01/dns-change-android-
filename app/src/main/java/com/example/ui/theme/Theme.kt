package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class DnsAccentColors(
  val active: Color,
  val activeContainer: Color,
  val onActive: Color,
  val auto: Color,
  val autoContainer: Color,
  val onAuto: Color,
  val off: Color,
  val offContainer: Color,
  val hairline: Color,
  val danger: Color,
  val isDark: Boolean,
)

val LocalDnsAccents =
  staticCompositionLocalOf {
    DnsAccentColors(
      active = SignalEmerald,
      activeContainer = SignalEmeraldContainer,
      onActive = OnSignalEmerald,
      auto = SignalAmber,
      autoContainer = SignalAmberContainer,
      onAuto = OnSignalAmber,
      off = SignalSlate,
      offContainer = SignalSlateContainer,
      hairline = ObsidianBorder,
      danger = SignalCoral,
      isDark = true,
    )
  }

private val ObsidianDarkScheme =
  darkColorScheme(
    primary = SignalEmerald,
    onPrimary = OnSignalEmerald,
    primaryContainer = SignalEmeraldContainer,
    onPrimaryContainer = SignalEmerald,
    secondary = SignalAmber,
    onSecondary = OnSignalAmber,
    secondaryContainer = SignalAmberContainer,
    onSecondaryContainer = SignalAmber,
    tertiary = SignalSlate,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder,
    error = SignalCoral,
    errorContainer = SignalCoralContainer,
  )

private val AlabasterLightScheme =
  lightColorScheme(
    primary = SignalEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = SignalEmeraldContainerLight,
    onPrimaryContainer = SignalEmeraldDark,
    secondary = SignalAmberDark,
    onSecondary = Color.White,
    secondaryContainer = SignalAmberContainerLight,
    onSecondaryContainer = SignalAmberDark,
    tertiary = SignalSlate,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = Color(0xFFB3261E),
    errorContainer = Color(0xFFFDE8E8),
  )

private val PulsoShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun PulsoDnsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) ObsidianDarkScheme else AlabasterLightScheme
  val accents =
    if (darkTheme) {
      DnsAccentColors(
        active = SignalEmerald,
        activeContainer = SignalEmeraldContainer,
        onActive = OnSignalEmerald,
        auto = SignalAmber,
        autoContainer = SignalAmberContainer,
        onAuto = OnSignalAmber,
        off = SignalSlate,
        offContainer = SignalSlateContainer,
        hairline = ObsidianBorder,
        danger = SignalCoral,
        isDark = true,
      )
    } else {
      DnsAccentColors(
        active = SignalEmeraldDark,
        activeContainer = SignalEmeraldContainerLight,
        onActive = Color.White,
        auto = SignalAmberDark,
        autoContainer = SignalAmberContainerLight,
        onAuto = Color.White,
        off = Color(0xFF5C6F82),
        offContainer = SignalSlateContainerLight,
        hairline = LightBorder,
        danger = Color(0xFFB3261E),
        isDark = false,
      )
    }

  CompositionLocalProvider(LocalDnsAccents provides accents) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = PulsoTypography,
      shapes = PulsoShapes,
      content = content,
    )
  }
}
