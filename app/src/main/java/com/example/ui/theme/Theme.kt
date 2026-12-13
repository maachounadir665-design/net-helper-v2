package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val THEME_ANIM_DURATION_MS = 240

@Immutable
data class TelemetryColors(
  val isDark: Boolean = true,
  val recessedSurface: Color = TelemetryDarkSurfaceRecessed,
  val elevatedSurface: Color = TelemetryDarkCardElevated,
  val glassSurface: Color = TelemetryDarkGlassSurface,
  val glassRail: Color = TelemetryDarkGlassRail,
  val glassPillTop: Color = TelemetryDarkGlassPillTop,
  val glassPillBottom: Color = TelemetryDarkGlassPillBottom,
  val glassBorderTop: Color = TelemetryDarkGlassBorderTop,
  val glassBorderBottom: Color = TelemetryDarkGlassBorderBottom,
  val glassPillBorderTop: Color = TelemetryDarkGlassPillBorderTop,
  val glassPillBorderBottom: Color = TelemetryDarkGlassPillBorderBottom,
  val glassSheen: Color = TelemetryDarkGlassSheen,
  val switchThumb: Color = TelemetryDarkSwitchThumb,
  val switchThumbBorder: Color = TelemetryDarkSwitchThumbBorder,
  val spotlightPrimary: Color = TelemetryDarkSpotlightPrimary,
  val spotlightMid: Color = TelemetryDarkSpotlightMid,
  val border: Color = TelemetryDarkBorder,
  val borderSubtle: Color = TelemetryDarkBorderSubtle,
  val inputBorder: Color = TelemetryDarkInputBorder,
  val accentBright: Color = TelemetryDarkCyanBright,
  val success: Color = TelemetryDarkEmerald,
  val successContainer: Color = TelemetryDarkEmeraldContainer,
  val onSuccessContainer: Color = TelemetryDarkOnEmeraldContainer,
  val warning: Color = TelemetryDarkAmber,
  val warningContainer: Color = TelemetryDarkAmberContainer,
  val onWarningContainer: Color = TelemetryDarkOnAmberContainer,
  val danger: Color = TelemetryDarkCoral,
  val dangerContainer: Color = TelemetryDarkCoralContainer,
  val onDangerContainer: Color = TelemetryDarkOnCoralContainer,
  val inkMuted: Color = TelemetryDarkInkMuted,
  val gridDot: Color = TelemetryDarkGridDot,
  val cardElevation: Dp = 0.dp,
  val pillElevation: Dp = 0.dp,
  val cardShadow: Color = Color.Transparent,
  val tabActiveText: Color = TelemetryDarkTabActiveText,
  val tabActiveIcon: Color = TelemetryDarkTabActiveIcon,
  val tabInactiveText: Color = TelemetryDarkTabInactiveText,
  val tabInactiveIcon: Color = TelemetryDarkTabInactiveIcon,
  val badgeBg: Color = TelemetryDarkBadgeBg,
  val badgeBorder: Color = TelemetryDarkBadgeBorder,
  val badgeText: Color = TelemetryDarkBadgeText,
  val switchSunTint: Color = TelemetryDarkSwitchSunInactive,
  val switchMoonTint: Color = TelemetryDarkSwitchMoonActive,
  val moonTint: Color = TelemetryDarkMoonTint,
  val sunTint: Color = TelemetryLightSunTint,
  val sunGlow: Color = TelemetryLightSunGlow,
)

private val DarkTelemetry = TelemetryColors()

