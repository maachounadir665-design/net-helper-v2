package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NetHelperTheme

/**
 * Hairline vertical smoked-glass border with subtle upper-edge reflection.
 */
@Composable
fun smokedGlassBorder(width: Dp = 1.dp): BorderStroke {
  val telemetry = NetHelperTheme.telemetry
  return BorderStroke(
    width = width,
    brush = Brush.verticalGradient(
      colors = listOf(telemetry.glassBorderTop, telemetry.glassBorderBottom),
    ),
  )
}

/**
 * Vertical specular hairline brush matching `smokedGlassBorder()`.
 */
@Composable
fun smokedGlassBorderBrush(): Brush {
  val telemetry = NetHelperTheme.telemetry
  return Brush.verticalGradient(
    colors = listOf(telemetry.glassBorderTop, telemetry.glassBorderBottom),
  )
}

/**
 * Full-viewport fine 16dp dot grid paired with a soft top-center radial
 * cyan ambient spotlight, rendered in a single cached `drawPoints` pass.
 */
fun Modifier.smokedDotGridSpotlight(isDarkTheme: Boolean): Modifier = composed {
  val bgColor = MaterialTheme.colorScheme.background
  val telemetry = NetHelperTheme.telemetry
  val gridDot = telemetry.gridDot
  val spotlightPrimary = telemetry.spotlightPrimary
  val spotlightMid = telemetry.spotlightMid

  drawWithCache {
    val width = size.width
    val height = size.height
    val spotlightCenter = Offset(width * 0.5f, 0f)
    val spotlightRadius = width.coerceAtLeast(height * 0.72f).coerceAtLeast(320.dp.toPx())

    val spotlightBrush = Brush.radialGradient(
      colorStops = arrayOf(
        0.0f to spotlightPrimary,
        0.42f to spotlightMid,
        0.72f to Color.Transparent,
        1.0f to Color.Transparent,
      ),
      center = spotlightCenter,
      radius = spotlightRadius,
    )

    val spacing = 16.dp.toPx()
    val dotDiameter = 1.9.dp.toPx()
    val points = ArrayList<Offset>(((width / spacing).toInt() + 1) * ((height / spacing).toInt() + 1))
    var y = spacing * 0.5f
    while (y < height) {
      var x = spacing * 0.5f
      while (x < width) {
        points.add(Offset(x, y))
        x += spacing
      }
      y += spacing
    }

    onDrawBehind {
      drawRect(color = bgColor)
      if (points.isNotEmpty()) {
        drawPoints(
          points = points,
          pointMode = PointMode.Points,
          color = gridDot,
          strokeWidth = dotDiameter,
          cap = StrokeCap.Round,
        )
      }
      drawRect(brush = spotlightBrush)
    }
  }
}

/**
 * Minimalist smoked-glass Day / Night capsule switch matching the V2 header chrome.
 * Features stationary sun (left) and crescent (right) icons with a spring-animated
 * circular glass thumb gliding behind them. Locked to LTR inside a 48dp touch target.
 */
@Composable
fun SolarEclipseThemeSwitch(
  isDarkTheme: Boolean,
  onToggle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val pressScale by animateFloatAsState(
    targetValue = if (isPressed) 0.95f else 1f,
    animationSpec = spring(dampingRatio = 0.75f, stiffness = 560f),
    label = "theme_switch_press_scale",
  )
  val rawProgress by animateFloatAsState(
    targetValue = if (isDarkTheme) 1f else 0f,
    animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
    label = "theme_switch_progress",
  )

  val stretchPulse = remember { Animatable(0f) }
  var hasInitialized by remember { mutableStateOf(false) }
  LaunchedEffect(isDarkTheme) {
    if (!hasInitialized) {
      hasInitialized = true
    } else {
      stretchPulse.snapTo(0.15f)
      stretchPulse.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 65, easing = FastOutSlowInEasing),
      )
      stretchPulse.animateTo(
        targetValue = 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 480f),
      )
    }
  }

  val sunTint by animateColorAsState(
    targetValue = if (!isDarkTheme) telemetry.switchSunTint else telemetry.switchSunTint.copy(alpha = 0.88f),
    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
    label = "theme_switch_sun_tint",
  )
  val moonTint by animateColorAsState(
    targetValue = if (isDarkTheme) telemetry.switchMoonTint else telemetry.switchMoonTint.copy(alpha = 0.92f),
    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
    label = "theme_switch_moon_tint",
  )

  val toggleContentDescription = stringResource(
    if (isDarkTheme) R.string.switch_to_light_cd else R.string.switch_to_dark_cd,
  )

  val trackWidth = 66.dp
  val trackHeight = 38.dp
  val thumbSize = 30.dp
  val trackPadding = 4.dp
  val travelDp = trackWidth - thumbSize - trackPadding * 2
  val thumbOffsetX = travelDp * rawProgress.coerceIn(-0.04f, 1.04f)

  Box(
    modifier = modifier
      .width(trackWidth)
      .height(48.dp)
      .semantics {
        contentDescription = toggleContentDescription
        toggleableState = ToggleableState(isDarkTheme)
      }
      .clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Switch,
        onClick = onToggle,
      )
      .testTag("theme_toggle_button"),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      Box(
        modifier = Modifier
          .width(trackWidth)
          .height(trackHeight)
          .graphicsLayer {
            scaleX = pressScale
            scaleY = pressScale
          }
          .clip(CircleShape)
          .background(telemetry.glassRail)
          .border(1.1.dp, smokedGlassBorderBrush(), CircleShape)
          .padding(trackPadding),
        contentAlignment = Alignment.CenterStart,
      ) {
        // Spring-sliding glass pill thumb behind both icons
        Box(
          modifier = Modifier
            .offset(x = thumbOffsetX)
            .size(thumbSize)
            .graphicsLayer {
              scaleX = 1f + 0.09f * stretchPulse.value
              scaleY = 1f - 0.04f * stretchPulse.value
            }
            .shadow(
              elevation = if (telemetry.isDark) 0.dp else 2.dp,
              shape = CircleShape,
              clip = false,
            )
            .clip(CircleShape)
            .background(telemetry.switchThumb)
            .border(1.2.dp, telemetry.switchThumbBorder, CircleShape),
        )

        Row(modifier = Modifier.fillMaxSize()) {
          Box(
            modifier = Modifier
              .weight(1f)
              .height(thumbSize),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.LightMode,
              contentDescription = null,
              tint = sunTint,
              modifier = Modifier.size(16.dp),
            )
          }
          Box(
            modifier = Modifier
              .weight(1f)
              .height(thumbSize),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.DarkMode,
              contentDescription = null,
              tint = moonTint,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }
  }
}
