package com.example.ui

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.SignalQuality
import com.example.ui.theme.NetHelperTheme

private data class SectionMeta(
  val section: AppSection,
  val icon: ImageVector,
  @StringRes val labelRes: Int,
  val testTag: String,
)

private val SECTION_ITEMS = listOf(
  SectionMeta(
    section = AppSection.SCANNER,
    icon = Icons.Rounded.WifiFind,
    labelRes = R.string.nav_tab_scanner,
    testTag = "section_tab_scanner",
  ),
  SectionMeta(
    section = AppSection.CONVERTER,
    icon = Icons.Rounded.SwapHoriz,
    labelRes = R.string.nav_tab_converter,
    testTag = "section_tab_converter",
  ),
  SectionMeta(
    section = AppSection.SIGNAL,
    icon = Icons.Rounded.Speed,
    labelRes = R.string.nav_tab_signal,
    testTag = "section_tab_signal",
  ),
)

@Composable
private fun indicatorDotColorFor(
  section: AppSection,
  scanState: WifiScanUiState,
  wifiQuality: SignalQuality,
  hasScanPermission: Boolean,
): Color? {
  val telemetry = NetHelperTheme.telemetry
  val colorScheme = MaterialTheme.colorScheme
  return when (section) {
    AppSection.SCANNER -> when {
      !hasScanPermission -> telemetry.warning
      scanState is WifiScanUiState.Scanning -> colorScheme.primary
      scanState is WifiScanUiState.Results -> telemetry.success
      else -> null
    }
    AppSection.CONVERTER -> null
    AppSection.SIGNAL -> when {
      !hasScanPermission -> telemetry.warning
      wifiQuality == SignalQuality.STRONG -> telemetry.success
      wifiQuality == SignalQuality.MEDIUM -> telemetry.warning
      wifiQuality == SignalQuality.WEAK -> telemetry.danger
      else -> null
    }
  }
}

@Composable
private fun rememberLiquidStretchPulse(triggerKey: Int): Float {
  val stretch = remember { Animatable(0f) }
  var hasInitialized by remember { mutableStateOf(false) }
  LaunchedEffect(triggerKey) {
    if (!hasInitialized) {
      hasInitialized = true
    } else {
      stretch.snapTo(0.15f)
      stretch.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 65, easing = FastOutSlowInEasing),
      )
      stretch.animateTo(
        targetValue = 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 470f),
      )
    }
  }
  return stretch.value
}

@Composable
private fun LiquidGlassCapsule(
  shape: Shape,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry

  Box(
    modifier = modifier
      .shadow(
        elevation = if (telemetry.isDark) 0.dp else 1.5.dp,
        shape = shape,
        clip = false,
      )
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(telemetry.glassPillTop, telemetry.glassPillBottom),
        ),
      )
      .border(
        width = 1.25.dp,
        brush = Brush.verticalGradient(
          colors = listOf(telemetry.glassPillBorderTop, telemetry.glassPillBorderBottom),
        ),
        shape = shape,
      ),
  )
}

/**
 * Refined smoked glass-pill "Liquid Tabs" navigation bar with a spring-sliding
 * active capsule matching the V2 telemetry shell.
 */