private val LightTelemetry = TelemetryColors(
  isDark = false,
  recessedSurface = TelemetryLightSurfaceRecessed,
  elevatedSurface = TelemetryLightCardElevated,
  glassSurface = TelemetryLightGlassSurface,
  glassRail = TelemetryLightGlassRail,
  glassPillTop = TelemetryLightGlassPillTop,
  glassPillBottom = TelemetryLightGlassPillBottom,
  glassBorderTop = TelemetryLightGlassBorderTop,
  glassBorderBottom = TelemetryLightGlassBorderBottom,
  glassPillBorderTop = TelemetryLightGlassPillBorderTop,
  glassPillBorderBottom = TelemetryLightGlassPillBorderBottom,
  glassSheen = TelemetryLightGlassSheen,
  switchThumb = TelemetryLightSwitchThumb,
  switchThumbBorder = TelemetryLightSwitchThumbBorder,
  spotlightPrimary = TelemetryLightSpotlightPrimary,
  spotlightMid = TelemetryLightSpotlightMid,
  border = TelemetryLightBorder,
  borderSubtle = TelemetryLightBorderSubtle,
  inputBorder = TelemetryLightInputBorder,
  accentBright = TelemetryLightCyanBright,
  success = TelemetryLightEmerald,
  successContainer = TelemetryLightEmeraldContainer,
  onSuccessContainer = TelemetryLightOnEmeraldContainer,
  warning = TelemetryLightAmber,
  warningContainer = TelemetryLightAmberContainer,
  onWarningContainer = TelemetryLightOnAmberContainer,
  danger = TelemetryLightCoral,
  dangerContainer = TelemetryLightCoralContainer,
  onDangerContainer = TelemetryLightOnCoralContainer,
  inkMuted = TelemetryLightInkMuted,
  gridDot = TelemetryLightGridDot,
  cardElevation = 1.dp,
  pillElevation = 1.5.dp,
  cardShadow = TelemetryLightShadow.copy(alpha = 0.08f),
  tabActiveText = TelemetryLightTabActiveText,
  tabActiveIcon = TelemetryLightTabActiveIcon,
  tabInactiveText = TelemetryLightTabInactiveText,
  tabInactiveIcon = TelemetryLightTabInactiveIcon,
  badgeBg = TelemetryLightBadgeBg,
  badgeBorder = TelemetryLightBadgeBorder,
  badgeText = TelemetryLightBadgeText,
  switchSunTint = TelemetryLightSwitchSunActive,
  switchMoonTint = TelemetryLightSwitchMoonInactive,
  moonTint = TelemetryDarkMoonTint,
  sunTint = TelemetryLightSunTint,
  sunGlow = TelemetryLightSunGlow,
)

val LocalTelemetryColors = staticCompositionLocalOf { DarkTelemetry }

private val TelemetryDarkColorScheme = darkColorScheme(
  primary = TelemetryDarkCyan,
  onPrimary = TelemetryDarkOnCyan,
  primaryContainer = TelemetryDarkCyanContainer,
  onPrimaryContainer = TelemetryDarkOnCyanContainer,
  secondary = TelemetryDarkEmerald,
  onSecondary = TelemetryDarkOnEmerald,
  secondaryContainer = TelemetryDarkEmeraldContainer,
  onSecondaryContainer = TelemetryDarkOnEmeraldContainer,
  tertiary = TelemetryDarkAmber,
  onTertiary = TelemetryDarkOnAmber,
  tertiaryContainer = TelemetryDarkAmberContainer,
  onTertiaryContainer = TelemetryDarkOnAmberContainer,
  background = TelemetryDarkBackground,
  onBackground = TelemetryDarkInkPrimary,
  surface = TelemetryDarkCardSurface,
  onSurface = TelemetryDarkInkPrimary,
  surfaceVariant = TelemetryDarkSurfaceRecessed,
  onSurfaceVariant = TelemetryDarkInkSecondary,
  outline = TelemetryDarkBorder,
  outlineVariant = TelemetryDarkBorderSubtle,
  error = TelemetryDarkCoral,
  onError = TelemetryDarkOnCoral,
  errorContainer = TelemetryDarkCoralContainer,
  onErrorContainer = TelemetryDarkOnCoralContainer,
)

private val TelemetryLightColorScheme = lightColorScheme(
  primary = TelemetryLightCyan,
  onPrimary = TelemetryLightOnCyan,
  primaryContainer = TelemetryLightCyanContainer,
  onPrimaryContainer = TelemetryLightOnCyanContainer,
  secondary = TelemetryLightEmerald,
  onSecondary = TelemetryLightOnEmerald,
  secondaryContainer = TelemetryLightEmeraldContainer,
  onSecondaryContainer = TelemetryLightOnEmeraldContainer,
  tertiary = TelemetryLightAmber,
  onTertiary = TelemetryLightOnAmber,
  tertiaryContainer = TelemetryLightAmberContainer,
  onTertiaryContainer = TelemetryLightOnAmberContainer,
  background = TelemetryLightBackground,
  onBackground = TelemetryLightInkPrimary,
  surface = TelemetryLightCardSurface,
  onSurface = TelemetryLightInkPrimary,
  surfaceVariant = TelemetryLightSurfaceRecessed,
  onSurfaceVariant = TelemetryLightInkSecondary,
  outline = TelemetryLightBorder,
  outlineVariant = TelemetryLightBorderSubtle,
  error = TelemetryLightCoral,
  onError = TelemetryLightOnCoral,
  errorContainer = TelemetryLightCoralContainer,
  onErrorContainer = TelemetryLightOnCoralContainer,
)

val AppShapes = Shapes(
  extraSmall = RoundedCornerShape(6.dp),
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(20.dp),
)

@Composable
private fun animateThemeColor(targetValue: Color): Color {
  val animated by animateColorAsState(
    targetValue = targetValue,
    animationSpec = tween(durationMillis = THEME_ANIM_DURATION_MS, easing = FastOutSlowInEasing),
    label = "theme_color_transition",
  )
  return animated
}