@Composable
fun SectionTabBar(
  selectedSection: AppSection,
  scanState: WifiScanUiState,
  wifiQuality: SignalQuality,
  hasScanPermission: Boolean,
  onSelectSection: (AppSection) -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val selectedIndex = SECTION_ITEMS.indexOfFirst { it.section == selectedSection }.coerceAtLeast(0)
  val stretchPulse = rememberLiquidStretchPulse(selectedIndex)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(52.dp)
      .clip(CircleShape)
      .background(telemetry.glassRail)
      .border(1.1.dp, smokedGlassBorderBrush(), CircleShape)
      .padding(4.dp)
      .testTag("section_tab_bar"),
  ) {
    val tabWidth = maxWidth / SECTION_ITEMS.size
    val indicatorOffset by animateDpAsState(
      targetValue = tabWidth * selectedIndex,
      animationSpec = spring(dampingRatio = 0.70f, stiffness = 430f),
      label = "liquid_tab_indicator_offset",
    )

    // Sliding active glass pill (mirrors automatically in Arabic RTL layouts)
    LiquidGlassCapsule(
      shape = CircleShape,
      modifier = Modifier
        .offset(x = indicatorOffset)
        .width(tabWidth)
        .fillMaxHeight()
        .graphicsLayer {
          scaleX = 1f + 0.04f * stretchPulse
          scaleY = 1f - 0.035f * stretchPulse
        },
    )

    Row(modifier = Modifier.fillMaxSize()) {
      SECTION_ITEMS.forEach { item ->
        val isSelected = item.section == selectedSection
        val dotColor = indicatorDotColorFor(item.section, scanState, wifiQuality, hasScanPermission)
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        val pressScale by animateFloatAsState(
          targetValue = if (pressed) 0.97f else 1f,
          animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
          label = "section_tab_press_scale",
        )
        val labelColor by animateColorAsState(
          targetValue = if (isSelected) telemetry.tabActiveText else telemetry.tabInactiveText,
          animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
          label = "section_tab_label_color",
        )
        val iconColor by animateColorAsState(
          targetValue = if (isSelected) telemetry.tabActiveIcon else telemetry.tabInactiveIcon,
          animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
          label = "section_tab_icon_color",
        )
        val dotHalo = if (isSelected) telemetry.glassPillTop else telemetry.glassRail

        Row(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer {
              scaleX = pressScale
              scaleY = pressScale
            }
            .clip(CircleShape)
            .semantics { selected = isSelected }
            .clickable(
              interactionSource = interactionSource,
              indication = null,
              role = Role.Tab,
              onClick = { onSelectSection(item.section) },
            )
            .padding(horizontal = 6.dp)
            .testTag(item.testTag),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
          Box {
            Icon(
              imageVector = item.icon,
              contentDescription = null,
              tint = iconColor,
              modifier = Modifier.size(16.dp),
            )
            if (dotColor != null) {
              Box(
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .offset(x = 2.5.dp, y = (-1.5).dp)
                  .size(6.5.dp)
                  .clip(CircleShape)
                  .background(dotColor)
                  .border(1.dp, dotHalo, CircleShape),
              )
            }
          }
          Text(
            text = stringResource(item.labelRes),
            style = MaterialTheme.typography.labelMedium.copy(
              fontSize = 12.sp,
              fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/**
 * Matching vertical smoked-glass navigation rail with sliding liquid capsule
 * for expanded tablet and unfolded widths.
 */
@Composable
fun SectionNavigationRail(
  selectedSection: AppSection,
  scanState: WifiScanUiState,
  wifiQuality: SignalQuality,
  hasScanPermission: Boolean,
  onSelectSection: (AppSection) -> Unit,
  modifier: Modifier = Modifier,
) {
  val telemetry = NetHelperTheme.telemetry
  val selectedIndex = SECTION_ITEMS.indexOfFirst { it.section == selectedSection }.coerceAtLeast(0)
  val stretchPulse = rememberLiquidStretchPulse(selectedIndex)
  val itemHeight = 62.dp
  val itemSpacing = 6.dp
  val indicatorOffsetY by animateDpAsState(
    targetValue = (itemHeight + itemSpacing) * selectedIndex,
    animationSpec = spring(dampingRatio = 0.70f, stiffness = 430f),
    label = "liquid_rail_indicator_offset",
  )

  Surface(
    modifier = modifier
      .width(104.dp)
      .testTag("section_navigation_rail"),
    shape = RoundedCornerShape(22.dp),
    color = telemetry.glassRail,
    border = smokedGlassBorder(1.1.dp),
    shadowElevation = telemetry.cardElevation,
  ) {
    Box(modifier = Modifier.padding(6.dp)) {
      LiquidGlassCapsule(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .offset(y = indicatorOffsetY)
          .fillMaxWidth()
          .height(itemHeight)
          .graphicsLayer {
            scaleX = 1f - 0.035f * stretchPulse
            scaleY = 1f + 0.04f * stretchPulse
          },
      )

      Column(
        verticalArrangement = Arrangement.spacedBy(itemSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SECTION_ITEMS.forEach { item ->
          val isSelected = item.section == selectedSection
          val dotColor = indicatorDotColorFor(item.section, scanState, wifiQuality, hasScanPermission)
          val interactionSource = remember { MutableInteractionSource() }
          val labelColor by animateColorAsState(
            targetValue = if (isSelected) telemetry.tabActiveText else telemetry.tabInactiveText,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "rail_item_label_color",
          )
          val iconColor by animateColorAsState(
            targetValue = if (isSelected) telemetry.tabActiveIcon else telemetry.tabInactiveIcon,
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "rail_item_icon_color",
          )
          val dotHalo = if (isSelected) telemetry.glassPillTop else telemetry.glassRail

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .height(itemHeight)
              .clip(RoundedCornerShape(16.dp))
              .semantics { selected = isSelected }
              .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = { onSelectSection(item.section) },
              )
              .padding(horizontal = 6.dp, vertical = 10.dp)
              .testTag(item.testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
          ) {
            Box {
              Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(19.dp),
              )
              if (dotColor != null) {
                Box(
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-1.5).dp)
                    .size(6.5.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.dp, dotHalo, CircleShape),
                )
              }
            }
            Text(
              text = stringResource(item.labelRes),
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
              ),
              color = labelColor,
              textAlign = TextAlign.Center,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}