@Composable
fun NetworkInspectorTheme(
  darkTheme: Boolean = true,
  content: @Composable () -> Unit,
) {
  val targetScheme = if (darkTheme) TelemetryDarkColorScheme else TelemetryLightColorScheme
  val targetTelemetry = if (darkTheme) DarkTelemetry else LightTelemetry

  val animatedScheme = targetScheme.copy(
    primary = animateThemeColor(targetScheme.primary),
    onPrimary = animateThemeColor(targetScheme.onPrimary),
    primaryContainer = animateThemeColor(targetScheme.primaryContainer),
    onPrimaryContainer = animateThemeColor(targetScheme.onPrimaryContainer),
    secondary = animateThemeColor(targetScheme.secondary),
    onSecondary = animateThemeColor(targetScheme.onSecondary),
    secondaryContainer = animateThemeColor(targetScheme.secondaryContainer),
    onSecondaryContainer = animateThemeColor(targetScheme.onSecondaryContainer),
    tertiary = animateThemeColor(targetScheme.tertiary),
    onTertiary = animateThemeColor(targetScheme.onTertiary),
    tertiaryContainer = animateThemeColor(targetScheme.tertiaryContainer),
    onTertiaryContainer = animateThemeColor(targetScheme.onTertiaryContainer),
    background = animateThemeColor(targetScheme.background),
    onBackground = animateThemeColor(targetScheme.onBackground),
    surface = animateThemeColor(targetScheme.surface),
    onSurface = animateThemeColor(targetScheme.onSurface),
    surfaceVariant = animateThemeColor(targetScheme.surfaceVariant),
    onSurfaceVariant = animateThemeColor(targetScheme.onSurfaceVariant),
    outline = animateThemeColor(targetScheme.outline),
    outlineVariant = animateThemeColor(targetScheme.outlineVariant),
    error = animateThemeColor(targetScheme.error),
    onError = animateThemeColor(targetScheme.onError),
    errorContainer = animateThemeColor(targetScheme.errorContainer),
    onErrorContainer = animateThemeColor(targetScheme.onErrorContainer),
  )

  val cardElevation by animateDpAsState(
    targetValue = targetTelemetry.cardElevation,
    animationSpec = tween(durationMillis = THEME_ANIM_DURATION_MS, easing = FastOutSlowInEasing),
    label = "theme_card_elevation",
  )
  val pillElevation by animateDpAsState(
    targetValue = targetTelemetry.pillElevation,
    animationSpec = tween(durationMillis = THEME_ANIM_DURATION_MS, easing = FastOutSlowInEasing),
    label = "theme_pill_elevation",
  )

  val animatedTelemetry = TelemetryColors(
    isDark = darkTheme,
    recessedSurface = animateThemeColor(targetTelemetry.recessedSurface),
    elevatedSurface = animateThemeColor(targetTelemetry.elevatedSurface),
    glassSurface = animateThemeColor(targetTelemetry.glassSurface),
    glassRail = animateThemeColor(targetTelemetry.glassRail),
    glassPillTop = animateThemeColor(targetTelemetry.glassPillTop),
    glassPillBottom = animateThemeColor(targetTelemetry.glassPillBottom),
    glassBorderTop = animateThemeColor(targetTelemetry.glassBorderTop),
    glassBorderBottom = animateThemeColor(targetTelemetry.glassBorderBottom),
    glassPillBorderTop = animateThemeColor(targetTelemetry.glassPillBorderTop),
    glassPillBorderBottom = animateThemeColor(targetTelemetry.glassPillBorderBottom),
    glassSheen = animateThemeColor(targetTelemetry.glassSheen),
    switchThumb = animateThemeColor(targetTelemetry.switchThumb),
    switchThumbBorder = animateThemeColor(targetTelemetry.switchThumbBorder),
    spotlightPrimary = animateThemeColor(targetTelemetry.spotlightPrimary),
    spotlightMid = animateThemeColor(targetTelemetry.spotlightMid),
    border = animateThemeColor(targetTelemetry.border),
    borderSubtle = animateThemeColor(targetTelemetry.borderSubtle),
    inputBorder = animateThemeColor(targetTelemetry.inputBorder),
    accentBright = animateThemeColor(targetTelemetry.accentBright),
    success = animateThemeColor(targetTelemetry.success),
    successContainer = animateThemeColor(targetTelemetry.successContainer),
    onSuccessContainer = animateThemeColor(targetTelemetry.onSuccessContainer),
    warning = animateThemeColor(targetTelemetry.warning),
    warningContainer = animateThemeColor(targetTelemetry.warningContainer),
    onWarningContainer = animateThemeColor(targetTelemetry.onWarningContainer),
    danger = animateThemeColor(targetTelemetry.danger),
    dangerContainer = animateThemeColor(targetTelemetry.dangerContainer),
    onDangerContainer = animateThemeColor(targetTelemetry.onDangerContainer),
    inkMuted = animateThemeColor(targetTelemetry.inkMuted),
    gridDot = animateThemeColor(targetTelemetry.gridDot),
    cardElevation = cardElevation,
    pillElevation = pillElevation,
    cardShadow = animateThemeColor(targetTelemetry.cardShadow),
    tabActiveText = animateThemeColor(targetTelemetry.tabActiveText),
    tabActiveIcon = animateThemeColor(targetTelemetry.tabActiveIcon),
    tabInactiveText = animateThemeColor(targetTelemetry.tabInactiveText),
    tabInactiveIcon = animateThemeColor(targetTelemetry.tabInactiveIcon),
    badgeBg = animateThemeColor(targetTelemetry.badgeBg),
    badgeBorder = animateThemeColor(targetTelemetry.badgeBorder),
    badgeText = animateThemeColor(targetTelemetry.badgeText),
    switchSunTint = animateThemeColor(targetTelemetry.switchSunTint),
    switchMoonTint = animateThemeColor(targetTelemetry.switchMoonTint),
    moonTint = targetTelemetry.moonTint,
    sunTint = targetTelemetry.sunTint,
    sunGlow = targetTelemetry.sunGlow,
  )

  CompositionLocalProvider(LocalTelemetryColors provides animatedTelemetry) {
    MaterialTheme(
      colorScheme = animatedScheme,
      typography = AppTypography,
      shapes = AppShapes,
      content = content,
    )
  }
}

object NetHelperTheme {
  val telemetry: TelemetryColors
    @Composable get() = LocalTelemetryColors.current
}
